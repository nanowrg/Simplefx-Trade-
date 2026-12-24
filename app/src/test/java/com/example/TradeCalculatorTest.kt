package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.domain.model.AccountInfo
import com.example.domain.model.AppThemeId
import com.example.domain.model.EquityEventType
import com.example.domain.model.Instrument
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.OpenPosition
import com.example.domain.model.OrderSide
import com.example.domain.model.QuoteTick
import com.example.domain.model.StopProtectionStatus
import com.example.domain.model.TradeAlertEvaluator
import com.example.domain.model.TradeAlertEvent
import com.example.domain.model.TradeCalculator
import com.example.domain.model.WatchedTpTarget
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TradeCalculatorTest {

  private fun contrastRatio(c1: Color, c2: Color): Double {
    val l1 = c1.luminance().toDouble()
    val l2 = c2.luminance().toDouble()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
  }

  @Test
  fun longOrderWithDefaultRatio_calculatesExactSlTpAndPnl() {
    val result =
      TradeCalculator.calculate(
        entryPrice = 100.0,
        side = OrderSide.BUY,
        ratioPercent = 1.0,
        lotSize = 0.01,
        pointValue = 100.0,
      )

    assertTrue(result.isValid)
    assertEquals(99.0, result.stopLoss, 1e-6)
    assertEquals(101.0, result.takeProfit, 1e-6)
    assertEquals(1.0, result.lossAtSl, 1e-6)
    assertEquals(1.0, result.profitAtTp, 1e-6)
  }

  @Test
  fun shortOrderWithCustomRatio_calculatesExactSlTpAndPnl() {
    val result =
      TradeCalculator.calculate(
        entryPrice = 2000.0,
        side = OrderSide.SELL,
        ratioPercent = 2.5,
        lotSize = 0.05,
        pointValue = 1.0,
      )

    assertTrue(result.isValid)
    assertEquals(2050.0, result.stopLoss, 1e-6)
    assertEquals(1950.0, result.takeProfit, 1e-6)
    assertEquals(2.5, result.lossAtSl, 1e-6)
    assertEquals(2.5, result.profitAtTp, 1e-6)
  }

  @Test
  fun invalidOrEmptyEntry_returnsInvalidCalculation() {
    val result =
      TradeCalculator.calculate(
        entryPrice = null,
        side = OrderSide.BUY,
        ratioPercent = 1.0,
        lotSize = 0.01,
        pointValue = 1.0,
      )

    assertFalse(result.isValid)
  }

  @Test
  fun longOrderAt2729_8_roundsPricesCleanlyToInstrumentDigits() {
    val instrument =
      Instrument(
        symbol = "ETHUSD",
        name = "Ethereum",
        category = InstrumentCategory.CRYPTO,
        digits = 2,
        priceStep = 0.01,
        step = 0.01,
      )
    val result =
      TradeCalculator.calculate(
        entryPrice = 2729.8,
        side = OrderSide.BUY,
        ratioPercent = 1.0,
        lotSize = 0.01,
        pointValue = 1.0,
      )

    assertTrue(result.isValid)
    assertEquals("2729.8", instrument.roundPrice(result.entryPrice).toString())
    assertEquals("2702.5", instrument.roundPrice(result.stopLoss).toString())
    assertEquals("2757.1", instrument.roundPrice(result.takeProfit).toString())
    assertEquals("2702.50", instrument.formatPrice(result.stopLoss))
    assertEquals("2757.10", instrument.formatPrice(result.takeProfit))
    assertEquals("0.01", instrument.roundVolume(result.lotSize).toString())
  }

  @Test
  fun partialClose_isEnabledOnlyAbove0_02Lots() {
    val smallPos = OpenPosition("1", "BTCUSD", OrderSide.BUY, 0.02, 90000.0, 90100.0)
    val largerPos = OpenPosition("2", "BTCUSD", OrderSide.BUY, 0.03, 90000.0, 90100.0)

    assertFalse(smallPos.supportsPartialClose)
    assertTrue(largerPos.supportsPartialClose)
  }

  @Test
  fun liveCapitalSummary_sumsBalanceFloatingProfitAndSwapInRealTime() {
    val account =
      AccountInfo(
        login = "123",
        reality = "LIVE",
        currency = "USD",
        balance = 1000.0,
        equity = 1000.0,
      )
    val xau =
      Instrument("XAUUSD", "Gold", InstrumentCategory.COMMODITIES, digits = 2, contractSize = 100.0)
    val pos =
      OpenPosition(
        id = "101",
        symbol = "XAUUSD",
        side = OrderSide.BUY,
        volume = 0.05,
        openPrice = 2700.0,
        currentPrice = 2710.0,
        profit = 50.0,
        swap = -1.25,
        commission = 0.0,
      )
    val liveTick = QuoteTick(symbol = "XAUUSD", bid = 2720.0, ask = 2720.4)

    val metrics = TradeCalculator.estimateLivePositionMetrics(pos, liveTick, xau)
    assertEquals(2720.0, metrics.livePrice, 1e-6)
    assertEquals(100.0, metrics.liveProfit, 1e-6)
    assertEquals(98.75, metrics.netPnl, 1e-6)

    val capital = TradeCalculator.computeLiveCapital(account, listOf(metrics))
    assertEquals(1000.0, capital.balance, 1e-6)
    assertEquals(100.0, capital.totalFloatingProfit, 1e-6)
    assertEquals(-1.25, capital.totalSwap, 1e-6)
    assertEquals(1098.75, capital.totalCapital, 1e-6)
  }

  @Test
  fun lightAndDarkThemes_maintainReadableContrastRatios() {
    assertEquals(2, AppThemeId.entries.size)
    AppThemeId.entries.forEach { theme ->
      val p = theme.palette
      assertTrue("${theme.displayName} onSurface", contrastRatio(p.onSurface, p.surface) >= 6.0)
      assertTrue(
        "${theme.displayName} onSurfaceVariant",
        contrastRatio(p.onSurfaceVariant, p.surface) >= 4.2,
      )
      assertTrue("${theme.displayName} onPrimary", contrastRatio(p.onPrimary, p.primary) >= 4.3)
      assertTrue(
        "${theme.displayName} profit on surface",
        contrastRatio(p.profit, p.surface) >= 3.3,
      )
      assertTrue("${theme.displayName} loss on surface", contrastRatio(p.loss, p.surface) >= 3.3)
      assertTrue(
        "${theme.displayName} onProfitContainer",
        contrastRatio(p.onProfitContainer, p.profitContainer) >= 6.0,
      )
      assertTrue(
        "${theme.displayName} onLossContainer",
        contrastRatio(p.onLossContainer, p.lossContainer) >= 6.0,
      )
    }
  }

  @Test
  fun alertEvaluator_triggersAutoSlAndTpFor0_01Lots() {
    val posSl =
      OpenPosition(
        id = "pos-sl",
        symbol = "US100",
        side = OrderSide.BUY,
        volume = 0.01,
        openPrice = 20000.0,
        currentPrice = 19950.0,
        stopLoss = 19960.0,
        takeProfit = 20040.0,
        profit = -5.0,
      )
    val posTp =
      OpenPosition(
        id = "pos-tp",
        symbol = "BTCUSD",
        side = OrderSide.SELL,
        volume = 0.01,
        openPrice = 90000.0,
        currentPrice = 89500.0,
        stopLoss = 90500.0,
        takeProfit = 89500.0,
        profit = 5.0,
      )

    val events =
      TradeAlertEvaluator.evaluateOpenPositions(
        previousPositions = emptyMap(),
        currentPositions = listOf(posSl, posTp),
        liveQuotes =
          mapOf(
            "US100" to QuoteTick("US100", bid = 19958.0, ask = 19960.0),
            "BTCUSD" to QuoteTick("BTCUSD", bid = 89490.0, ask = 89498.0),
          ),
        watchedTargets = emptyList(),
        manuallyClosedIds = emptySet(),
      )

    assertEquals(2, events.size)
    assertTrue(events[0] is TradeAlertEvent.StopLossHit)
    val tpEvent = events[1] as TradeAlertEvent.TakeProfitHit
    assertFalse(tpEvent.isAlertOnlyManagePrompt)
  }

  @Test
  fun alertEvaluator_firesManagePromptOnlyOnceOrderIsOpenAndHitsTarget() {
    val watched =
      WatchedTpTarget(
        id = "wt-1",
        orderId = "ord-1",
        symbol = "XAUUSD",
        side = OrderSide.BUY,
        entryPrice = 2700.0,
        stopLoss = 2690.0,
        targetTpPrice = 2710.0,
        volume = 0.05,
        alertOnly = true,
      )

    // Pending limit NOT yet open -> price moving past TP must NOT trigger false alert
    val pendingEvents =
      TradeAlertEvaluator.evaluateOpenPositions(
        previousPositions = emptyMap(),
        currentPositions = emptyList(),
        liveQuotes = mapOf("XAUUSD" to QuoteTick("XAUUSD", bid = 2712.0, ask = 2712.3)),
        watchedTargets = listOf(watched),
        manuallyClosedIds = emptySet(),
      )
    assertTrue(pendingEvents.isEmpty())

    // Now position filled and hits 2710.0 -> must fire manage prompt alert
    val openPos =
      OpenPosition(
        id = "pos-55",
        symbol = "XAUUSD",
        side = OrderSide.BUY,
        volume = 0.05,
        openPrice = 2700.0,
        currentPrice = 2710.5,
        stopLoss = 2690.0,
        takeProfit = 0.0,
        profit = 52.5,
      )
    val filledEvents =
      TradeAlertEvaluator.evaluateOpenPositions(
        previousPositions = emptyMap(),
        currentPositions = listOf(openPos),
        liveQuotes = mapOf("XAUUSD" to QuoteTick("XAUUSD", bid = 2710.5, ask = 2710.8)),
        watchedTargets = listOf(watched),
        manuallyClosedIds = emptySet(),
      )
    assertEquals(1, filledEvents.size)
    val alert = filledEvents.first() as TradeAlertEvent.TakeProfitHit
    assertTrue(alert.isAlertOnlyManagePrompt)
    assertEquals("wt-1", alert.consumedTargetId)
  }

  @Test
  fun alertEvaluator_distinguishesDepositAndWithdrawalFromTradeClose() {
    // Deposit +$250: both balance and total capital rise by ~$250
    assertEquals(
      EquityEventType.DEPOSIT,
      TradeAlertEvaluator.classifyEquityEvent(
        prevBalance = 1000.0,
        prevCapital = 1020.0,
        newBalance = 1250.0,
        newCapital = 1270.0,
      ),
    )

    // Withdrawal -$100: both balance and total capital drop by ~$100
    assertEquals(
      EquityEventType.WITHDRAWAL,
      TradeAlertEvaluator.classifyEquityEvent(
        prevBalance = 1000.0,
        prevCapital = 995.0,
        newBalance = 900.0,
        newCapital = 895.0,
      ),
    )

    // Closing winning trade +$50: balance goes up +$50, total capital stays ~$1050
    assertEquals(
      EquityEventType.TRADE_CLOSE,
      TradeAlertEvaluator.classifyEquityEvent(
        prevBalance = 1000.0,
        prevCapital = 1050.0,
        newBalance = 1050.0,
        newCapital = 1050.0,
      ),
    )
  }

  @Test
  fun calculateFromLevels_computes1To1FromCustomEntryAndStopLoss() {
    val longCalc =
      TradeCalculator.calculateFromLevels(
        entryPrice = 2730.0,
        stopLoss = 2715.0,
        side = OrderSide.BUY,
        rewardRatio = 1.0,
        lotSize = 0.05,
        pointValue = 100.0,
      )
    assertTrue(longCalc.isValid)
    assertEquals(2715.0, longCalc.stopLoss, 1e-6)
    assertEquals(2745.0, longCalc.takeProfit, 1e-6)
    assertEquals(75.0, longCalc.lossAtSl, 1e-6)
    assertEquals(75.0, longCalc.profitAtTp, 1e-6)

    val shortCalc =
      TradeCalculator.calculateFromLevels(
        entryPrice = 90000.0,
        stopLoss = 90500.0,
        side = OrderSide.SELL,
        rewardRatio = 1.0,
        lotSize = 0.01,
        pointValue = 1.0,
      )
    assertTrue(shortCalc.isValid)
    assertEquals(90500.0, shortCalc.stopLoss, 1e-6)
    assertEquals(89500.0, shortCalc.takeProfit, 1e-6)
    assertEquals(5.0, shortCalc.lossAtSl, 1e-6)
    assertEquals(5.0, shortCalc.profitAtTp, 1e-6)

    val invalidLongSlAboveEntry =
      TradeCalculator.calculateFromLevels(
        entryPrice = 2730.0,
        stopLoss = 2740.0,
        side = OrderSide.BUY,
        rewardRatio = 1.0,
        lotSize = 0.01,
        pointValue = 100.0,
      )
    assertFalse(invalidLongSlAboveEntry.isValid)
  }

  @Test
  fun evaluateStopProtection_detectsStopProfitBreakEvenAndRisk() {
    val xau =
      Instrument("XAUUSD", "Gold", InstrumentCategory.COMMODITIES, digits = 2, contractSize = 100.0)

    val longStopProfit =
      OpenPosition(
        id = "sp-buy",
        symbol = "XAUUSD",
        side = OrderSide.BUY,
        volume = 0.05,
        openPrice = 2700.0,
        currentPrice = 2715.0,
        stopLoss = 2706.0,
        profit = 75.0,
      )
    val shortStopProfit =
      OpenPosition(
        id = "sp-sell",
        symbol = "XAUUSD",
        side = OrderSide.SELL,
        volume = 0.05,
        openPrice = 2700.0,
        currentPrice = 2685.0,
        stopLoss = 2696.0,
        profit = 75.0,
      )
    val breakEvenBuy =
      OpenPosition(
        id = "be-buy",
        symbol = "XAUUSD",
        side = OrderSide.BUY,
        volume = 0.01,
        openPrice = 2700.0,
        currentPrice = 2705.0,
        stopLoss = 2700.01,
        profit = 5.0,
      )
    val atRiskBuy =
      OpenPosition(
        id = "risk-buy",
        symbol = "XAUUSD",
        side = OrderSide.BUY,
        volume = 0.01,
        openPrice = 2700.0,
        currentPrice = 2698.0,
        stopLoss = 2690.0,
        profit = -2.0,
      )

    val spBuyMetrics = TradeCalculator.estimateLivePositionMetrics(longStopProfit, null, xau)
    assertEquals(StopProtectionStatus.STOP_PROFIT, spBuyMetrics.stopProtection.status)
    assertEquals(30.0, spBuyMetrics.stopProtection.lockedPnl, 1e-4)

    val spSellMetrics = TradeCalculator.estimateLivePositionMetrics(shortStopProfit, null, xau)
    assertEquals(StopProtectionStatus.STOP_PROFIT, spSellMetrics.stopProtection.status)
    assertEquals(20.0, spSellMetrics.stopProtection.lockedPnl, 1e-4)

    val beMetrics = TradeCalculator.estimateLivePositionMetrics(breakEvenBuy, null, xau)
    assertEquals(StopProtectionStatus.BREAK_EVEN, beMetrics.stopProtection.status)
    assertEquals(0.0, beMetrics.stopProtection.lockedPnl, 1e-4)

    val riskMetrics = TradeCalculator.estimateLivePositionMetrics(atRiskBuy, null, xau)
    assertEquals(StopProtectionStatus.NONE, riskMetrics.stopProtection.status)
    assertFalse(riskMetrics.stopProtection.isProtected)

    val summary =
      TradeCalculator.computeLiveCapital(
        account = AccountInfo("1", "LIVE", "USD", 1000.0, 1000.0),
        positionMetrics = listOf(spBuyMetrics, spSellMetrics, beMetrics, riskMetrics),
      )
    assertEquals(3, summary.protectedPositionsCount)
    assertEquals(50.0, summary.totalLockedProfit, 1e-4)
  }
}
