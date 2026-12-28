package com.example.domain.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class OrbMarketSession(
  val label: String,
  val shortLabel: String,
  val zoneId: String,
  val openHour: Int,
  val openMinute: Int,
) {
  NEW_YORK(
    label = "Bolsa Americana (NY)",
    shortLabel = "NY",
    zoneId = "America/New_York",
    openHour = 9,
    openMinute = 30,
  ),
  TOKYO(
    label = "Bolsa de Tokio (TSE)",
    shortLabel = "Tokio",
    zoneId = "Asia/Tokyo",
    openHour = 9,
    openMinute = 0,
  ),
  BERLIN(
    label = "Bolsa Europea (CET)",
    shortLabel = "Europa",
    zoneId = "Europe/Berlin",
    openHour = 9,
    openMinute = 0,
  ),
  LONDON(
    label = "Bolsa de Londres (LSE)",
    shortLabel = "Londres",
    zoneId = "Europe/London",
    openHour = 8,
    openMinute = 0,
  ),
  HONG_KONG(
    label = "Bolsa de Hong Kong (HKEX)",
    shortLabel = "HK",
    zoneId = "Asia/Hong_Kong",
    openHour = 9,
    openMinute = 30,
  ),
  SYDNEY(
    label = "Bolsa de Sídney (ASX)",
    shortLabel = "ASX",
    zoneId = "Australia/Sydney",
    openHour = 10,
    openMinute = 0,
  ),
}

enum class OrbSessionPreference(val label: String) {
  AUTO("Auto"),
  NEW_YORK("NY"),
  TOKYO("Tokio");

  fun next(): OrbSessionPreference =
    when (this) {
      AUTO -> NEW_YORK
      NEW_YORK -> TOKYO
      TOKYO -> AUTO
    }
}

/**
 * Exact 9 index groups supported by ORB Evo (matches Pine Script specification).
 * Crypto, gold, forex, and commodities are strictly excluded.
 */
enum class OrbIndexSpec(
  val displayName: String,
  val shortCode: String,
  val session: OrbMarketSession,
  val baseMinAmpPct: Double,
  val baseMaxAmpPct: Double,
) {
  SP(
    displayName = "S&P 500",
    shortCode = "SP",
    session = OrbMarketSession.NEW_YORK,
    baseMinAmpPct = 0.25,
    baseMaxAmpPct = 0.90,
  ),
  NQ(
    displayName = "NASDAQ 100",
    shortCode = "NQ",
    session = OrbMarketSession.NEW_YORK,
    baseMinAmpPct = 0.35,
    baseMaxAmpPct = 1.00,
  ),
  RTY(
    displayName = "Russell 2000",
    shortCode = "RTY",
    session = OrbMarketSession.NEW_YORK,
    baseMinAmpPct = 0.40,
    baseMaxAmpPct = 1.20,
  ),
  JP225(
    displayName = "Nikkei 225",
    shortCode = "JP225",
    session = OrbMarketSession.TOKYO,
    baseMinAmpPct = 0.35,
    baseMaxAmpPct = 1.15,
  ),
  DAX(
    displayName = "DAX 40",
    shortCode = "DAX",
    session = OrbMarketSession.BERLIN,
    baseMinAmpPct = 0.30,
    baseMaxAmpPct = 1.05,
  ),
  SX5E(
    displayName = "Euro Stoxx 50",
    shortCode = "SX5E",
    session = OrbMarketSession.BERLIN,
    baseMinAmpPct = 0.30,
    baseMaxAmpPct = 1.00,
  ),
  FTSE(
    displayName = "FTSE 100",
    shortCode = "FTSE",
    session = OrbMarketSession.LONDON,
    baseMinAmpPct = 0.20,
    baseMaxAmpPct = 0.70,
  ),
  HSI(
    displayName = "Hang Seng 50",
    shortCode = "HSI",
    session = OrbMarketSession.HONG_KONG,
    baseMinAmpPct = 0.35,
    baseMaxAmpPct = 1.10,
  ),
  ASX(
    displayName = "ASX 200",
    shortCode = "ASX",
    session = OrbMarketSession.SYDNEY,
    baseMinAmpPct = 0.25,
    baseMaxAmpPct = 0.90,
  ),
}

