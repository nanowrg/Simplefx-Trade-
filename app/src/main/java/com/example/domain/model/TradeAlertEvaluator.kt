package com.example.domain.model

import kotlin.math.abs
import kotlin.math.max

sealed class TradeAlertEvent {
  data class StopLossHit(
    val dedupeKey: String,
    val symbol: String,
    val side: OrderSide,
    val volume: Double,
    val triggerPrice: Double,
    val estimatedPnl: Double?,
    val consumedTargetId: String? = null,
  ) : TradeAlertEvent()

  data class TakeProfitHit(
    val dedupeKey: String,
    val symbol: String,
    val side: OrderSide,
    val volume: Double,
    val triggerPrice: Double,
    val isAlertOnlyManagePrompt: Boolean,
    val estimatedPnl: Double?,
    val consumedTargetId: String? = null,
  ) : TradeAlertEvent()
}

object TradeAlertEvaluator {

  fun findMatchingWatchedTarget(
    position: OpenPosition,
    watchedTargets: List<WatchedTpTarget>,
  ): WatchedTpTarget? {
    val candidates =
      watchedTargets.filter { target ->
        target.symbol == position.symbol &&
          target.side == position.side &&
          abs(target.volume - position.volume) <= 0.005
      }
    if (candidates.isEmpty()) return null
    return candidates.minByOrNull { abs(it.entryPrice - position.openPrice) }
  }

