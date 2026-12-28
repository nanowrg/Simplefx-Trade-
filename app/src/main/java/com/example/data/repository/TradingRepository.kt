package com.example.data.repository

import com.example.data.local.SettingsPreferences
import com.example.data.remote.QuoteStreamStatus
import com.example.data.remote.SimpleFxApiClient
import com.example.data.remote.SimpleFxQuotesClient
import com.example.domain.model.AccountInfo
import com.example.domain.model.AppThemeId
import com.example.domain.model.CandleBar
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.EquityPoint
import com.example.domain.model.Instrument
import com.example.domain.model.OpenPosition
import com.example.domain.model.OrbBox
import com.example.domain.model.OrbChartSnapshot
import com.example.domain.model.OrbSessionPreference
import com.example.domain.model.OrbSessionResolver
import com.example.domain.model.OrderSide
import com.example.domain.model.QuoteTick
import com.example.domain.model.UserSettings
import com.example.domain.model.WatchedTpTarget
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class TradingRepository(
  private val prefs: SettingsPreferences,
  private val apiClient: SimpleFxApiClient = SimpleFxApiClient(),
  private val quotesClient: SimpleFxQuotesClient = SimpleFxQuotesClient(),
) {
  val settingsFlow: Flow<UserSettings> = prefs.settingsFlow
  val watchedTpTargetsFlow: Flow<List<WatchedTpTarget>> = prefs.watchedTpTargetsFlow
  val equityHistoryFlow: Flow<List<EquityPoint>> = prefs.equityHistoryFlow
  val liveQuotes: StateFlow<Map<String, QuoteTick>> = quotesClient.quotes
  val quoteStreamStatus: StateFlow<QuoteStreamStatus> = quotesClient.status

  suspend fun saveSettings(
    apiKeyId: String,
    apiSecret: String,
    defaultLotSize: Double,
    defaultRatio: Double,
    selectedTheme: AppThemeId,
    notificationsEnabled: Boolean,
    instantOrderMode: Boolean,
  ) {
    apiClient.invalidateToken()
    prefs.saveSettings(
      apiKeyId = apiKeyId,
      apiSecret = apiSecret,
      defaultLotSize = defaultLotSize,
      defaultRatio = defaultRatio,
      selectedTheme = selectedTheme,
      notificationsEnabled = notificationsEnabled,
      instantOrderMode = instantOrderMode,
    )
  }

  suspend fun updateQuickLotAndRatio(defaultLotSize: Double, defaultRatio: Double) =
    prefs.updateQuickLotAndRatio(defaultLotSize, defaultRatio)

  suspend fun updateInstantOrderMode(enabled: Boolean) =
    prefs.updateInstantOrderMode(enabled)

  suspend fun updateTheme(themeId: AppThemeId) = prefs.updateTheme(themeId)

  suspend fun updateNotificationsEnabled(enabled: Boolean) =
    prefs.updateNotificationsEnabled(enabled)

  suspend fun updateSelectedSymbol(symbol: String) = prefs.updateSelectedSymbol(symbol)

  suspend fun updateSelectedAccount(login: String) = prefs.updateSelectedAccount(login)

  suspend fun toggleFavorite(symbol: String) = prefs.toggleFavoriteSymbol(symbol)

  suspend fun addWatchedTarget(target: WatchedTpTarget) = prefs.addWatchedTarget(target)

  suspend fun removeWatchedTarget(targetId: String) = prefs.removeWatchedTarget(targetId)

  suspend fun saveEquityHistory(points: List<EquityPoint>) = prefs.saveEquityHistory(points)

  suspend fun getLastUpdateCheckMillis(): Long = prefs.getLastUpdateCheckMillis()

  suspend fun setLastUpdateCheckMillis(timestampMillis: Long) =
    prefs.setLastUpdateCheckMillis(timestampMillis)

  suspend fun fetchInstruments(settings: UserSettings): List<Instrument> =
    apiClient.fetchInstruments(
      clientId = settings.apiKeyId.takeIf { it.isNotBlank() },
      clientSecret = settings.apiSecret.takeIf { it.isNotBlank() },
    )

  suspend fun fetchAccounts(settings: UserSettings): List<AccountInfo> =
    apiClient.fetchAccounts(settings.apiKeyId, settings.apiSecret)

  suspend fun fetchOrbBox(
    instrument: Instrument,
    preference: OrbSessionPreference,
    settings: UserSettings,
  ): OrbBox {
    val session = OrbSessionResolver.resolveSession(instrument, preference)
    val nowMillis = System.currentTimeMillis()
    val clientId = settings.apiKeyId.takeIf { it.isNotBlank() }
    val clientSecret = settings.apiSecret.takeIf { it.isNotBlank() }

    for (daysBack in 0..4) {
      val window =
        OrbSessionResolver.computeLatestWindow(
          session = session,
          nowMillis = nowMillis,
          tradingDaysBack = daysBack,
        )
      val fromSec = window.startMillis / 1000L
      val effectiveEndMillis =
        if (window.isForming) nowMillis.coerceAtMost(window.endMillis) else window.endMillis
      val toSec = (effectiveEndMillis / 1000L).coerceAtLeast(fromSec + 60L)

      val minuteBars =
        apiClient.fetchCandles(
          symbol = instrument.symbol,
          periodSeconds = 60,
          timeFromSec = fromSec,
          timeToSec = toSec,
          clientId = clientId,
          clientSecret = clientSecret,
        )
      val bars =
        if (minuteBars.isNotEmpty()) {
          minuteBars
        } else {
          apiClient.fetchCandles(
            symbol = instrument.symbol,
            periodSeconds = 300,
            timeFromSec = fromSec,
            timeToSec = toSec,
            clientId = clientId,
            clientSecret = clientSecret,
          )
        }

      if (bars.isNotEmpty()) {
        val high = bars.maxOf { it.high }
        val low = bars.minOf { it.low }
        return OrbBox(
          symbol = instrument.symbol,
          session = session,
          window = window,
          high = high,
          low = low,
          candleCount = bars.size,
          isForming = window.isForming,
        )
      }
    }

    throw IllegalStateException(
      "Sin datos de velas para la caja ORB (${session.shortLabel}) en ${instrument.symbol}."
    )
  }

  /**
   * Loads a complete ORB Evo chart snapshot strictly for allowed indices during their active
   * 3h 30m window (1h 30m formation + 2h breakout window). Returns null if the asset is not
   * an allowed index or the session is currently outside the active window.
   */
  suspend fun fetchOrbChartSnapshot(
    instrument: Instrument,
    timeframe: ChartTimeframe,
    settings: UserSettings,
    nowMillis: Long = System.currentTimeMillis(),
  ): OrbChartSnapshot? = coroutineScope {
    val indexSpec = OrbSessionResolver.resolveIndexSpec(instrument) ?: return@coroutineScope null
    val window =
      OrbSessionResolver.computeActiveWindow(
        session = indexSpec.session,
        nowMillis = nowMillis,
      ) ?: return@coroutineScope null

    val clientId = settings.apiKeyId.takeIf { it.isNotBlank() }
    val clientSecret = settings.apiSecret.takeIf { it.isNotBlank() }
    val nowSec = nowMillis / 1000L
    val boxFromSec = window.startMillis / 1000L
    val boxEndMillis =
      if (window.isForming) nowMillis.coerceAtMost(window.endMillis) else window.endMillis
    val boxToSec = (boxEndMillis / 1000L).coerceAtLeast(boxFromSec + 60L)

    // Pre-buffer before box start so the chart frames context nicely on every timeframe
    val preBufferSec =
      when (timeframe) {
        ChartTimeframe.M1 -> 25L * 60L
        ChartTimeframe.M5 -> 75L * 60L
        ChartTimeframe.M15 -> 4L * 3600L
        ChartTimeframe.H1 -> 24L * 3600L
      }
    val displayFromSec = (boxFromSec - preBufferSec).coerceAtLeast(0L)
    val displayToSec = nowSec.coerceAtLeast(displayFromSec + timeframe.periodSeconds.toLong())

    // 1. Display timeframe candles
    val displayDeferred =
      async {
        apiClient.fetchCandles(
          symbol = instrument.symbol,
          periodSeconds = timeframe.periodSeconds,
          timeFromSec = displayFromSec,
          timeToSec = displayToSec,
          clientId = clientId,
          clientSecret = clientSecret,
        )
      }

    // 2. Exact formation-window candles (1m preferred, fallback 5m) so the box never shifts by TF
    val boxDeferred =
      async {
        val m1Bars =
          apiClient.fetchCandles(
            symbol = instrument.symbol,
            periodSeconds = 60,
            timeFromSec = boxFromSec,
            timeToSec = boxToSec,
            clientId = clientId,
            clientSecret = clientSecret,
          )
        if (m1Bars.isNotEmpty()) {
          m1Bars
        } else {
          apiClient.fetchCandles(
            symbol = instrument.symbol,
            periodSeconds = 300,
            timeFromSec = boxFromSec,
            timeToSec = boxToSec,
            clientId = clientId,
            clientSecret = clientSecret,
          )
        }
      }

    // 3. Canonical 5m breakout candles (reused from display when timeframe == M5)
    val breakout5mDeferred =
      if (timeframe == ChartTimeframe.M5) {
        null
      } else {
        async {
          apiClient.fetchCandles(
            symbol = instrument.symbol,
            periodSeconds = 300,
            timeFromSec = boxFromSec,
            timeToSec = nowSec.coerceAtLeast(boxFromSec + 300L),
            clientId = clientId,
            clientSecret = clientSecret,
          )
        }
      }

    // 4. 1H candles (~22 days back = 528h) for accurate recursive EMA 200 1H even across weekends
    val ema1hDeferred =
      async {
        runCatching {
          val emaFromSec = (nowSec - 528L * 3600L).coerceAtLeast(0L)
          apiClient.fetchCandles(
            symbol = instrument.symbol,
            periodSeconds = 3600,
            timeFromSec = emaFromSec,
            timeToSec = nowSec,
            clientId = clientId,
            clientSecret = clientSecret,
          )
        }.getOrDefault(emptyList())
      }

    val displayCandles = displayDeferred.await().sortedBy { it.timeEpochSec }
    val rawBoxBars = boxDeferred.await()
    val canonical5mBars = breakout5mDeferred?.await() ?: displayCandles
    val hourlyBars = ema1hDeferred.await()

    val boxBars =
      if (rawBoxBars.isNotEmpty()) {
        rawBoxBars
      } else {
        displayCandles.filter {
          it.timeEpochSec >= boxFromSec && it.timeEpochSec < (window.endMillis / 1000L)
        }
      }

    if (boxBars.isEmpty() || displayCandles.isEmpty()) {
      throw IllegalStateException(
        "Esperando velas de ${instrument.symbol} para dibujar la caja ORB."
      )
    }

    val orbHigh = boxBars.maxOf { it.high }
    val orbLow = boxBars.minOf { it.low }
    val orbSize = (orbHigh - orbLow).coerceAtLeast(0.0)
    val (ampPct, ampStatus) = OrbSessionResolver.evaluateAmplitude(orbHigh, orbLow, indexSpec)

    val breakout =
      OrbSessionResolver.detectBreakout(
        window = window,
        orbHigh = orbHigh,
        orbLow = orbLow,
        confirmedBars = canonical5mBars,
        barPeriodSeconds = 300L,
        nowMillis = nowMillis,
      )

    val emaSeries = OrbSessionResolver.calculateEma200Series(hourlyBars)
    val alignedEma = OrbSessionResolver.alignEmaToCandles(displayCandles, emaSeries)
    val latestEma = emaSeries.lastOrNull()?.value

    OrbChartSnapshot(
      instrument = instrument,
      indexSpec = indexSpec,
      window = window,
      timeframe = timeframe,
      candles = displayCandles,
      ema200ByCandleIndex = alignedEma,
      latestEma200 = latestEma,
      orbHigh = orbHigh,
      orbLow = orbLow,
      boxCandleCount = boxBars.size,
      amplitudePct = ampPct,
      amplitudeStatus = ampStatus,
      breakout = breakout,
      extUp05 = orbHigh + orbSize * 0.5,
      extUp10 = orbHigh + orbSize,
      extDn05 = orbLow - orbSize * 0.5,
      extDn10 = orbLow - orbSize,
      updatedAtMillis = nowMillis,
    )
  }

  suspend fun placeLimitOrder(
    settings: UserSettings,
    reality: String,
    login: Long,
    symbol: String,
    side: OrderSide,
    quantity: Double,
    limitPrice: Double,
    stopLoss: Double,
    takeProfit: Double?,
  ): String? =
    apiClient.placeLimitOrder(
      clientId = settings.apiKeyId,
      clientSecret = settings.apiSecret,
      reality = reality,
      login = login,
      symbol = symbol,
      side = side,
      quantity = quantity,
      limitPrice = limitPrice,
      stopLoss = stopLoss,
      takeProfit = takeProfit,
    )

  suspend fun fetchActivePositions(
    settings: UserSettings,
    reality: String,
    login: Long,
  ): List<OpenPosition> =
    apiClient.fetchActivePositions(
      clientId = settings.apiKeyId,
      clientSecret = settings.apiSecret,
      reality = reality,
      login = login,
    )

  suspend fun closePosition(
    settings: UserSettings,
    reality: String,
    login: Long,
    position: OpenPosition,
    volumeToClose: Double,
  ) =
    apiClient.closeMarketPosition(
      clientId = settings.apiKeyId,
      clientSecret = settings.apiSecret,
      reality = reality,
      login = login,
      position = position,
      volumeToClose = volumeToClose,
    )

  suspend fun fetchRecentCandles(
    symbol: String,
    timeframe: ChartTimeframe,
    settings: UserSettings,
  ): List<CandleBar> {
    val nowSec = System.currentTimeMillis() / 1000L
    val fromSec = (nowSec - timeframe.lookbackSeconds).coerceAtLeast(0L)
    return apiClient.fetchCandles(
      symbol = symbol,
      periodSeconds = timeframe.periodSeconds,
      timeFromSec = fromSec,
      timeToSec = nowSec,
      clientId = settings.apiKeyId.takeIf { it.isNotBlank() },
      clientSecret = settings.apiSecret.takeIf { it.isNotBlank() },
    )
  }

  fun subscribeToQuotes(symbol: String) {
    quotesClient.subscribe(symbol)
  }

  fun subscribeToSymbols(symbols: Set<String>) {
    quotesClient.subscribeToSymbols(symbols)
  }

  fun disconnectQuotes() {
    quotesClient.disconnect()
  }
}