enum class OrbPhase(val label: String) {
  FORMING("Formándose"),
  WAITING_BREAKOUT("Esperando cruce"),
  BREAKOUT_LONG("Ruptura LONG"),
  BREAKOUT_SHORT("Ruptura SHORT"),
  NO_BREAKOUT("Sin ruptura"),
}

enum class OrbAmplitudeStatus {
  LOW,
  VALID,
  HIGH,
}

data class CandleBar(
  val timeEpochSec: Long,
  val open: Double,
  val high: Double,
  val low: Double,
  val close: Double,
)

data class EmaPoint(
  val timeEpochSec: Long,
  val value: Double,
)

data class OrbWindow(
  val session: OrbMarketSession,
  val sessionDateLabel: String,
  val openMillis: Long,
  val startMillis: Long,
  val endMillis: Long,
  val isForming: Boolean,
  val exchangeTimeLabel: String,
  val localTimeLabel: String,
  val exchangeTzAbbr: String,
  val expireMillis: Long = endMillis + ORB_TIMEOUT_MILLIS,
  val expireLocalTimeLabel: String = "",
) {
  fun isActiveAt(nowMillis: Long): Boolean = nowMillis in startMillis..expireMillis

  fun isWithinBreakoutWindow(nowMillis: Long): Boolean = nowMillis in endMillis..expireMillis

  companion object {
    const val PRE_OPEN_MINUTES: Int = 60
    const val POST_OPEN_MINUTES: Int = 30
    const val ORB_TIMEOUT_MINUTES: Int = 120
    const val ORB_TIMEOUT_MILLIS: Long = ORB_TIMEOUT_MINUTES * 60_000L
  }
}

data class OrbBox(
  val symbol: String,
  val session: OrbMarketSession,
  val window: OrbWindow,
  val high: Double,
  val low: Double,
  val candleCount: Int,
  val isForming: Boolean,
)

sealed class OrbBoxState {
  data object Idle : OrbBoxState()

  data class Loading(val window: OrbWindow? = null) : OrbBoxState()

  data class Ready(val box: OrbBox) : OrbBoxState()

  data class Error(val message: String, val window: OrbWindow? = null) : OrbBoxState()
}

data class OrbBreakoutResult(
  val phase: OrbPhase,
  val direction: Int, // 1 = LONG, -1 = SHORT, 0 = none
  val breakoutEpochSec: Long?,
  val entryPrice: Double?,
  val stopLoss: Double?,
  val takeProfit1To1: Double?,
)

data class OrbChartSnapshot(
  val instrument: Instrument,
  val indexSpec: OrbIndexSpec,
  val window: OrbWindow,
  val timeframe: ChartTimeframe,
  val candles: List<CandleBar>,
  val ema200ByCandleIndex: List<Double?>,
  val latestEma200: Double?,
  val orbHigh: Double,
  val orbLow: Double,
  val boxCandleCount: Int,
  val amplitudePct: Double,
  val amplitudeStatus: OrbAmplitudeStatus,
  val breakout: OrbBreakoutResult,
  val extUp05: Double,
  val extUp10: Double,
  val extDn05: Double,
  val extDn10: Double,
  val updatedAtMillis: Long,
) {
  val orbSize: Double
    get() = (orbHigh - orbLow).coerceAtLeast(0.0)
}

sealed class OrbChartState {
  data object Hidden : OrbChartState()

  data class Loading(
    val indexSpec: OrbIndexSpec,
    val window: OrbWindow,
  ) : OrbChartState()

  data class Ready(val snapshot: OrbChartSnapshot) : OrbChartState()

  data class Error(
    val indexSpec: OrbIndexSpec,
    val window: OrbWindow,
    val message: String,
  ) : OrbChartState()
}

object OrbSessionResolver {
  const val PRE_OPEN_MINUTES = OrbWindow.PRE_OPEN_MINUTES
  const val POST_OPEN_MINUTES = OrbWindow.POST_OPEN_MINUTES
  const val ORB_TIMEOUT_MINUTES = OrbWindow.ORB_TIMEOUT_MINUTES
  const val ORB_TIMEOUT_MILLIS = OrbWindow.ORB_TIMEOUT_MILLIS
  const val EMA200_LENGTH = 200

