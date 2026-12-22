package com.example.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

enum class OrderSide(val apiValue: String, val label: String) {
  BUY("BUY", "BUY LIMIT"),
  SELL("SELL", "SELL LIMIT"),
}

enum class InstrumentCategory(val label: String) {
  ALL("Todos"),
  FAVORITES("Favoritos"),
  FOREX("Forex"),
  CRYPTO("Cripto"),
  INDICES("Índices"),
  COMMODITIES("Materias"),
  EQUITIES("Acciones"),
  OTHER("Otros"),
}

data class Instrument(
  val symbol: String,
  val name: String,
  val category: InstrumentCategory,
  val digits: Int = 2,
  val pointValue: Double = 1.0,
  val contractSize: Double = 1.0,
  val step: Double = 0.01,
  val quoteCurrency: String = "USD",
  val priceStep: Double = 0.0,
  val stopsLevel: Int = 0,
) {
  fun effectivePointValue(): Double =
    when {
      pointValue > 0.0 -> pointValue
      contractSize > 0.0 -> contractSize
      else -> 1.0
    }

  fun roundPrice(value: Double): Double {
    if (!value.isFinite()) return value
    val safeDigits = digits.coerceIn(0, 8)
    val snapped =
      if (priceStep > 0.0 && priceStep.isFinite()) {
        val bdValue = BigDecimal.valueOf(value)
        val bdStep = BigDecimal.valueOf(priceStep)
        val steps = bdValue.divide(bdStep, 0, RoundingMode.HALF_UP)
        steps.multiply(bdStep)
      } else {
        BigDecimal.valueOf(value)
      }
    return snapped.setScale(safeDigits, RoundingMode.HALF_UP).toDouble()
  }

  fun roundVolume(volume: Double): Double {
    if (!volume.isFinite()) return volume
    val snapped =
      if (step > 0.0 && step.isFinite()) {
        val bdVol = BigDecimal.valueOf(volume)
        val bdStep = BigDecimal.valueOf(step)
        val steps = bdVol.divide(bdStep, 0, RoundingMode.HALF_UP).coerceAtLeast(BigDecimal.ONE)
        steps.multiply(bdStep)
      } else {
        BigDecimal.valueOf(volume)
      }
    return snapped.setScale(8, RoundingMode.HALF_UP).stripTrailingZeros().toDouble()
  }

  fun minStopDistance(): Double {
    val tick =
      if (priceStep > 0.0 && priceStep.isFinite()) priceStep
      else 10.0.pow(-digits.coerceIn(0, 8))
    return if (stopsLevel > 0) stopsLevel * tick else tick
  }

  fun formatPrice(value: Double): String {
    val safeDigits = digits.coerceIn(0, 8)
    return String.format(Locale.US, "%.${safeDigits}f", roundPrice(value))
  }
}

enum class TickDirection {
  UP,
  DOWN,
  NEUTRAL,
}

data class QuoteTick(
  val symbol: String,
  val bid: Double,
  val ask: Double,
  val timestampMillis: Long = System.currentTimeMillis(),
  val bidDirection: TickDirection = TickDirection.NEUTRAL,
  val askDirection: TickDirection = TickDirection.NEUTRAL,
) {
  val spread: Double
    get() = (ask - bid).coerceAtLeast(0.0)
}

data class AccountInfo(
  val login: String,
  val reality: String,
  val currency: String,
  val balance: Double,
  val equity: Double,
  val floatingPnl: Double = equity - balance,
)

data class UserSettings(
  val apiKeyId: String = "",
  val apiSecret: String = "",
  val defaultLotSize: Double = DEFAULT_LOT_SIZE,
  val defaultRatio: Double = DEFAULT_RATIO,
  val selectedTheme: AppThemeId = AppThemeId.OBSIDIAN_LIME,
  val selectedSymbol: String = "BTCUSD",
  val selectedAccountLogin: String = "",
  val favoriteSymbols: Set<String> = emptySet(),
  val notificationsEnabled: Boolean = true,
  val instantOrderMode: Boolean = false,
) {
  val hasCredentials: Boolean
    get() = apiKeyId.isNotBlank() && apiSecret.isNotBlank()

  companion object {
    const val DEFAULT_LOT_SIZE = 0.01
    const val DEFAULT_RATIO = 1.0
  }
}

