package com.example.data.remote

import com.example.domain.model.QuoteTick
import com.example.domain.model.TickDirection
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject

enum class QuoteStreamStatus {
  DISCONNECTED,
  CONNECTING,
  LIVE,
  RECONNECTING,
}

/**
 * Real-time quote client targeting SimpleFX SignalR endpoint:
 *   wss://webquotes-v3.simplefx.com/signalr/
 * with automatic fallback to SimpleFX WebSocket quotes core:
 *   wss://web-quotes-core.simplefx.com/websocket/quotes
 * when SignalR negotiate is unavailable.
 */
class SimpleFxQuotesClient(
  private val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(0, TimeUnit.MILLISECONDS)
      .pingInterval(20, TimeUnit.SECONDS)
      .build()
) {
  companion object {
    private const val SIGNALR_NEGOTIATE_URL =
      "https://webquotes-v3.simplefx.com/signalr/negotiate?clientProtocol=1.5&connectionData=%5B%7B%22name%22%3A%22quoteshub%22%7D%5D"
    private const val SIGNALR_WS_BASE = "wss://webquotes-v3.simplefx.com/signalr/connect"
    private const val CORE_WS_URL = "wss://web-quotes-core.simplefx.com/websocket/quotes"
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _quotes = MutableStateFlow<Map<String, QuoteTick>>(emptyMap())
  val quotes: StateFlow<Map<String, QuoteTick>> = _quotes.asStateFlow()

  private val _status = MutableStateFlow(QuoteStreamStatus.DISCONNECTED)
  val status: StateFlow<QuoteStreamStatus> = _status.asStateFlow()

  private var subscribedSymbols: Set<String> = emptySet()
  private var activeWebSocket: WebSocket? = null
  private var connectJob: Job? = null
  private var usingSignalR: Boolean = false
  private var messageSeq: Int = 1

  fun subscribe(symbol: String) {
    val cleanSymbol = symbol.trim()
    if (cleanSymbol.isEmpty()) return
    subscribeToSymbols(setOf(cleanSymbol))
  }

  fun subscribeToSymbols(symbols: Set<String>) {
    val cleanSet = symbols.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    if (cleanSet.isEmpty()) return
    val previousSet = subscribedSymbols
    if (cleanSet == previousSet && activeWebSocket != null && _status.value == QuoteStreamStatus.LIVE) {
      return
    }
    subscribedSymbols = cleanSet

    val ws = activeWebSocket
    if (ws != null && _status.value == QuoteStreamStatus.LIVE) {
      val added = cleanSet - previousSet
      val removed = previousSet - cleanSet
      sendSubscribeDiff(ws, added, removed)
      return
    }

    if (_status.value != QuoteStreamStatus.CONNECTING) {
      startConnection()
    }
  }

  fun disconnect() {
    subscribedSymbols = emptySet()
    connectJob?.cancel()
    activeWebSocket?.close(1000, "Closed")
    activeWebSocket = null
    _status.value = QuoteStreamStatus.DISCONNECTED
  }

  private fun startConnection() {
    connectJob?.cancel()
    connectJob =
      scope.launch {
        _status.value = QuoteStreamStatus.CONNECTING
        val signalRUrl = tryNegotiateSignalR()
        if (signalRUrl != null) {
          usingSignalR = true
          openWebSocket(signalRUrl)
        } else {
          usingSignalR = false
          openWebSocket(CORE_WS_URL)
        }
      }
  }

  private fun tryNegotiateSignalR(): String? {
    return runCatching {
      val request = Request.Builder().url(SIGNALR_NEGOTIATE_URL).get().build()
      okHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@runCatching null
        val body = response.body?.string().orEmpty()
        val json = JSONObject(body)
        val token = json.optString("ConnectionToken")
        if (token.isBlank()) return@runCatching null
        val encodedToken = URLEncoder.encode(token, "UTF-8")
        "$SIGNALR_WS_BASE?transport=webSockets&clientProtocol=1.5&connectionToken=$encodedToken&connectionData=%5B%7B%22name%22%3A%22quoteshub%22%7D%5D"
      }
    }.getOrNull()
  }

  private fun openWebSocket(url: String) {
    activeWebSocket?.cancel()
    val request = Request.Builder().url(url).build()
    activeWebSocket =
      okHttpClient.newWebSocket(
        request,
        object : WebSocketListener() {
          override fun onOpen(webSocket: WebSocket, response: Response) {
            _status.value = QuoteStreamStatus.LIVE
            if (subscribedSymbols.isNotEmpty()) {
              sendSubscribeDiff(webSocket, added = subscribedSymbols, removed = emptySet())
            }
          }

          override fun onMessage(webSocket: WebSocket, text: String) {
            handleIncomingPayload(text)
          }

          override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(1000, null)
          }

          override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            scheduleReconnectIfActive()
          }

          override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            if (usingSignalR) {
              usingSignalR = false
              scope.launch { openWebSocket(CORE_WS_URL) }
            } else {
              scheduleReconnectIfActive()
            }
          }
        },
      )
  }

  private fun sendSubscribeDiff(
    webSocket: WebSocket,
    added: Set<String>,
    removed: Set<String>,
  ) {
    if (usingSignalR) {
      if (added.isNotEmpty()) {
        val symbolsJson = JSONArray().apply { added.forEach { put(it) } }
        val invocation =
          JSONObject().apply {
            put("H", "quoteshub")
            put("M", "Subscribe")
            put("A", JSONArray().apply { put(symbolsJson) })
            put("I", messageSeq++)
          }
        webSocket.send(invocation.toString())
      }
    } else {
      if (removed.isNotEmpty()) {
        val unsub =
          JSONObject().apply {
            put("p", "/subscribe/removeList")
            put("i", messageSeq++)
            put("d", JSONArray().apply { removed.forEach { put(it) } })
          }
        webSocket.send(unsub.toString())
      }
      if (added.isNotEmpty()) {
        val addedArr = JSONArray().apply { added.forEach { put(it) } }
        val lastPrices =
          JSONObject().apply {
            put("p", "/lastprices/list")
            put("i", messageSeq++)
            put("d", addedArr)
          }
        val sub =
          JSONObject().apply {
            put("p", "/subscribe/addList")
            put("i", messageSeq++)
            put("d", addedArr)
          }
        webSocket.send(lastPrices.toString())
        webSocket.send(sub.toString())
      }
    }
  }

  private fun scheduleReconnectIfActive() {
    if (subscribedSymbols.isEmpty()) {
      _status.value = QuoteStreamStatus.DISCONNECTED
      return
    }
    _status.value = QuoteStreamStatus.RECONNECTING
    connectJob?.cancel()
    connectJob =
      scope.launch {
        delay(3_000L)
        if (subscribedSymbols.isNotEmpty()) {
          startConnection()
        }
      }
  }

  private fun handleIncomingPayload(text: String) {
    if (text.isBlank() || text == "{}") return
    runCatching {
      val json = JSONObject(text)

      // Format 1: SimpleFX Core WebSocket { p: "/quotes/subscribed" | "/lastprices/list", d: [ { s, b, a, t } ] }
      val dArray = json.optJSONArray("d")
      if (dArray != null) {
        updateQuotesFromArray(dArray)
        return
      }

      // Format 2: SignalR hub invocation messages { M: [ { H: "quoteshub", M: "...", A: [ ... ] } ] }
      val mArray = json.optJSONArray("M")
      if (mArray != null) {
        for (i in 0 until mArray.length()) {
          val hubMsg = mArray.optJSONObject(i) ?: continue
          val args = hubMsg.optJSONArray("A") ?: continue
          for (j in 0 until args.length()) {
            val argArr = args.optJSONArray(j)
            if (argArr != null) {
              updateQuotesFromArray(argArr)
            } else {
              args.optJSONObject(j)?.let { updateSingleQuote(it) }
            }
          }
        }
      }
    }
  }

  private fun updateQuotesFromArray(array: JSONArray) {
    val updated = _quotes.value.toMutableMap()
    for (i in 0 until array.length()) {
      val item = array.optJSONObject(i) ?: continue
      val tick = parseQuoteObject(item, updated) ?: continue
      updated[tick.symbol] = tick
    }
    _quotes.value = updated
  }

  private fun updateSingleQuote(obj: JSONObject) {
    val updated = _quotes.value.toMutableMap()
    val tick = parseQuoteObject(obj, updated) ?: return
    updated[tick.symbol] = tick
    _quotes.value = updated
  }

  private fun parseQuoteObject(obj: JSONObject, existing: Map<String, QuoteTick>): QuoteTick? {
    val symbol =
      obj.optString("s").takeIf { it.isNotBlank() }
        ?: obj.optString("symbol").takeIf { it.isNotBlank() }
        ?: return null
    val bid =
      obj.optDouble("b", Double.NaN).takeIf { it.isFinite() }
        ?: obj.optDouble("bid", Double.NaN).takeIf { it.isFinite() }
        ?: return null
    val ask =
      obj.optDouble("a", Double.NaN).takeIf { it.isFinite() }
        ?: obj.optDouble("ask", Double.NaN).takeIf { it.isFinite() }
        ?: bid

    val prev = existing[symbol]
    val bidDir =
      when {
        prev == null -> TickDirection.NEUTRAL
        bid > prev.bid -> TickDirection.UP
        bid < prev.bid -> TickDirection.DOWN
        else -> prev.bidDirection
      }
    val askDir =
      when {
        prev == null -> TickDirection.NEUTRAL
        ask > prev.ask -> TickDirection.UP
        ask < prev.ask -> TickDirection.DOWN
        else -> prev.askDirection
      }

    return QuoteTick(
      symbol = symbol,
      bid = bid,
      ask = ask,
      timestampMillis = System.currentTimeMillis(),
      bidDirection = bidDir,
      askDirection = askDir,
    )
  }
}
