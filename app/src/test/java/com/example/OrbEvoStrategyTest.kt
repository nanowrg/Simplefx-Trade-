package com.example

import com.example.domain.model.CandleBar
import com.example.domain.model.Instrument
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.OrbAmplitudeStatus
import com.example.domain.model.OrbIndexSpec
import com.example.domain.model.OrbMarketSession
import com.example.domain.model.OrbPhase
import com.example.domain.model.OrbSessionResolver
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbEvoStrategyTest {

  @Test
  fun resolveIndexSpec_acceptsOnlyNineIndicesAndRejectsCryptoGoldForex() {
    val allowedSamples =
      listOf(
        Instrument("US500", "S&P 500", InstrumentCategory.INDICES) to OrbIndexSpec.SP,
        Instrument("SPX500", "US 500", InstrumentCategory.INDICES) to OrbIndexSpec.SP,
        Instrument("NDX100", "US Tech 100", InstrumentCategory.INDICES) to OrbIndexSpec.NQ,
        Instrument("NAS100", "NASDAQ 100", InstrumentCategory.INDICES) to OrbIndexSpec.NQ,
        Instrument("US2000", "Russell 2000", InstrumentCategory.INDICES) to OrbIndexSpec.RTY,
        Instrument("JP225", "Nikkei 225", InstrumentCategory.INDICES) to OrbIndexSpec.JP225,
        Instrument("GER40", "DAX 40", InstrumentCategory.INDICES) to OrbIndexSpec.DAX,
        Instrument("SX5E", "Euro Stoxx 50", InstrumentCategory.INDICES) to OrbIndexSpec.SX5E,
        Instrument("UK100", "FTSE 100", InstrumentCategory.INDICES) to OrbIndexSpec.FTSE,
        Instrument("HK50", "Hang Seng 50", InstrumentCategory.INDICES) to OrbIndexSpec.HSI,
        Instrument("AUS200", "ASX 200", InstrumentCategory.INDICES) to OrbIndexSpec.ASX,
      )
    allowedSamples.forEach { (inst, expected) ->
      assertEquals("Failed for ${inst.symbol}", expected, OrbSessionResolver.resolveIndexSpec(inst))
      assertTrue(OrbSessionResolver.isAllowedOrbIndex(inst))
    }

    val rejectedSamples =
      listOf(
        Instrument("BTCUSD", "Bitcoin", InstrumentCategory.CRYPTO),
        Instrument("ETHUSD", "Ethereum", InstrumentCategory.CRYPTO),
        Instrument("XAUUSD", "Gold", InstrumentCategory.COMMODITIES),
        Instrument("GOLD", "Gold Spot", InstrumentCategory.INDICES),
        Instrument("EURUSD", "Euro vs US Dollar", InstrumentCategory.FOREX),
        Instrument("USDJPY", "US Dollar vs Yen", InstrumentCategory.FOREX, quoteCurrency = "JPY"),
        Instrument("AAPL.US", "Apple Inc", InstrumentCategory.EQUITIES),
      )
    rejectedSamples.forEach { inst ->
      assertNull("Should reject ${inst.symbol}", OrbSessionResolver.resolveIndexSpec(inst))
      assertFalse(OrbSessionResolver.isAllowedOrbIndex(inst))
    }
  }

  @Test
  fun computeActiveWindow_strictlyEnforces3h30mAndConvertsToCostaRicaTime() {
    val cr = TimeZone.getTimeZone("America/Costa_Rica")

    // Summer EDT (UTC-4): July 15, 2026 -> NY 08:30-10:00 EDT == CR 06:30-08:00, expires 10:00 CR
    fun crMillis(year: Int, month: Int, day: Int, hour: Int, min: Int): Long =
      Calendar.getInstance(cr).apply {
        set(year, month, day, hour, min, 0)
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis

    assertNull(OrbSessionResolver.computeActiveWindow(OrbMarketSession.NEW_YORK, crMillis(2026, Calendar.JULY, 15, 6, 29)))

    val formingSummer = OrbSessionResolver.computeActiveWindow(OrbMarketSession.NEW_YORK, crMillis(2026, Calendar.JULY, 15, 7, 0))
    assertNotNull(formingSummer)
    assertTrue(formingSummer!!.isForming)
    assertEquals("06:30–08:00", formingSummer.localTimeLabel)
    assertEquals("10:00", formingSummer.expireLocalTimeLabel)

    val postBoxSummer = OrbSessionResolver.computeActiveWindow(OrbMarketSession.NEW_YORK, crMillis(2026, Calendar.JULY, 15, 9, 30))
    assertNotNull(postBoxSummer)
    assertFalse(postBoxSummer!!.isForming)

    assertNull(OrbSessionResolver.computeActiveWindow(OrbMarketSession.NEW_YORK, crMillis(2026, Calendar.JULY, 15, 10, 1)))

    // Winter EST (UTC-5): Nov 18, 2026 -> NY 08:30-10:00 EST == CR 07:30-09:00, expires 11:00 CR
    val formingWinter = OrbSessionResolver.computeActiveWindow(OrbMarketSession.NEW_YORK, crMillis(2026, Calendar.NOVEMBER, 18, 8, 15))
    assertNotNull(formingWinter)
    assertEquals("07:30–09:00", formingWinter!!.localTimeLabel)
    assertEquals("11:00", formingWinter.expireLocalTimeLabel)

    // Weekend must always return null
    assertNull(OrbSessionResolver.computeActiveWindow(OrbMarketSession.NEW_YORK, crMillis(2026, Calendar.JULY, 18, 7, 0)))
  }

  @Test
  fun detectBreakout_requiresConfirmedCloseAndComputesExact1To1Levels() {
    val utc = TimeZone.getTimeZone("UTC")
    val insideBoxEnd =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.JULY, 15, 14, 20, 0) // 10:20 EDT
        set(Calendar.MILLISECOND, 0)
      }.timeInMillis
    val window = OrbSessionResolver.computeActiveWindow(OrbMarketSession.NEW_YORK, insideBoxEnd, utc)!!
    val endSec = window.endMillis / 1000L

    // Wick breaks above, close stays inside -> NO breakout yet
    val wickOnlyBar = CandleBar(endSec, 20050.0, 20120.0, 20040.0, 20090.0)
    // Confirmed close strictly above orbHigh (20100.0)
    val confirmedLongBar = CandleBar(endSec + 300L, 20090.0, 20130.0, 20085.0, 20115.0)

    val result =
      OrbSessionResolver.detectBreakout(
        window = window,
        orbHigh = 20100.0,
        orbLow = 20000.0,
        confirmedBars = listOf(wickOnlyBar, confirmedLongBar),
        barPeriodSeconds = 300L,
        nowMillis = (endSec + 650L) * 1000L,
      )

    assertEquals(OrbPhase.BREAKOUT_LONG, result.phase)
    assertEquals(1, result.direction)
    assertEquals(20100.0, result.entryPrice!!, 1e-6)
    assertEquals(20000.0, result.stopLoss!!, 1e-6)
    assertEquals(20200.0, result.takeProfit1To1!!, 1e-6)

    // Still-open candle beyond orbHigh must NOT confirm a breakout prematurely
    val pendingResult =
      OrbSessionResolver.detectBreakout(
        window = window,
        orbHigh = 20100.0,
        orbLow = 20000.0,
        confirmedBars = listOf(confirmedLongBar),
        barPeriodSeconds = 300L,
        nowMillis = (endSec + 450L) * 1000L, // before closeTime (endSec + 600)
      )
    assertEquals(OrbPhase.WAITING_BREAKOUT, pendingResult.phase)
  }

  @Test
  fun evaluateAmplitude_and_ema200Calculation_behaveAccurately() {
    val (lowAmp, lowStatus) = OrbSessionResolver.evaluateAmplitude(20020.0, 20000.0, OrbIndexSpec.NQ)
    assertEquals(0.10, lowAmp, 1e-6)
    assertEquals(OrbAmplitudeStatus.LOW, lowStatus)

    val (okAmp, okStatus) = OrbSessionResolver.evaluateAmplitude(20100.0, 20000.0, OrbIndexSpec.NQ)
    assertEquals(0.50, okAmp, 1e-6)
    assertEquals(OrbAmplitudeStatus.VALID, okStatus)

    val (highAmp, highStatus) = OrbSessionResolver.evaluateAmplitude(20300.0, 20000.0, OrbIndexSpec.NQ)
    assertEquals(1.50, highAmp, 1e-6)
    assertEquals(OrbAmplitudeStatus.HIGH, highStatus)

    // Fewer than 200 bars returns empty EMA series cleanly
    val shortBars = (0 until 150).map { CandleBar(it * 3600L, 100.0, 101.0, 99.0, 100.0) }
    assertTrue(OrbSessionResolver.calculateEma200Series(shortBars).isEmpty())

    // Flat series at 5000.0 yields exact EMA 200 = 5000.0
    val flatBars = (0 until 240).map { CandleBar(it * 3600L, 5000.0, 5010.0, 4990.0, 5000.0) }
    val emaSeries = OrbSessionResolver.calculateEma200Series(flatBars)
    assertEquals(41, emaSeries.size)
    assertEquals(5000.0, emaSeries.last().value, 1e-6)

    // Alignment attaches value without lookahead
    val displayCandles = listOf(CandleBar(100L * 3600L, 5000.0, 5000.0, 5000.0, 5000.0), CandleBar(210L * 3600L, 5000.0, 5000.0, 5000.0, 5000.0))
    val aligned = OrbSessionResolver.alignEmaToCandles(displayCandles, emaSeries)
    assertNull(aligned[0])
    assertEquals(5000.0, aligned[1]!!, 1e-6)
  }
}