  val COSTA_RICA_TZ: TimeZone = TimeZone.getTimeZone("America/Costa_Rica")

  private val tokyoIndexPrefixes =
    listOf("JP225", "JPN225", "NI225", "NIKKEI", "NKY", "TOPIX", "JPX")

  fun detectSession(instrument: Instrument): OrbMarketSession {
    resolveIndexSpec(instrument)?.let { return it.session }

    val upperSymbol = instrument.symbol.uppercase(Locale.US)
    val upperName = instrument.name.uppercase(Locale.US)
    val upperQuote = instrument.quoteCurrency.uppercase(Locale.US)

    val isTokyo =
      tokyoIndexPrefixes.any { upperSymbol.startsWith(it) || upperSymbol.contains(it) } ||
        upperSymbol.endsWith(".JP") ||
        upperSymbol.endsWith(".T") ||
        upperSymbol.endsWith(".TYO") ||
        upperSymbol.contains("JPY") ||
        upperQuote == "JPY" ||
        upperName.contains("NIKKEI") ||
        upperName.contains("TOKYO") ||
        upperName.contains("JAPAN") ||
        upperName.contains("TOPIX")

    return if (isTokyo) OrbMarketSession.TOKYO else OrbMarketSession.NEW_YORK
  }

  fun resolveSession(
    instrument: Instrument,
    preference: OrbSessionPreference,
  ): OrbMarketSession =
    when (preference) {
      OrbSessionPreference.AUTO -> detectSession(instrument)
      OrbSessionPreference.NEW_YORK -> OrbMarketSession.NEW_YORK
      OrbSessionPreference.TOKYO -> OrbMarketSession.TOKYO
    }

  /**
   * Resolves one of the 9 exact ORB Evo equity index specs, strictly excluding crypto, gold,
   * forex, and non-index instruments.
   */
  fun resolveIndexSpec(instrument: Instrument): OrbIndexSpec? {
    val tickerL = instrument.symbol.lowercase(Locale.US)
    val nameL = instrument.name.lowercase(Locale.US)
    val rootL = tickerL.substringBefore('.').substringBefore('-').substringBefore('_')

    val isCrypto =
      instrument.category == InstrumentCategory.CRYPTO ||
        tickerL.contains("btc") ||
        tickerL.contains("eth") ||
        tickerL.contains("sol") ||
        tickerL.contains("xrp") ||
        tickerL.contains("doge") ||
        tickerL.contains("ltc")
    val isGold =
      tickerL.contains("xau") ||
        tickerL.contains("gold") ||
        tickerL.contains("oro") ||
        nameL.contains("gold") ||
        nameL.contains("oro") ||
        rootL == "xauusd" ||
        rootL == "gold" ||
        rootL == "xau"

    if (isCrypto || isGold) return null

    // Reject forex/commodities/stocks explicitly unless symbol clearly identifies an index
    val looksLikeIndex =
      instrument.category == InstrumentCategory.INDICES ||
        instrument.category == InstrumentCategory.ALL

    if (!looksLikeIndex && instrument.category != InstrumentCategory.OTHER) {
      return null
    }

    return when {
      tickerL.contains("spx") ||
        tickerL.contains("sp500") ||
        tickerL.contains("us500") ||
        tickerL.contains("spy") ||
        rootL == "es" ||
        rootL == "gspc" ||
        nameL.contains("s&p 500") ||
        nameL.contains("s&p500") -> OrbIndexSpec.SP

      tickerL.contains("ndx") ||
        tickerL.contains("nas100") ||
        tickerL.contains("us100") ||
        tickerL.contains("ustec") ||
        tickerL.contains("qqq") ||
        rootL == "nq" ||
        nameL.contains("nasdaq 100") ||
        nameL.contains("us tech 100") -> OrbIndexSpec.NQ

      tickerL.contains("rut") ||
        tickerL.contains("us2000") ||
        tickerL.contains("iwm") ||
        rootL == "rty" ||
        nameL.contains("russell 2000") -> OrbIndexSpec.RTY

      tickerL.contains("jp225") ||
        tickerL.contains("jpn225") ||
        tickerL.contains("ni225") ||
        tickerL.contains("nkd") ||
        tickerL.contains("nikkei") ||
        rootL == "nky" ||
        nameL.contains("nikkei 225") ||
        nameL.contains("japan 225") -> OrbIndexSpec.JP225

      tickerL.contains("dax") ||
        tickerL.contains("fdax") ||
        tickerL.contains("ger30") ||
        tickerL.contains("ger40") ||
        tickerL.contains("de30") ||
        tickerL.contains("de40") ||
        nameL.contains("dax") -> OrbIndexSpec.DAX

      tickerL.contains("sx5e") ||
        tickerL.contains("stoxx50") ||
        tickerL.contains("eu50") ||
        tickerL.contains("estx50") ||
        tickerL.contains("eustx50") ||
        nameL.contains("euro stoxx 50") ||
        nameL.contains("stoxx 50") -> OrbIndexSpec.SX5E

      tickerL.contains("ftse") ||
        tickerL.contains("uk100") ||
        (rootL == "z" && instrument.category == InstrumentCategory.INDICES) ||
        nameL.contains("ftse 100") ||
        nameL.contains("uk 100") -> OrbIndexSpec.FTSE

      tickerL.contains("hsi") ||
        tickerL.contains("hangseng") ||
        tickerL.contains("hk50") ||
        nameL.contains("hang seng") -> OrbIndexSpec.HSI

      tickerL.contains("asx") ||
        tickerL.contains("aus200") ||
        (rootL == "ap" && instrument.category == InstrumentCategory.INDICES) ||
        nameL.contains("asx 200") ||
        nameL.contains("australia 200") -> OrbIndexSpec.ASX

      else -> null
    }
  }

