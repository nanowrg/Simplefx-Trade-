package com.example.data.remote

import com.example.domain.model.AccountInfo
import com.example.domain.model.CandleBar
import com.example.domain.model.Instrument
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.OpenPosition
import com.example.domain.model.OrderSide
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class SimpleFxApiException(
  message: String,
  val statusCode: Int? = null,
) : Exception(message)

class SimpleFxApiClient(
  private val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .build()
) {
  companion object {
    const val BASE_URL = "https://rest.simplefx.com"
    const val CANDLES_URL = "https://candles-core.simplefx.com"
    const val INSTRUMENTS_URL = "https://simplefx.com/utils/instruments.json"
    private const val TOKEN_VALIDITY_MILLIS = 50L * 60L * 1000L // Renew before 55-minute expiry
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  }

  private val authMutex = Mutex()
  private var cachedToken: String? = null
  private var cachedCredentialsKey: String? = null
  private var tokenExpiresAtMillis: Long = 0L

  fun invalidateToken() {
    cachedToken = null
    tokenExpiresAtMillis = 0L
  }

  suspend fun authenticate(clientId: String, clientSecret: String, forceRefresh: Boolean = false): String =
    authMutex.withLock {
      val credKey = "$clientId:$clientSecret"
      val now = System.currentTimeMillis()
      if (
        !forceRefresh &&
          cachedToken != null &&
          cachedCredentialsKey == credKey &&
          now < tokenExpiresAtMillis
      ) {
        return@withLock cachedToken!!
      }

      if (clientId.isBlank() || clientSecret.isBlank()) {
        throw SimpleFxApiException("Configura tu API Key ID y API Secret en Ajustes.")
      }

      val bodyJson =
        JSONObject().apply {
          put("clientId", clientId.trim())
          put("clientSecret", clientSecret.trim())
        }

      val request =
        Request.Builder()
          .url("$BASE_URL/api/v3/auth/key")
          .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
          .header("Accept", "application/json")
          .build()

      val responseText = executeRequest(request)
      val token = extractToken(responseText)
      if (token.isBlank()) {
        throw SimpleFxApiException("No se recibió token de acceso de SimpleFX.")
      }

      cachedToken = token
      cachedCredentialsKey = credKey
      tokenExpiresAtMillis = System.currentTimeMillis() + TOKEN_VALIDITY_MILLIS
      return@withLock token
    }

  suspend fun fetchAccounts(clientId: String, clientSecret: String): List<AccountInfo> {
    val responseText =
      executeAuthorizedGet(
        path = "/api/v3/accounts",
        clientId = clientId,
        clientSecret = clientSecret,
      )
    return parseAccounts(responseText)
  }

  suspend fun fetchInstruments(clientId: String? = null, clientSecret: String? = null): List<Instrument> {
    val request =
      Request.Builder()
        .url(INSTRUMENTS_URL)
        .get()
        .header("Accept", "application/json")
        .build()

    val responseText = executeRequest(request)
    return parseInstruments(responseText)
  }

  suspend fun fetchCandles(
    symbol: String,
    periodSeconds: Int,
    timeFromSec: Long,
    timeToSec: Long,
    clientId: String? = null,
    clientSecret: String? = null,
  ): List<CandleBar> {
    val encodedSymbol = URLEncoder.encode(symbol, "UTF-8")
    val query =
      "symbol=$encodedSymbol&cPeriod=$periodSeconds&timeFrom=$timeFromSec&timeTo=$timeToSec"
    val primaryRequest =
      Request.Builder()
        .url("$CANDLES_URL/api/v3/candles?$query")
        .get()
        .header("Accept", "application/json")
        .build()

    val responseText =
      try {
        executeRequest(primaryRequest)
      } catch (primaryErr: SimpleFxApiException) {
        if (!clientId.isNullOrBlank() && !clientSecret.isNullOrBlank()) {
          executeAuthorizedGet(
            path = "/api/v3/candles?$query",
            clientId = clientId,
            clientSecret = clientSecret,
          )
        } else {
          throw primaryErr
        }
      }

    return parseCandles(responseText, timeFromSec, timeToSec)
  }

  suspend fun placeLimitOrder(
    clientId: String,
    clientSecret: String,
    reality: String,
    login: Long,
    symbol: String,
    side: OrderSide,
    quantity: Double,
    limitPrice: Double,
    stopLoss: Double,
    takeProfit: Double?,
  ): String? {
    val payload =
      JSONObject().apply {
        put("Reality", reality.uppercase(Locale.US))
        put("Login", login)
        put("Symbol", symbol)
        put("Side", side.apiValue)
        put("Volume", quantity)
        put("ActivationPrice", limitPrice)
        put("StopLoss", stopLoss)
        if (takeProfit != null && takeProfit > 0.0 && takeProfit.isFinite()) {
          put("TakeProfit", takeProfit)
        }
        put("RequestId", UUID.randomUUID().toString())
      }

    val responseText =
      executeAuthorizedPost(
        path = "/api/v3/trading/orders/pending",
        payload = payload,
        clientId = clientId,
        clientSecret = clientSecret,
      )

    return runCatching {
      val json = JSONObject(responseText)
      val data = json.optJSONObject("data")
      data?.optString("id")?.takeIf { it.isNotBlank() }
        ?: data?.optString("orderId")?.takeIf { it.isNotBlank() }
        ?: json.optString("id").takeIf { it.isNotBlank() }
        ?: json.optString("requestId").takeIf { it.isNotBlank() }
    }.getOrNull()
  }

  suspend fun fetchActivePositions(
    clientId: String,
    clientSecret: String,
    reality: String,
    login: Long,
  ): List<OpenPosition> {
    val payload =
      JSONObject().apply {
        put("Reality", reality.uppercase(Locale.US))
        put("Login", login)
      }

    val responseText =
      try {
        executeAuthorizedPost(
          path = "/api/v3/trading/orders/active",
          payload = payload,
          clientId = clientId,
          clientSecret = clientSecret,
        )
      } catch (e: SimpleFxApiException) {
        if (e.statusCode == 404 || e.statusCode == 405) {
          executeAuthorizedGet(
            path =
              "/api/v3/trading/orders/active?reality=${URLEncoder.encode(reality.uppercase(Locale.US), "UTF-8")}&login=$login",
            clientId = clientId,
            clientSecret = clientSecret,
          )
        } else {
          throw e
        }
      }

    return parseActivePositions(responseText)
  }

  suspend fun closeMarketPosition(
    clientId: String,
    clientSecret: String,
    reality: String,
    login: Long,
    position: OpenPosition,
    volumeToClose: Double,
  ) {
    val upperReality = reality.uppercase(Locale.US)
    val idValue: Any = position.id.toLongOrNull() ?: position.id
    val deletePayload =
      JSONObject().apply {
        put("Id", idValue)
        put("Login", login)
        put("Reality", upperReality)
        put("Volume", volumeToClose)
        put("RequestId", UUID.randomUUID().toString())
      }

    try {
      executeAuthorizedDelete(
        path = "/api/v3/trading/orders/market",
        payload = deletePayload,
        clientId = clientId,
        clientSecret = clientSecret,
      )
    } catch (e: SimpleFxApiException) {
      if (e.statusCode == 404 || e.statusCode == 405) {
        val oppositeSide = if (position.side == OrderSide.BUY) OrderSide.SELL else OrderSide.BUY
        val closeByPayload =
          JSONObject().apply {
            put("Reality", upperReality)
            put("Login", login)
            put("Symbol", position.symbol)
            put("Side", oppositeSide.apiValue)
            put("Volume", volumeToClose)
            put("CloseBy", idValue)
            put("IsFIFO", false)
            put("RequestId", UUID.randomUUID().toString())
          }
        executeAuthorizedPost(
          path = "/api/v3/trading/orders/market",
          payload = closeByPayload,
          clientId = clientId,
          clientSecret = clientSecret,
        )
      } else {
        throw e
      }
    }
  }

  private suspend fun executeAuthorizedGet(
    path: String,
    clientId: String,
    clientSecret: String,
  ): String {
    var token = authenticate(clientId, clientSecret)
    val request =
      Request.Builder()
        .url("$BASE_URL$path")
        .get()
        .header("Accept", "application/json")
        .header("Authorization", "Bearer $token")
        .build()

    return try {
      executeRequest(request)
    } catch (e: SimpleFxApiException) {
      if (e.statusCode == 401) {
        token = authenticate(clientId, clientSecret, forceRefresh = true)
        val retryRequest =
          request.newBuilder().header("Authorization", "Bearer $token").build()
        executeRequest(retryRequest)
      } else {
        throw e
      }
    }
  }

  private suspend fun executeAuthorizedPost(
    path: String,
    payload: JSONObject,
    clientId: String,
    clientSecret: String,
  ): String {
    var token = authenticate(clientId, clientSecret)
    val request =
      Request.Builder()
        .url("$BASE_URL$path")
        .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
        .header("Accept", "application/json")
        .header("Authorization", "Bearer $token")
        .build()

    return try {
      executeRequest(request)
    } catch (e: SimpleFxApiException) {
      if (e.statusCode == 401) {
        token = authenticate(clientId, clientSecret, forceRefresh = true)
        val retryRequest =
          request.newBuilder().header("Authorization", "Bearer $token").build()
        executeRequest(retryRequest)
      } else {
        throw e
      }
    }
  }

  private suspend fun executeAuthorizedDelete(
    path: String,
    payload: JSONObject,
    clientId: String,
    clientSecret: String,
  ): String {
    var token = authenticate(clientId, clientSecret)
    val request =
      Request.Builder()
        .url("$BASE_URL$path")
        .delete(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
        .header("Accept", "application/json")
        .header("Authorization", "Bearer $token")
        .build()

    return try {
      executeRequest(request)
    } catch (e: SimpleFxApiException) {
      if (e.statusCode == 401) {
        token = authenticate(clientId, clientSecret, forceRefresh = true)
        val retryRequest =
          request.newBuilder().header("Authorization", "Bearer $token").build()
        executeRequest(retryRequest)
      } else {
        throw e
      }
    }
  }

  private suspend fun executeRequest(request: Request): String =
    withContext(Dispatchers.IO) {
      try {
        okHttpClient.newCall(request).execute().use { response ->
          val bodyString = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            val errorMsg = parseErrorMessage(bodyString, response.code)
            throw SimpleFxApiException(errorMsg, response.code)
          }
          bodyString
        }
      } catch (e: SimpleFxApiException) {
        throw e
      } catch (e: IOException) {
        throw SimpleFxApiException("Error de red: ${e.localizedMessage ?: "Sin conexión"}")
      }
    }

  private fun parseErrorMessage(body: String, statusCode: Int): String {
    if (body.isNotBlank()) {
      runCatching {
        val obj = JSONObject(body)
        val message =
          obj.optString("message").takeIf { it.isNotBlank() }
            ?: obj.optString("error").takeIf { it.isNotBlank() }
            ?: obj.optJSONObject("data")?.optString("message")?.takeIf { it.isNotBlank() }
        if (message != null) {
          if (statusCode == 409 && message.contains("price", ignoreCase = true)) {
            return "$message (HTTP 409): El Entry o SL/TP está dentro de la distancia mínima del mercado (stopsLevel) o fuera de rango válido."
          }
          return "$message (HTTP $statusCode)"
        }
      }
    }
    return when (statusCode) {
      401 -> "Credenciales API inválidas o expiradas (HTTP 401)"
      403 -> "Acceso denegado por SimpleFX (HTTP 403)"
      409 -> "Precios inválidos o demasiado cerca del mercado actual (HTTP 409)"
      429 -> "Límite de peticiones excedido (HTTP 429)"
      else -> "Error del servidor SimpleFX (HTTP $statusCode)"
    }
  }

  private fun extractToken(rawJson: String): String {
    val json = JSONObject(rawJson)
    val dataObj = json.optJSONObject("data")
    return dataObj?.optString("token")?.takeIf { it.isNotBlank() }
      ?: json.optString("token").takeIf { it.isNotBlank() }
      ?: dataObj?.optString("accessToken")?.takeIf { it.isNotBlank() }
      ?: json.optString("accessToken")
  }

  private fun parseAccounts(rawJson: String): List<AccountInfo> {
    val trimmed = rawJson.trim()
    val array: JSONArray =
      when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        trimmed.startsWith("{") -> {
          val root = JSONObject(trimmed)
          root.optJSONArray("data")
            ?: root.optJSONArray("accounts")
            ?: JSONArray().apply {
              root.optJSONObject("data")?.let { put(it) } ?: put(root)
            }
        }
        else -> return emptyList()
      }

    val result = mutableListOf<AccountInfo>()
    for (i in 0 until array.length()) {
      val item = array.optJSONObject(i) ?: continue
      val login =
        item.optString("login").takeIf { it.isNotBlank() }
          ?: item.optLong("login").takeIf { it > 0L }?.toString()
          ?: item.optString("id").ifBlank { "Cuenta ${i + 1}" }
      val reality = item.optString("reality", "LIVE").uppercase(Locale.US)
      val currency = item.optString("currency", "USD").uppercase(Locale.US)
      val balance = item.optDouble("balance", 0.0)
      val equity =
        if (item.has("equity") && !item.isNull("equity")) {
          item.optDouble("equity", balance)
        } else {
          balance + item.optDouble("floatingPnl", 0.0)
        }
      val floatingPnl =
        if (item.has("floatingPnl") && !item.isNull("floatingPnl")) {
          item.optDouble("floatingPnl", equity - balance)
        } else {
          equity - balance
        }

      result.add(
        AccountInfo(
          login = login,
          reality = reality,
          currency = currency,
          balance = balance,
          equity = equity,
          floatingPnl = floatingPnl,
        )
      )
    }
    return result
  }

  private fun parseInstruments(rawJson: String): List<Instrument> {
    val trimmed = rawJson.trim()
    if (trimmed.isEmpty()) return emptyList()

    val instruments = mutableListOf<Instrument>()

    fun parseObject(symbolFallback: String?, obj: JSONObject) {
      val symbol =
        obj.optString("symbol").takeIf { it.isNotBlank() }
          ?: symbolFallback?.takeIf { it.isNotBlank() }
          ?: return
      val name =
        obj.optString("friendlyName").takeIf { it.isNotBlank() }
          ?: obj.optString("description").takeIf { it.isNotBlank() && it != symbol }
          ?: obj.optString("name").takeIf { it.isNotBlank() }
          ?: symbol
      val rawType =
        obj.optString("type").takeIf { it.isNotBlank() }
          ?: obj.optString("securitie").takeIf { it.isNotBlank() }
          ?: obj.optString("category").takeIf { it.isNotBlank() }
          ?: obj.optString("group").takeIf { it.isNotBlank() }
          ?: ""
      val digits = obj.optInt("digits", inferDigits(symbol, rawType))
      val pointValue =
        obj.optDouble("pointValue", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: obj.optDouble("pipValue", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: 0.0
      val contractSize =
        obj.optDouble("contractSize", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: obj.optDouble("lotSize", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: inferContractSize(symbol, rawType)
      val step =
        obj.optDouble("step", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: obj.optDouble("minVolume", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: 0.01
      val priceStep =
        obj.optDouble("priceStep", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: obj.optDouble("tickSize", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: obj.optDouble("tick", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: 0.0
      val stopsLevel =
        obj.optInt("stopsLevel", -1).takeIf { it >= 0 }
          ?: obj.optInt("stopLevel", -1).takeIf { it >= 0 }
          ?: obj.optInt("minStopLevel", -1).takeIf { it >= 0 }
          ?: 0
      val quoteCurrency =
        obj.optString("priceCurrency").takeIf { it.isNotBlank() }
          ?: obj.optString("quoteCurrency", "USD").ifBlank { "USD" }

      instruments.add(
        Instrument(
          symbol = symbol,
          name = name,
          category = mapCategory(symbol, rawType),
          digits = digits,
          pointValue = pointValue,
          contractSize = contractSize,
          step = step,
          quoteCurrency = quoteCurrency,
          priceStep = priceStep,
          stopsLevel = stopsLevel,
        )
      )
    }

    if (trimmed.startsWith("[")) {
      val arr = JSONArray(trimmed)
      for (i in 0 until arr.length()) {
        arr.optJSONObject(i)?.let { parseObject(null, it) }
      }
    } else if (trimmed.startsWith("{")) {
      val root = JSONObject(trimmed)
      val dataArray = root.optJSONArray("data") ?: root.optJSONArray("instruments")
      if (dataArray != null) {
        for (i in 0 until dataArray.length()) {
          dataArray.optJSONObject(i)?.let { parseObject(null, it) }
        }
      } else {
        val mapObject = root.optJSONObject("data") ?: root.optJSONObject("instruments") ?: root
        val keys = mapObject.keys()
        while (keys.hasNext()) {
          val key = keys.next()
          val entry = mapObject.optJSONObject(key)
          if (entry != null) {
            parseObject(key, entry)
          }
        }
      }
    }

    return instruments.sortedBy { it.symbol }
  }

  private fun mapCategory(symbol: String, rawType: String): InstrumentCategory {
    val upperType = rawType.uppercase(Locale.US)
    val upperSymbol = symbol.uppercase(Locale.US)
    return when {
      upperType.contains("CRYPTO") ||
        upperSymbol.startsWith("BTC") ||
        upperSymbol.startsWith("ETH") ||
        upperSymbol.startsWith("SOL") ||
        upperSymbol.startsWith("XRP") ||
        upperSymbol.startsWith("LTC") ||
        upperSymbol.startsWith("BNB") ||
        upperSymbol.startsWith("ADA") ||
        upperSymbol.startsWith("DOGE") -> InstrumentCategory.CRYPTO
      upperType.contains("FOREX") ||
        upperType.contains("FX") ||
        upperType.contains("CURRENCY") ||
        (upperSymbol.length == 6 &&
          listOf("EUR", "USD", "GBP", "JPY", "AUD", "CAD", "CHF", "NZD").any {
            upperSymbol.startsWith(it)
          }) -> InstrumentCategory.FOREX
      upperType.contains("INDEX") ||
        upperType.contains("INDICES") ||
        upperSymbol.contains("US30") ||
        upperSymbol.contains("SPX") ||
        upperSymbol.contains("NDX") ||
        upperSymbol.contains("NAS") ||
        upperSymbol.contains("DAX") ||
        upperSymbol.contains("UK100") -> InstrumentCategory.INDICES
      upperType.contains("COMMOD") ||
        upperType.contains("METAL") ||
        upperType.contains("ENERGY") ||
        upperSymbol.startsWith("XAU") ||
        upperSymbol.startsWith("XAG") ||
        upperSymbol.contains("OIL") ||
        upperSymbol.contains("WTI") ||
        upperSymbol.contains("BRENT") -> InstrumentCategory.COMMODITIES
      upperType.contains("EQUIT") || upperType.contains("STOCK") -> InstrumentCategory.EQUITIES
      else -> InstrumentCategory.OTHER
    }
  }

  private fun inferDigits(symbol: String, rawType: String): Int {
    val upper = symbol.uppercase(Locale.US)
    return when {
      upper.contains("JPY") -> 3
      mapCategory(symbol, rawType) == InstrumentCategory.FOREX -> 5
      upper.startsWith("BTC") || upper.startsWith("XAU") -> 2
      else -> 2
    }
  }

  private fun inferContractSize(symbol: String, rawType: String): Double =
    when (mapCategory(symbol, rawType)) {
      InstrumentCategory.FOREX -> 100_000.0
      InstrumentCategory.COMMODITIES -> if (symbol.uppercase(Locale.US).startsWith("XAU")) 100.0 else 1.0
      else -> 1.0
    }

  private fun parseCandles(rawJson: String, timeFromSec: Long, timeToSec: Long): List<CandleBar> {
    val trimmed = rawJson.trim()
    if (trimmed.isEmpty()) return emptyList()

    val array: JSONArray =
      when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        trimmed.startsWith("{") -> {
          val root = JSONObject(trimmed)
          root.optJSONArray("data") ?: root.optJSONArray("candles") ?: return emptyList()
        }
        else -> return emptyList()
      }

    val allBars = mutableListOf<CandleBar>()
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      val high =
        obj.optDouble("high", Double.NaN).takeIf { it.isFinite() }
          ?: obj.optDouble("h", Double.NaN).takeIf { it.isFinite() }
          ?: continue
      val low =
        obj.optDouble("low", Double.NaN).takeIf { it.isFinite() }
          ?: obj.optDouble("l", Double.NaN).takeIf { it.isFinite() }
          ?: continue
      val open =
        obj.optDouble("open", Double.NaN).takeIf { it.isFinite() }
          ?: obj.optDouble("o", Double.NaN).takeIf { it.isFinite() }
          ?: high
      val close =
        obj.optDouble("close", Double.NaN).takeIf { it.isFinite() }
          ?: obj.optDouble("c", Double.NaN).takeIf { it.isFinite() }
          ?: low
      val rawTime =
        obj.optLong("time", -1L).takeIf { it > 0L }
          ?: obj.optLong("t", -1L).takeIf { it > 0L }
          ?: obj.optLong("timestamp", -1L).takeIf { it > 0L }
          ?: 0L
      val timeSec = if (rawTime > 10_000_000_000L) rawTime / 1000L else rawTime

      if (high > 0.0 && low > 0.0 && high >= low) {
        allBars.add(
          CandleBar(
            timeEpochSec = timeSec,
            open = open,
            high = high,
            low = low,
            close = close,
          )
        )
      }
    }

    if (allBars.isEmpty()) return emptyList()
    val hasTimestamps = allBars.any { it.timeEpochSec > 0L }
    if (!hasTimestamps) return allBars

    val strictlyInside =
      allBars.filter { it.timeEpochSec in timeFromSec until timeToSec }
    if (strictlyInside.isNotEmpty()) return strictlyInside

    val inclusive =
      allBars.filter { it.timeEpochSec in timeFromSec..timeToSec }
    return if (inclusive.isNotEmpty()) inclusive else allBars
  }

  private fun parseActivePositions(rawJson: String): List<OpenPosition> {
    val trimmed = rawJson.trim()
    if (trimmed.isEmpty()) return emptyList()

    val marketArray: JSONArray =
      when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        trimmed.startsWith("{") -> {
          val root = JSONObject(trimmed)
          val dataObj = root.optJSONObject("data")
          dataObj?.optJSONArray("marketOrders")
            ?: root.optJSONArray("marketOrders")
            ?: dataObj?.optJSONArray("positions")
            ?: root.optJSONArray("positions")
            ?: root.optJSONArray("data")
            ?: root.optJSONArray("orders")
            ?: return emptyList()
        }
        else -> return emptyList()
      }

    val positions = mutableListOf<OpenPosition>()
    for (i in 0 until marketArray.length()) {
      val obj = marketArray.optJSONObject(i) ?: continue
      val rawType =
        (obj.optString("type").takeIf { it.isNotBlank() }
            ?: obj.optString("orderType").takeIf { it.isNotBlank() }
            ?: "")
          .uppercase(Locale.US)
      if (
        rawType.contains("PENDING") ||
          rawType.contains("LIMIT") ||
          rawType.contains("STOP") ||
          obj.optBoolean("isPending", false)
      ) {
        continue
      }

      val id =
        obj.optString("id").takeIf { it.isNotBlank() }
          ?: obj.optLong("id", -1L).takeIf { it > 0L }?.toString()
          ?: obj.optString("positionId").takeIf { it.isNotBlank() }
          ?: continue
      val symbol =
        obj.optString("symbol").takeIf { it.isNotBlank() }
          ?: obj.optString("instrument").takeIf { it.isNotBlank() }
          ?: continue
      val rawSide =
        (obj.optString("side").takeIf { it.isNotBlank() }
            ?: obj.optString("direction").takeIf { it.isNotBlank() }
            ?: obj.optString("cmd").takeIf { it.isNotBlank() }
            ?: "")
          .uppercase(Locale.US)
      val side =
        when {
          rawSide == "SELL" || rawSide == "1" || rawSide == "SHORT" -> OrderSide.SELL
          else -> OrderSide.BUY
        }
      val volume =
        obj.optDouble("volume", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: obj.optDouble("amount", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: continue
      val openPrice =
        obj.optDouble("openPrice", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: obj.optDouble("price", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: 0.0
      val currentPrice =
        obj.optDouble("currentPrice", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: obj.optDouble("closePrice", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: obj.optDouble("marketPrice", Double.NaN).takeIf { it.isFinite() && it > 0.0 }
          ?: openPrice
      val stopLoss =
        obj.optDouble("stopLoss", 0.0).takeIf { it.isFinite() && it > 0.0 } ?: 0.0
      val takeProfit =
        obj.optDouble("takeProfit", 0.0).takeIf { it.isFinite() && it > 0.0 } ?: 0.0
      val profit = obj.optDouble("profit", 0.0).takeIf { it.isFinite() } ?: 0.0
      val swap =
        obj.optDouble("swaps", Double.NaN).takeIf { it.isFinite() }
          ?: obj.optDouble("swap", Double.NaN).takeIf { it.isFinite() }
          ?: 0.0
      val commission = obj.optDouble("commission", 0.0).takeIf { it.isFinite() } ?: 0.0
      val rawTime =
        obj.optLong("openTime", -1L).takeIf { it > 0L }
          ?: obj.optLong("createTime", -1L).takeIf { it > 0L }
          ?: 0L
      val openTimeSec = if (rawTime > 10_000_000_000L) rawTime / 1000L else rawTime

      positions.add(
        OpenPosition(
          id = id,
          symbol = symbol,
          side = side,
          volume = volume,
          openPrice = openPrice,
          currentPrice = currentPrice,
          stopLoss = stopLoss,
          takeProfit = takeProfit,
          profit = profit,
          swap = swap,
          commission = commission,
          openTimeEpochSec = openTimeSec,
        )
      )
    }

    return positions
  }
}
