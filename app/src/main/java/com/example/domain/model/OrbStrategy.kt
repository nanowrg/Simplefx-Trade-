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

data class CandleBar(
  val timeEpochSec: Long,
  val open: Double,
  val high: Double,
  val low: Double,
  val close: Double,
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
)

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

object OrbSessionResolver {
  private const val PRE_OPEN_MINUTES = 60
  private const val POST_OPEN_MINUTES = 30

  private val tokyoIndexPrefixes =
    listOf("JP225", "JPN225", "NI225", "NIKKEI", "NKY", "TOPIX", "JPX")

  fun detectSession(instrument: Instrument): OrbMarketSession {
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
   * Computes the latest ORB box window ([Open - 1h, Open + 30m]) anchored in the exchange's
   * official IANA timezone (America/New_York or Asia/Tokyo), automatically accounting for
   * exchange DST transitions and converting accurately to local device time.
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
      // Today's ORB window has not opened yet -> step back to previous trading weekday
      stepBackTradingDays(cal, 1)
    }

    if (tradingDaysBack > 0) {
      stepBackTradingDays(cal, tradingDaysBack)
    }

    val startMillis = windowStartMillisForDate(cal, session)
    val openMillis = openMillisForDate(cal, session)
    val endMillis =
      (cal.clone() as Calendar).apply {
        timeInMillis = openMillis
        add(Calendar.MINUTE, POST_OPEN_MINUTES)
      }.timeInMillis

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