  fun isAllowedOrbIndex(instrument: Instrument?): Boolean =
    instrument != null && resolveIndexSpec(instrument) != null

  /**
   * Computes the active ORB Evo window ([Open - 1h, Open + 30m] formation + 2h breakout window)
   * anchored in the exchange's official IANA timezone (automatic DST) and formatted in
   * Costa Rica time (America/Costa_Rica, UTC-6).
   *
   * Returns null strictly outside the 3h 30m active window.
   */
  fun computeActiveWindow(
    session: OrbMarketSession,
    nowMillis: Long = System.currentTimeMillis(),
    localTimeZone: TimeZone = COSTA_RICA_TZ,
  ): OrbWindow? {
    val exchangeTz = TimeZone.getTimeZone(session.zoneId)

    // Check yesterday, today, and tomorrow in exchange timezone to safely cross UTC/CR midnights
    for (dayOffset in listOf(-1, 0, 1)) {
      val cal =
        Calendar.getInstance(exchangeTz).apply {
          timeInMillis = nowMillis
          add(Calendar.DAY_OF_MONTH, dayOffset)
        }
      if (isWeekend(cal)) continue

      val candidate = buildWindowForDate(cal, session, nowMillis, localTimeZone)
      if (candidate.isActiveAt(nowMillis)) {
        return candidate
      }
    }
    return null
  }

  /**
   * Computes the latest ORB box window ([Open - 1h, Open + 30m]) anchored in the exchange's
   * official IANA timezone, automatically accounting for exchange DST transitions and
   * converting accurately to local/Costa Rica time.
   */
  fun computeLatestWindow(
    session: OrbMarketSession,
    nowMillis: Long = System.currentTimeMillis(),
    tradingDaysBack: Int = 0,
    localTimeZone: TimeZone = TimeZone.getDefault(),
  ): OrbWindow {
    val exchangeTz = TimeZone.getTimeZone(session.zoneId)
    val cal = Calendar.getInstance(exchangeTz).apply { timeInMillis = nowMillis }

    // Move back off weekends first
    while (isWeekend(cal)) {
      cal.add(Calendar.DAY_OF_MONTH, -1)
    }

    // Set to the session's ORB start time (Open - 60m) on this exchange date
    val todayWindowStart = windowStartMillisForDate(cal, session)
    if (nowMillis < todayWindowStart) {
      stepBackTradingDays(cal, 1)
    }

    if (tradingDaysBack > 0) {
      stepBackTradingDays(cal, tradingDaysBack)
    }

    return buildWindowForDate(cal, session, nowMillis, localTimeZone)
  }

