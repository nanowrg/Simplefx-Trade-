package com.example

import com.example.domain.model.Instrument
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.OrbBox
import com.example.domain.model.OrbMarketSession
import com.example.domain.model.OrbSessionResolver
import com.example.domain.model.OrderSide
import com.example.domain.model.TradeCalculator
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbStrategyTest {

  @Test
  fun sessionClassifier_distinguishesNewYorkAndTokyoAssets() {
    val nas100 = Instrument("NAS100", "US Tech 100", InstrumentCategory.INDICES)
    val xauusd = Instrument("XAUUSD", "Gold", InstrumentCategory.COMMODITIES)
    val jp225 = Instrument("JP225", "Japan 225", InstrumentCategory.INDICES)
    val usdjpy = Instrument("USDJPY", "US Dollar vs Japanese Yen", InstrumentCategory.FOREX, quoteCurrency = "JPY")

    assertEquals(OrbMarketSession.NEW_YORK, OrbSessionResolver.detectSession(nas100))
    assertEquals(OrbMarketSession.NEW_YORK, OrbSessionResolver.detectSession(xauusd))
    assertEquals(OrbMarketSession.TOKYO, OrbSessionResolver.detectSession(jp225))
    assertEquals(OrbMarketSession.TOKYO, OrbSessionResolver.detectSession(usdjpy))
  }

  @Test
  fun orbWindow_handlesNewYorkDstTransitionsAutomatically() {
    val utc = TimeZone.getTimeZone("UTC")

    // Summer EDT (UTC-4): July 15, 2026 at 16:00 UTC (after 10:00 EDT box close)
    val summerNow =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.JULY, 15, 16, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val summerWindow =
      OrbSessionResolver.computeLatestWindow(
        session = OrbMarketSession.NEW_YORK,
        nowMillis = summerNow.timeInMillis,
        localTimeZone = utc,
      )
    assertEquals("12:30–14:00", summerWindow.localTimeLabel)
    assertFalse(summerWindow.isForming)

    // Winter EST (UTC-5): November 18, 2026 at 16:00 UTC (after 10:00 EST box close)
    val winterNow =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.NOVEMBER, 18, 16, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val winterWindow =
      OrbSessionResolver.computeLatestWindow(
        session = OrbMarketSession.NEW_YORK,
        nowMillis = winterNow.timeInMillis,
        localTimeZone = utc,
      )
    assertEquals("13:30–15:00", winterWindow.localTimeLabel)
    assertFalse(winterWindow.isForming)
  }

  @Test
  fun orbWindow_handlesTokyoSessionAndWeekendRollover() {
    val utc = TimeZone.getTimeZone("UTC")
    // Saturday Nov 21, 2026 at 12:00 UTC -> rolls back to Friday Nov 20 JST window (23:00 Nov 19 - 00:30 Nov 20 UTC)
    val saturday =
      Calendar.getInstance(utc).apply {
        set(2026, Calendar.NOVEMBER, 21, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val tokyoWindow =
      OrbSessionResolver.computeLatestWindow(
        session = OrbMarketSession.TOKYO,
        nowMillis = saturday.timeInMillis,
        localTimeZone = utc,
      )
    assertEquals("23:00–00:30", tokyoWindow.localTimeLabel)
    assertFalse(tokyoWindow.isForming)
  }

  @Test
  fun calculateOrb_longUsesOrbLowAsSlAndTracesExact1To1Tp() {
    val dummyWindow = OrbSessionResolver.computeLatestWindow(OrbMarketSession.NEW_YORK)
    val box =
      OrbBox(
        symbol = "ETHUSD",
        session = OrbMarketSession.NEW_YORK,
        window = dummyWindow,
        high = 2745.0,
        low = 2710.0,
        candleCount = 90,
        isForming = false,
      )

    val calc =
      TradeCalculator.calculateOrb(
        entryPrice = 2729.8,
        side = OrderSide.BUY,
        orbBox = box,
        rewardRatio = 1.0,
        lotSize = 0.01,
        pointValue = 1.0,
      )

    assertTrue(calc.isValid)
    assertEquals(2710.0, calc.stopLoss, 1e-6)
    // Risk = 2729.8 - 2710.0 = 19.8 -> 1:1 TP = 2729.8 + 19.8 = 2749.6
    assertEquals(2749.6, calc.takeProfit, 1e-6)
    assertEquals(calc.lossAtSl, calc.profitAtTp, 1e-6)
  }

  @Test
  fun calculateOrb_shortUsesOrbHighAsSlAndRejectsEntryAboveHigh() {
    val dummyWindow = OrbSessionResolver.computeLatestWindow(OrbMarketSession.TOKYO)
    val box =
      OrbBox(
        symbol = "USDJPY",
        session = OrbMarketSession.TOKYO,
        window = dummyWindow,
        high = 155.500,
        low = 154.800,
        candleCount = 90,
        isForming = false,
      )

    val validShort =
      TradeCalculator.calculateOrb(
        entryPrice = 155.100,
        side = OrderSide.SELL,
        orbBox = box,
        rewardRatio = 1.0,
        lotSize = 0.01,
        pointValue = 1000.0,
      )
    assertTrue(validShort.isValid)
    assertEquals(155.500, validShort.stopLoss, 1e-6)
    // Risk = 155.500 - 155.100 = 0.400 -> 1:1 TP = 155.100 - 0.400 = 154.700
    assertEquals(154.700, validShort.takeProfit, 1e-6)
    assertEquals(validShort.lossAtSl, validShort.profitAtTp, 1e-6)

    val invalidShort =
      TradeCalculator.calculateOrb(
        entryPrice = 155.600,
        side = OrderSide.SELL,
        orbBox = box,
        rewardRatio = 1.0,
        lotSize = 0.01,
        pointValue = 1000.0,
      )
    assertFalse(invalidShort.isValid)
  }
}