enum class TpExecutionMode(val label: String, val shortLabel: String) {
  AUTO_CLOSE("Cerrar en TP", "Auto TP"),
  ALERT_ONLY("Solo alerta en TP (gestionar parcial/total)", "Alerta TP"),
}

data class WatchedTpTarget(
  val id: String,
  val orderId: String?,
  val symbol: String,
  val side: OrderSide,
  val entryPrice: Double,
  val stopLoss: Double,
  val targetTpPrice: Double,
  val volume: Double,
  val alertOnly: Boolean,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

enum class EquityEventType {
  TICK,
  TRADE_CLOSE,
  DEPOSIT,
  WITHDRAWAL,
}

data class EquityPoint(
  val timestampMillis: Long,
  val totalCapital: Double,
  val balance: Double,
  val eventType: EquityEventType = EquityEventType.TICK,
)

data class LimitCalculation(
  val entryPrice: Double = 0.0,
  val side: OrderSide = OrderSide.BUY,
  val ratioPercent: Double = UserSettings.DEFAULT_RATIO,
  val lotSize: Double = UserSettings.DEFAULT_LOT_SIZE,
  val stopLoss: Double = 0.0,
  val takeProfit: Double = 0.0,
  val lossAtSl: Double = 0.0,
  val profitAtTp: Double = 0.0,
  val isValid: Boolean = false,
)

sealed class OrderExecutionState {
  data object Idle : OrderExecutionState()

  data object Submitting : OrderExecutionState()

  data class Success(val message: String, val orderId: String? = null) : OrderExecutionState()

  data class Error(val message: String) : OrderExecutionState()
}

data class OpenPosition(
  val id: String,
  val symbol: String,
  val side: OrderSide,
  val volume: Double,
  val openPrice: Double,
  val currentPrice: Double,
  val stopLoss: Double = 0.0,
  val takeProfit: Double = 0.0,
  val profit: Double = 0.0,
  val swap: Double = 0.0,
  val commission: Double = 0.0,
  val openTimeEpochSec: Long = 0L,
) {
  val supportsPartialClose: Boolean
    get() = volume > 0.02 + 1e-9
}

enum class StopProtectionStatus {
  NONE,
  BREAK_EVEN,
  STOP_PROFIT,
}

data class StopProtectionInfo(
  val status: StopProtectionStatus = StopProtectionStatus.NONE,
  val lockedPnl: Double = 0.0,
) {
  val isProtected: Boolean
    get() = status != StopProtectionStatus.NONE
}

data class LivePositionMetrics(
  val position: OpenPosition,
  val livePrice: Double,
  val liveProfit: Double,
  val swap: Double,
  val commission: Double,
  val stopProtection: StopProtectionInfo = StopProtectionInfo(),
  val slPnlAtStop: Double? = null,
  val tpPnlAtTarget: Double? = null,
) {
  val netPnl: Double
    get() = liveProfit + swap + commission
}

data class LiveCapitalSummary(
  val balance: Double = 0.0,
  val currency: String = "USD",
  val totalFloatingProfit: Double = 0.0,
  val totalSwap: Double = 0.0,
  val totalCommission: Double = 0.0,
  val totalCapital: Double = 0.0,
  val protectedPositionsCount: Int = 0,
  val totalLockedProfit: Double = 0.0,
)

enum class ChartTimeframe(
  val label: String,
  val periodSeconds: Int,
  val lookbackSeconds: Long,
) {
  M1("1m", 60, 140L * 60L),
  M5("5m", 300, 12L * 60L * 60L),
  M15("15m", 900, 36L * 60L * 60L),
  H1("1H", 3600, 140L * 60L * 60L),
}

sealed class PositionActionState {
  data object Idle : PositionActionState()

  data object Submitting : PositionActionState()

  data class Success(val message: String) : PositionActionState()

  data class Error(val message: String) : PositionActionState()
}

object TradeCalculator {
  /**
   * Exact business logic from core_business_logic:
   * - LONG (BUY):
   *     SL = Entry - (Entry * (ratio / 100))
   *     TP = Entry + (Entry * (ratio / 100))
   * - SHORT (SELL):
   *     SL = Entry + (Entry * (ratio / 100))
   *     TP = Entry - (Entry * (ratio / 100))
   * - P&L Preview:
   *     Loss at SL = abs(Entry - SL) * lotSize * pointValue
   *     Profit at TP = abs(TP - Entry) * lotSize * pointValue
   */
  fun calculate(
    entryPrice: Double?,
    side: OrderSide,
    ratioPercent: Double,
    lotSize: Double,
    pointValue: Double,
  ): LimitCalculation {
    if (
      entryPrice == null ||
        !entryPrice.isFinite() ||
        entryPrice <= 0.0 ||
        !ratioPercent.isFinite() ||
        ratioPercent <= 0.0 ||
        !lotSize.isFinite() ||
        lotSize <= 0.0
    ) {
      return LimitCalculation(
        side = side,
        ratioPercent = ratioPercent,
        lotSize = lotSize,
        isValid = false,
      )
    }

    val delta = entryPrice * (ratioPercent / 100.0)
    val stopLoss =
      when (side) {
        OrderSide.BUY -> entryPrice - delta
        OrderSide.SELL -> entryPrice + delta
      }
    val takeProfit =
      when (side) {
        OrderSide.BUY -> entryPrice + delta
        OrderSide.SELL -> entryPrice - delta
      }

    if (stopLoss <= 0.0 || takeProfit <= 0.0) {
      return LimitCalculation(
        entryPrice = entryPrice,
        side = side,
        ratioPercent = ratioPercent,
        lotSize = lotSize,
        stopLoss = stopLoss,
        takeProfit = takeProfit,
        isValid = false,
      )
    }

    val safePointValue = if (pointValue > 0.0 && pointValue.isFinite()) pointValue else 1.0
    val lossAtSl = abs(entryPrice - stopLoss) * lotSize * safePointValue
    val profitAtTp = abs(takeProfit - entryPrice) * lotSize * safePointValue

    return LimitCalculation(
      entryPrice = entryPrice,
      side = side,
      ratioPercent = ratioPercent,
      lotSize = lotSize,
      stopLoss = stopLoss,
      takeProfit = takeProfit,
      lossAtSl = lossAtSl,
      profitAtTp = profitAtTp,
      isValid = true,
    )
  }

  /**
   * Custom Entry + Stop Loss calculation:
   * - LONG (BUY): SL < Entry, TP = Entry + (Entry - SL) * rewardRatio (1:1 by default).
   * - SHORT (SELL): SL > Entry, TP = Entry - (SL - Entry) * rewardRatio (1:1 by default).
   */
  fun calculateFromLevels(
    entryPrice: Double?,
    stopLoss: Double?,
    side: OrderSide,
    rewardRatio: Double,
    lotSize: Double,
    pointValue: Double,
  ): LimitCalculation {
    val safeSl = stopLoss?.takeIf { it.isFinite() && it > 0.0 } ?: 0.0

    if (
      entryPrice == null ||
        !entryPrice.isFinite() ||
        entryPrice <= 0.0 ||
        safeSl <= 0.0 ||
        !rewardRatio.isFinite() ||
        rewardRatio <= 0.0 ||
        !lotSize.isFinite() ||
        lotSize <= 0.0
    ) {
      return LimitCalculation(
        entryPrice = entryPrice ?: 0.0,
        side = side,
        ratioPercent = rewardRatio,
        lotSize = lotSize,
        stopLoss = safeSl,
        isValid = false,
      )
    }

    val isEntryOnValidSide =
      when (side) {
        OrderSide.BUY -> entryPrice > safeSl
        OrderSide.SELL -> entryPrice < safeSl
      }
    if (!isEntryOnValidSide) {
      return LimitCalculation(
        entryPrice = entryPrice,
        side = side,
        ratioPercent = rewardRatio,
        lotSize = lotSize,
        stopLoss = safeSl,
        isValid = false,
      )
    }

    val riskDistance = abs(entryPrice - safeSl)
    val rewardDistance = riskDistance * rewardRatio
    val takeProfit =
      when (side) {
        OrderSide.BUY -> entryPrice + rewardDistance
        OrderSide.SELL -> entryPrice - rewardDistance
      }

    if (!takeProfit.isFinite() || takeProfit <= 0.0) {
      return LimitCalculation(
        entryPrice = entryPrice,
        side = side,
        ratioPercent = rewardRatio,
        lotSize = lotSize,
        stopLoss = safeSl,
        takeProfit = takeProfit,
        isValid = false,
      )
    }

    val safePointValue = if (pointValue > 0.0 && pointValue.isFinite()) pointValue else 1.0
    val lossAtSl = riskDistance * lotSize * safePointValue
    val profitAtTp = rewardDistance * lotSize * safePointValue

    return LimitCalculation(
      entryPrice = entryPrice,
      side = side,
      ratioPercent = rewardRatio,
      lotSize = lotSize,
      stopLoss = safeSl,
      takeProfit = takeProfit,
      lossAtSl = lossAtSl,
      profitAtTp = profitAtTp,
      isValid = true,
    )
  }

  /**
   * ORB (Opening Range Breakout) box calculation:
   * - Box window: 1h before market open to 30m after market open.
   * - LONG (BUY): SL = ORB Low, TP = Entry + (Entry - SL) * rewardRatio (1:1 by default).
   * - SHORT (SELL): SL = ORB High, TP = Entry - (SL - Entry) * rewardRatio (1:1 by default).
   */
  fun calculateOrb(
    entryPrice: Double?,
    side: OrderSide,
    orbBox: OrbBox?,
    rewardRatio: Double,
    lotSize: Double,
    pointValue: Double,
  ): LimitCalculation {
    val boxSl =
      when {
        orbBox == null -> 0.0
        side == OrderSide.BUY -> orbBox.low
        else -> orbBox.high
      }
    return calculateFromLevels(
      entryPrice = entryPrice,
      stopLoss = boxSl.takeIf { orbBox != null && it > 0.0 },
      side = side,
      rewardRatio = rewardRatio,
      lotSize = lotSize,
      pointValue = pointValue,
    )
  }

  fun formatCurrencySigned(amount: Double, isPositive: Boolean, symbol: String = "$"): String {
    val prefix = if (isPositive) "+" else "-"
    return String.format(Locale.US, "%s%s%.2f", prefix, symbol, abs(amount))
  }

  fun formatBalance(amount: Double, currency: String = "USD"): String {
    val symbol =
      when (currency.uppercase(Locale.US)) {
        "USD", "USDT" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "JPY" -> "¥"
        "BTC" -> "₿"
        else -> "$currency "
      }
    return String.format(Locale.US, "%s%,.2f", symbol, amount)
  }

  fun estimateMoneyDelta(
    position: OpenPosition,
    targetPrice: Double,
    instrument: Instrument?,
  ): Double {
    if (targetPrice <= 0.0 || position.openPrice <= 0.0 || !targetPrice.isFinite()) return 0.0
    val targetDelta =
      if (position.side == OrderSide.BUY) targetPrice - position.openPrice
      else position.openPrice - targetPrice
    val oldDelta =
      if (position.currentPrice > 0.0) {
        if (position.side == OrderSide.BUY) position.currentPrice - position.openPrice
        else position.openPrice - position.currentPrice
      } else {
        0.0
      }
    val tick =
      if (instrument != null) {
        10.0.pow(-instrument.digits.coerceIn(0, 8))
      } else {
        1e-5
      }

    return if (abs(oldDelta) > tick * 2.0 && abs(position.profit) > 0.01) {
      val valuePerPriceUnit = abs(position.profit / oldDelta)
      targetDelta * valuePerPriceUnit
    } else {
      val rawPointValue = instrument?.effectivePointValue() ?: 1.0
      val currencyAdjustedPointValue =
        if (
          instrument != null &&
            instrument.pointValue <= 0.0 &&
            instrument.quoteCurrency.equals("JPY", ignoreCase = true) &&
            targetPrice > 10.0
        ) {
          rawPointValue / targetPrice
        } else {
          rawPointValue
        }
      targetDelta * position.volume * currencyAdjustedPointValue
    }
  }

  fun evaluateStopProtection(
    position: OpenPosition,
    instrument: Instrument?,
  ): StopProtectionInfo {
    if (position.stopLoss <= 0.0 || position.openPrice <= 0.0) {
      return StopProtectionInfo()
    }
    val tick =
      when {
        instrument != null && instrument.priceStep > 0.0 && instrument.priceStep.isFinite() ->
          instrument.priceStep
        instrument != null -> 10.0.pow(-instrument.digits.coerceIn(0, 8))
        else -> 1e-5
      }
    val directionalDiff =
      if (position.side == OrderSide.BUY) position.stopLoss - position.openPrice
      else position.openPrice - position.stopLoss
    val breakEvenTolerance = tick * 1.5

    return when {
      abs(directionalDiff) <= breakEvenTolerance -> {
        StopProtectionInfo(status = StopProtectionStatus.BREAK_EVEN, lockedPnl = 0.0)
      }
      directionalDiff > breakEvenTolerance -> {
        val locked = estimateMoneyDelta(position, position.stopLoss, instrument).coerceAtLeast(0.0)
        StopProtectionInfo(status = StopProtectionStatus.STOP_PROFIT, lockedPnl = locked)
      }
      else -> StopProtectionInfo(status = StopProtectionStatus.NONE, lockedPnl = 0.0)
    }
  }

  fun estimateLivePositionMetrics(
    position: OpenPosition,
    quote: QuoteTick?,
    instrument: Instrument?,
  ): LivePositionMetrics {
    val livePrice =
      when {
        quote != null -> if (position.side == OrderSide.BUY) quote.bid else quote.ask
        position.currentPrice > 0.0 -> position.currentPrice
        else -> position.openPrice
      }

    val liveProfit =
      if (quote == null || livePrice <= 0.0 || position.openPrice <= 0.0) {
        position.profit
      } else {
        estimateMoneyDelta(position, livePrice, instrument)
      }

    val protection = evaluateStopProtection(position, instrument)
    val slPnl =
      if (position.stopLoss > 0.0 && position.openPrice > 0.0) {
        estimateMoneyDelta(position, position.stopLoss, instrument)
      } else {
        null
      }
    val tpPnl =
      if (position.takeProfit > 0.0 && position.openPrice > 0.0) {
        estimateMoneyDelta(position, position.takeProfit, instrument)
      } else {
        null
      }

    return LivePositionMetrics(
      position = position,
      livePrice = livePrice,
      liveProfit = liveProfit,
      swap = position.swap,
      commission = position.commission,
      stopProtection = protection,
      slPnlAtStop = slPnl,
      tpPnlAtTarget = tpPnl,
    )
  }

  fun computeLiveCapital(
    account: AccountInfo?,
    positionMetrics: List<LivePositionMetrics>,
  ): LiveCapitalSummary {
    val balance = account?.balance ?: 0.0
    val currency = account?.currency ?: "USD"
    if (positionMetrics.isEmpty()) {
      val serverEquity = account?.equity ?: balance
      val serverFloating = account?.floatingPnl ?: (serverEquity - balance)
      return LiveCapitalSummary(
        balance = balance,
        currency = currency,
        totalFloatingProfit = serverFloating,
        totalSwap = 0.0,
        totalCommission = 0.0,
        totalCapital = serverEquity,
        protectedPositionsCount = 0,
        totalLockedProfit = 0.0,
      )
    }

    val floating = positionMetrics.sumOf { it.liveProfit }
    val swap = positionMetrics.sumOf { it.swap }
    val commission = positionMetrics.sumOf { it.commission }
    val protectedMetrics = positionMetrics.filter { it.stopProtection.isProtected }
    val totalLocked = protectedMetrics.sumOf { it.stopProtection.lockedPnl }
    return LiveCapitalSummary(
      balance = balance,
      currency = currency,
      totalFloatingProfit = floating,
      totalSwap = swap,
      totalCommission = commission,
      totalCapital = balance + floating + swap + commission,
      protectedPositionsCount = protectedMetrics.size,
      totalLockedProfit = totalLocked,
    )
  }
}