  fun evaluateAmplitude(
    orbHigh: Double,
    orbLow: Double,
    spec: OrbIndexSpec,
  ): Pair<Double, OrbAmplitudeStatus> {
    if (orbLow <= 0.0 || orbHigh < orbLow) return 0.0 to OrbAmplitudeStatus.VALID
    val ampPct = ((orbHigh - orbLow) / orbLow) * 100.0
    val status =
      when {
        ampPct < spec.baseMinAmpPct -> OrbAmplitudeStatus.LOW
        ampPct > spec.baseMaxAmpPct -> OrbAmplitudeStatus.HIGH
        else -> OrbAmplitudeStatus.VALID
      }
    return ampPct to status
  }

  /**
   * Evaluates breakout state using confirmed (closed) canonical candles inside the 2h window.
   */
  fun detectBreakout(
    window: OrbWindow,
    orbHigh: Double,
    orbLow: Double,
    confirmedBars: List<CandleBar>,
    barPeriodSeconds: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): OrbBreakoutResult {
    if (nowMillis < window.endMillis || orbHigh <= orbLow) {
      return OrbBreakoutResult(
        phase = OrbPhase.FORMING,
        direction = 0,
        breakoutEpochSec = null,
        entryPrice = null,
        stopLoss = null,
        takeProfit1To1 = null,
      )
    }

    val boxEndSec = window.endMillis / 1000L
    val expireSec = window.expireMillis / 1000L
    val nowSec = nowMillis / 1000L
    val orbSize = orbHigh - orbLow

    val candidates =
      confirmedBars
        .asSequence()
        .filter { bar ->
          val closeTimeSec = bar.timeEpochSec + barPeriodSeconds
          bar.timeEpochSec >= boxEndSec && bar.timeEpochSec <= expireSec && closeTimeSec <= nowSec
        }
        .sortedBy { it.timeEpochSec }

    for (bar in candidates) {
      if (bar.close > orbHigh) {
        return OrbBreakoutResult(
          phase = OrbPhase.BREAKOUT_LONG,
          direction = 1,
          breakoutEpochSec = bar.timeEpochSec,
          entryPrice = orbHigh,
          stopLoss = orbLow,
          takeProfit1To1 = orbHigh + orbSize,
        )
      }
      if (bar.close < orbLow) {
        return OrbBreakoutResult(
          phase = OrbPhase.BREAKOUT_SHORT,
          direction = -1,
          breakoutEpochSec = bar.timeEpochSec,
          entryPrice = orbLow,
          stopLoss = orbHigh,
          takeProfit1To1 = orbLow - orbSize,
        )
      }
    }

    val phase =
      if (nowMillis >= window.expireMillis) OrbPhase.NO_BREAKOUT
      else OrbPhase.WAITING_BREAKOUT

    return OrbBreakoutResult(
      phase = phase,
      direction = 0,
      breakoutEpochSec = null,
      entryPrice = null,
      stopLoss = null,
      takeProfit1To1 = null,
    )
  }

  /**
   * Standard recursive EMA 200 seeded with the SMA of the first 200 closes (Pine ta.ema parity).
   */
  fun calculateEma200Series(
    bars: List<CandleBar>,
    period: Int = EMA200_LENGTH,
  ): List<EmaPoint> {
    if (bars.size < period || period <= 0) return emptyList()
    val sorted = bars.sortedBy { it.timeEpochSec }
    val alpha = 2.0 / (period + 1.0)
    var ema = sorted.take(period).sumOf { it.close } / period.toDouble()
    val result = ArrayList<EmaPoint>(sorted.size - period + 1)
    result.add(EmaPoint(timeEpochSec = sorted[period - 1].timeEpochSec, value = ema))

    for (i in period until sorted.size) {
      val close = sorted[i].close
      ema = close * alpha + ema * (1.0 - alpha)
      result.add(EmaPoint(timeEpochSec = sorted[i].timeEpochSec, value = ema))
    }
    return result
  }