  fun evaluateOpenPositions(
    previousPositions: Map<String, OpenPosition>,
    currentPositions: List<OpenPosition>,
    liveQuotes: Map<String, QuoteTick>,
    watchedTargets: List<WatchedTpTarget>,
    manuallyClosedIds: Set<String>,
  ): List<TradeAlertEvent> {
    val events = mutableListOf<TradeAlertEvent>()
    val currentById = currentPositions.associateBy { it.id }

    // 1. Live price checks on currently open positions
    for (pos in currentPositions) {
      val quote = liveQuotes[pos.symbol]
      val marketPrice =
        when {
          quote != null -> if (pos.side == OrderSide.BUY) quote.bid else quote.ask
          pos.currentPrice > 0.0 -> pos.currentPrice
          else -> 0.0
        }
      if (marketPrice <= 0.0) continue

      val matchedTarget = findMatchingWatchedTarget(pos, watchedTargets)

      // SL check
      if (pos.stopLoss > 0.0) {
        val hitSl =
          when (pos.side) {
            OrderSide.BUY -> marketPrice <= pos.stopLoss
            OrderSide.SELL -> marketPrice >= pos.stopLoss
          }
        if (hitSl) {
          events.add(
            TradeAlertEvent.StopLossHit(
              dedupeKey = "pos_${pos.id}",
              symbol = pos.symbol,
              side = pos.side,
              volume = pos.volume,
              triggerPrice = pos.stopLoss,
              estimatedPnl = pos.profit + pos.swap + pos.commission,
              consumedTargetId = matchedTarget?.id,
            )
          )
          continue
        }
      }

      // Broker TP check (AUTO_CLOSE orders including 0.01 1:1)
      if (pos.takeProfit > 0.0) {
        val hitTp =
          when (pos.side) {
            OrderSide.BUY -> marketPrice >= pos.takeProfit
            OrderSide.SELL -> marketPrice <= pos.takeProfit
          }
        if (hitTp) {
          events.add(
            TradeAlertEvent.TakeProfitHit(
              dedupeKey = "pos_${pos.id}",
              symbol = pos.symbol,
              side = pos.side,
              volume = pos.volume,
              triggerPrice = pos.takeProfit,
              isAlertOnlyManagePrompt = false,
              estimatedPnl = pos.profit + pos.swap + pos.commission,
              consumedTargetId = matchedTarget?.id,
            )
          )
          continue
        }
      }

      // Watched TP Alert check (ALERT_ONLY mode for > 0.02 lots where broker TP was omitted)
      if (matchedTarget != null && matchedTarget.alertOnly && matchedTarget.targetTpPrice > 0.0) {
        val hitTarget =
          when (pos.side) {
            OrderSide.BUY -> marketPrice >= matchedTarget.targetTpPrice
            OrderSide.SELL -> marketPrice <= matchedTarget.targetTpPrice
          }
        if (hitTarget) {
          events.add(
            TradeAlertEvent.TakeProfitHit(
              dedupeKey = "target_${matchedTarget.id}_pos_${pos.id}",
              symbol = pos.symbol,
              side = pos.side,
              volume = pos.volume,
              triggerPrice = matchedTarget.targetTpPrice,
              isAlertOnlyManagePrompt = true,
              estimatedPnl = pos.profit + pos.swap + pos.commission,
              consumedTargetId = matchedTarget.id,
            )
          )
        }
      }
    }

    // 2. Disappeared positions (closed on broker server between polls, e.g. quick SL or TP fill)
    for ((prevId, prevPos) in previousPositions) {
      if (prevId in currentById || prevId in manuallyClosedIds) continue

      val quote = liveQuotes[prevPos.symbol]
      val lastPrice =
        when {
          quote != null -> if (prevPos.side == OrderSide.BUY) quote.bid else quote.ask
          prevPos.currentPrice > 0.0 -> prevPos.currentPrice
          else -> prevPos.openPrice
        }
      val matchedTarget = findMatchingWatchedTarget(prevPos, watchedTargets)

      val slDist = if (prevPos.stopLoss > 0.0) abs(lastPrice - prevPos.stopLoss) else Double.MAX_VALUE
      val tpRef =
        when {
          prevPos.takeProfit > 0.0 -> prevPos.takeProfit
          matchedTarget != null && matchedTarget.targetTpPrice > 0.0 -> matchedTarget.targetTpPrice
          else -> 0.0
        }
      val tpDist = if (tpRef > 0.0) abs(lastPrice - tpRef) else Double.MAX_VALUE

      val likelyTp =
        when {
          tpRef > 0.0 && prevPos.stopLoss > 0.0 -> tpDist <= slDist
          tpRef > 0.0 -> prevPos.profit >= 0.0
          prevPos.stopLoss > 0.0 -> false
          else -> prevPos.profit >= 0.0
        }

      if (likelyTp && tpRef > 0.0) {
        events.add(
          TradeAlertEvent.TakeProfitHit(
            dedupeKey = "pos_${prevPos.id}",
            symbol = prevPos.symbol,
            side = prevPos.side,
            volume = prevPos.volume,
            triggerPrice = tpRef,
            isAlertOnlyManagePrompt = false,
            estimatedPnl = prevPos.profit + prevPos.swap + prevPos.commission,
            consumedTargetId = matchedTarget?.id,
          )
        )
      } else if (prevPos.stopLoss > 0.0) {
        events.add(
          TradeAlertEvent.StopLossHit(
            dedupeKey = "pos_${prevPos.id}",
            symbol = prevPos.symbol,
            side = prevPos.side,
            volume = prevPos.volume,
            triggerPrice = prevPos.stopLoss,
            estimatedPnl = prevPos.profit + prevPos.swap + prevPos.commission,
            consumedTargetId = matchedTarget?.id,
          )
        )
      }
    }

    return events
  }

  /**
   * Classifies account balance/capital changes into EquityPoint events so deposits and
   * withdrawals stand out clearly on the real-time equity curve.
   */
  fun classifyEquityEvent(
    prevBalance: Double?,
    prevCapital: Double?,
    newBalance: Double,
    newCapital: Double,
  ): EquityEventType {
    if (prevBalance == null || prevCapital == null) return EquityEventType.TICK
    val deltaBalance = newBalance - prevBalance
    if (abs(deltaBalance) <= 0.01) return EquityEventType.TICK

    val deltaCapital = newCapital - prevCapital
    // When closing a trade, balance changes by realized PnL while total capital stays near-continuous.
    // When depositing or withdrawing, BOTH balance and total capital shift by ~deltaBalance.
    val tolerance = max(1.0, abs(deltaBalance) * 0.25)
    return if (abs(deltaCapital - deltaBalance) <= tolerance) {
      if (deltaBalance > 0.0) EquityEventType.DEPOSIT else EquityEventType.WITHDRAWAL
    } else {
      EquityEventType.TRADE_CLOSE
    }
  }
}