  /**
   * Aligns 1H EMA 200 points onto any displayed candle timeframe without lookahead bias.
   */
  fun alignEmaToCandles(
    candles: List<CandleBar>,
    ema1hSeries: List<EmaPoint>,
  ): List<Double?> {
    if (candles.isEmpty() || ema1hSeries.isEmpty()) return List(candles.size) { null }
    val aligned = ArrayList<Double?>(candles.size)
    var emaIdx = -1
    for (candle in candles) {
      while (
        emaIdx + 1 < ema1hSeries.size &&
          ema1hSeries[emaIdx + 1].timeEpochSec <= candle.timeEpochSec
      ) {
        emaIdx++
      }
      aligned.add(if (emaIdx >= 0) ema1hSeries[emaIdx].value else null)
    }
    return aligned
  }

  fun formatCostaRicaTime(epochMillis: Long, pattern: String = "HH:mm"): String =
    SimpleDateFormat(pattern, Locale.US).apply { timeZone = COSTA_RICA_TZ }.format(Date(epochMillis))

  fun formatCountdown(remainingMillis: Long): String {
    val safeSec = (remainingMillis.coerceAtLeast(0L) / 1000L)
    val h = safeSec / 3600L
    val m = (safeSec % 3600L) / 60L
    val s = safeSec % 60L
    return if (h > 0L) {
      String.format(Locale.US, "%dh %02dm", h, m)
    } else {
      String.format(Locale.US, "%02dm %02ds", m, s)
    }
  }

  private fun buildWindowForDate(
    cal: Calendar,
    session: OrbMarketSession,
    nowMillis: Long,
    localTimeZone: TimeZone,
  ): OrbWindow {
    val exchangeTz = TimeZone.getTimeZone(session.zoneId)
    val startMillis = windowStartMillisForDate(cal, session)
    val openMillis = openMillisForDate(cal, session)
    val endMillis =
      (cal.clone() as Calendar).apply {
        timeInMillis = openMillis
        add(Calendar.MINUTE, POST_OPEN_MINUTES)
      }.timeInMillis
    val expireMillis = endMillis + ORB_TIMEOUT_MILLIS

    val isForming = nowMillis in startMillis until endMillis

    val exchangeTimeFmt =
      SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = exchangeTz }
    val localTimeFmt =
      SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = localTimeZone }
    val dateFmt =
      SimpleDateFormat("dd MMM", Locale.forLanguageTag("es-ES")).apply { timeZone = exchangeTz }

    val tzAbbr =
      exchangeTz.getDisplayName(exchangeTz.inDaylightTime(Date(openMillis)), TimeZone.SHORT, Locale.US)

    val exchangeTimeLabel =
      "${exchangeTimeFmt.format(Date(startMillis))}–${exchangeTimeFmt.format(Date(endMillis))} $tzAbbr"
    val localTimeLabel =
      "${localTimeFmt.format(Date(startMillis))}–${localTimeFmt.format(Date(endMillis))}"
    val expireLocalTimeLabel = localTimeFmt.format(Date(expireMillis))
    val sessionDateLabel = dateFmt.format(Date(openMillis))

    return OrbWindow(
      session = session,
      sessionDateLabel = sessionDateLabel,
      openMillis = openMillis,
      startMillis = startMillis,
      endMillis = endMillis,
      isForming = isForming,
      exchangeTimeLabel = exchangeTimeLabel,
      localTimeLabel = localTimeLabel,
      exchangeTzAbbr = tzAbbr,
      expireMillis = expireMillis,
      expireLocalTimeLabel = expireLocalTimeLabel,
    )
  }

  private fun openMillisForDate(baseCal: Calendar, session: OrbMarketSession): Long {
    val c =
      (baseCal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, session.openHour)
        set(Calendar.MINUTE, session.openMinute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    return c.timeInMillis
  }

  private fun windowStartMillisForDate(baseCal: Calendar, session: OrbMarketSession): Long {
    val c =
      (baseCal.clone() as Calendar).apply {
        timeInMillis = openMillisForDate(baseCal, session)
        add(Calendar.MINUTE, -PRE_OPEN_MINUTES)
      }
    return c.timeInMillis
  }

  private fun stepBackTradingDays(cal: Calendar, steps: Int) {
    repeat(steps) {
      do {
        cal.add(Calendar.DAY_OF_MONTH, -1)
      } while (isWeekend(cal))
    }
  }

  private fun isWeekend(cal: Calendar): Boolean {
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
  }
}
