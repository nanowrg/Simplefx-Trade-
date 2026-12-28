package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CandleBar
import com.example.domain.model.OrbChartSnapshot
import com.example.domain.model.OrbPhase
import com.example.domain.model.OrbSessionResolver
import com.example.domain.model.QuoteTick
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTradingColors
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

val OrbNeutralBlue = Color(0xFF2196F3)
val OrbAmberWarning = Color(0xFFFFB020)
val OrbEma200Color = Color(0xFFFF9F0A) // iOS systemOrange — high contrast in light & dark

data class OrbViewportState(
  val zoom: Float = 1f,
  val panOffsetBars: Float = 0f,
  val selectedIndex: Int? = null,
)

@Composable
fun OrbChartCanvas(
  snapshot: OrbChartSnapshot,
  activeQuote: QuoteTick?,
  viewport: OrbViewportState,
  onViewportChange: (OrbViewportState) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val isLight = isCurrentThemeLight()
  val textMeasurer = rememberTextMeasurer()
  val labelTextColor = MaterialTheme.colorScheme.onSurfaceVariant
  val surfaceColor = MaterialTheme.colorScheme.surface
  val primaryColor = MaterialTheme.colorScheme.primary
  val gridColor =
    if (isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.07f)
  val borderColor =
    if (isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.12f)

  // Merge live tick into the last candle so the chart updates fluidly without waiting for poll
  val displayCandles =
    remember(snapshot.candles, activeQuote?.bid, activeQuote?.ask) {
      val base = snapshot.candles
      val livePrice =
        activeQuote?.let { q ->
          when {
            q.bid > 0.0 && q.ask > 0.0 -> (q.bid + q.ask) / 2.0
            q.bid > 0.0 -> q.bid
            q.ask > 0.0 -> q.ask
            else -> null
          }
        }
      if (base.isEmpty() || livePrice == null) {
        base
      } else {
        val last = base.last()
        val updatedLast =
          last.copy(
            close = livePrice,
            high = max(last.high, livePrice),
            low = min(last.low, livePrice),
          )
        base.dropLast(1) + updatedLast
      }
    }

  val boxColor =
    when (snapshot.breakout.phase) {
      OrbPhase.BREAKOUT_LONG -> tradingColors.profit
      OrbPhase.BREAKOUT_SHORT -> tradingColors.loss
      OrbPhase.NO_BREAKOUT -> OrbAmberWarning
      OrbPhase.FORMING, OrbPhase.WAITING_BREAKOUT -> OrbNeutralBlue
    }

  val tfSec = snapshot.timeframe.periodSeconds.toLong()
  val lastCandleSec = displayCandles.lastOrNull()?.timeEpochSec ?: (snapshot.window.startMillis / 1000L)
  val expireSec = snapshot.window.expireMillis / 1000L
  // Show subtle future horizontal room for the active breakout/extension lines
  val futureBarsNeeded =
    if (snapshot.window.expireMillis > lastCandleSec * 1000L) {
      (((expireSec - lastCandleSec).toFloat() / tfSec.toFloat()).coerceIn(3f, 26f)).toInt()
    } else {
      3
    }
  val totalVirtualSlots = displayCandles.size + futureBarsNeeded

  Canvas(
    modifier =
      modifier
        .fillMaxSize()
        .pointerInput(displayCandles.size, totalVirtualSlots, viewport) {
          detectTapGestures { offset ->
            val plotRightPad = 76.dp.toPx()
            val plotLeftPad = 8.dp.toPx()
            val plotWidth = (size.width - plotRightPad - plotLeftPad).coerceAtLeast(1f)
            if (displayCandles.isEmpty() || offset.x < plotLeftPad || offset.x > plotLeftPad + plotWidth) {
              onViewportChange(viewport.copy(selectedIndex = null))
              return@detectTapGestures
            }
            val visibleSlots = (totalVirtualSlots.toFloat() / viewport.zoom).coerceIn(10f, totalVirtualSlots.toFloat())
            val maxPan = (totalVirtualSlots.toFloat() - visibleSlots).coerceAtLeast(0f)
            val startSlot = (maxPan - viewport.panOffsetBars).coerceIn(0f, maxPan)
            val frac = ((offset.x - plotLeftPad) / plotWidth).coerceIn(0f, 1f)
            val rawIndex = (startSlot + frac * visibleSlots).toInt()
            val clamped = rawIndex.coerceIn(0, displayCandles.lastIndex)
            val nextIdx = if (viewport.selectedIndex == clamped) null else clamped
            onViewportChange(viewport.copy(selectedIndex = nextIdx))
          }
        }
        .pointerInput(totalVirtualSlots, viewport) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var currentViewport = viewport
            var panLockedHorizontal = false
            var totalDragX = 0f
            var totalDragY = 0f
            val touchSlop = viewConfiguration.touchSlop

            while (true) {
              val event = awaitPointerEvent()
              val pressedCount = event.changes.count { it.pressed }
              if (pressedCount == 0) break

              val plotRightPad = 76.dp.toPx()
              val plotLeftPad = 8.dp.toPx()
              val plotWidth = (size.width - plotRightPad - plotLeftPad).coerceAtLeast(1f)

              if (pressedCount >= 2) {
                val zoomChange = event.calculateZoom()
                val pan = event.calculatePan()
                if (zoomChange != 1f || pan.x != 0f) {
                  val newZoom = (currentViewport.zoom * zoomChange).coerceIn(1f, 6f)
                  val visibleSlots = (totalVirtualSlots.toFloat() / newZoom).coerceIn(10f, totalVirtualSlots.toFloat())
                  val maxPan = (totalVirtualSlots.toFloat() - visibleSlots).coerceAtLeast(0f)
                  val deltaBars = (pan.x / plotWidth) * visibleSlots
                  val newPan = (currentViewport.panOffsetBars + deltaBars).coerceIn(0f, maxPan)
                  currentViewport = currentViewport.copy(zoom = newZoom, panOffsetBars = newPan)
                  onViewportChange(currentViewport)
                  event.changes.forEach { it.consume() }
                }
              } else {
                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.first()
                val delta = change.positionChange()
                totalDragX += abs(delta.x)
                totalDragY += abs(delta.y)

                if (!panLockedHorizontal && (totalDragX > touchSlop || totalDragY > touchSlop)) {
                  if (totalDragX > totalDragY * 1.15f && currentViewport.zoom > 1.01f) {
                    panLockedHorizontal = true
                  } else if (totalDragY > totalDragX * 1.15f) {
                    // Yield gracefully to parent vertical scroll
                    break
                  }
                }

                if (panLockedHorizontal && delta.x != 0f) {
                  val visibleSlots =
                    (totalVirtualSlots.toFloat() / currentViewport.zoom).coerceIn(10f, totalVirtualSlots.toFloat())
                  val maxPan = (totalVirtualSlots.toFloat() - visibleSlots).coerceAtLeast(0f)
                  val deltaBars = (delta.x / plotWidth) * visibleSlots
                  val newPan = (currentViewport.panOffsetBars + deltaBars).coerceIn(0f, maxPan)
                  currentViewport = currentViewport.copy(panOffsetBars = newPan)
                  onViewportChange(currentViewport)
                  change.consume()
                }
              }
            }
          }
        },
  ) {
    if (displayCandles.isEmpty()) return@Canvas

    val rightAxisWidth = 76.dp.toPx()
    val bottomAxisHeight = 24.dp.toPx()
    val leftPad = 8.dp.toPx()
    val topPad = 14.dp.toPx()

    val plotLeft = leftPad
    val plotTop = topPad
    val plotRight = (size.width - rightAxisWidth).coerceAtLeast(plotLeft + 20f)
    val plotBottom = (size.height - bottomAxisHeight).coerceAtLeast(plotTop + 20f)
    val plotWidth = plotRight - plotLeft
    val plotHeight = plotBottom - plotTop

    val visibleSlots =
      (totalVirtualSlots.toFloat() / viewport.zoom).coerceIn(10f, totalVirtualSlots.toFloat())
    val maxPan = (totalVirtualSlots.toFloat() - visibleSlots).coerceAtLeast(0f)
    val startSlot = (maxPan - viewport.panOffsetBars).coerceIn(0f, maxPan)
    val endSlot = startSlot + visibleSlots
    val slotWidth = plotWidth / visibleSlots

    val firstCandleIdx = floor(startSlot).toInt().coerceIn(0, displayCandles.lastIndex)
    val lastCandleIdx = ceil(endSlot).toInt().coerceIn(0, displayCandles.lastIndex)

    // Compute visible Y scale covering candles + ORB box + extensions + visible EMA 200
    var minPrice = snapshot.orbLow
    var maxPrice = snapshot.orbHigh
    for (i in firstCandleIdx..lastCandleIdx) {
      val c = displayCandles[i]
      minPrice = min(minPrice, c.low)
      maxPrice = max(maxPrice, c.high)
      val ema = snapshot.ema200ByCandleIndex.getOrNull(i)
      if (ema != null) {
        minPrice = min(minPrice, ema)
        maxPrice = max(maxPrice, ema)
      }
    }
    // Always include ±0.5x and ±1.0x extensions when box is ready so targets are clearly visible
    if (!snapshot.window.isForming && snapshot.orbSize > 0.0) {
      minPrice = min(minPrice, snapshot.extDn10)
      maxPrice = max(maxPrice, snapshot.extUp10)
    }
    snapshot.breakout.takeProfit1To1?.let {
      minPrice = min(minPrice, it)
      maxPrice = max(maxPrice, it)
    }
    val rawRange = (maxPrice - minPrice).takeIf { it > 0.0 } ?: (abs(maxPrice) * 0.01).coerceAtLeast(1.0)
    val paddedMin = minPrice - rawRange * 0.09
    val paddedMax = maxPrice + rawRange * 0.09
    val priceSpan = (paddedMax - paddedMin).coerceAtLeast(1e-9)

    fun priceToY(price: Double): Float {
      val ratio = ((price - paddedMin) / priceSpan).toFloat()
      return plotBottom - ratio * plotHeight
    }

    fun slotToX(slot: Float): Float = plotLeft + (slot - startSlot) * slotWidth

    // Convert any epoch timestamp (ms) into continuous virtual slot index on this chart
    fun epochSecToSlot(epochSec: Long): Float {
      if (displayCandles.size == 1) return 0.5f
      val firstSec = displayCandles.first().timeEpochSec
      if (epochSec <= firstSec) {
        return ((epochSec - firstSec).toFloat() / tfSec.toFloat())
      }
      val lastSec = displayCandles.last().timeEpochSec
      if (epochSec >= lastSec) {
        return (displayCandles.lastIndex.toFloat()) + ((epochSec - lastSec).toFloat() / tfSec.toFloat())
      }
      // Binary search bracketing candles so gaps (weekends/holidays) map smoothly
      var lo = 0
      var hi = displayCandles.lastIndex
      while (lo + 1 < hi) {
        val mid = (lo + hi) / 2
        if (displayCandles[mid].timeEpochSec <= epochSec) lo = mid else hi = mid
      }
      val a = displayCandles[lo].timeEpochSec
      val b = displayCandles[hi].timeEpochSec
      val frac = if (b > a) ((epochSec - a).toFloat() / (b - a).toFloat()) else 0f
      return lo.toFloat() + frac
    }

    val priceLabelStyle =
      TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        color = labelTextColor,
      )
    val axisLabelStyle =
      TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontSize = 10.sp,
        color = labelTextColor.copy(alpha = 0.85f),
      )

    // 1. Subtle horizontal grid + right price axis labels
    val gridLevels = 5
    for (step in 0..gridLevels) {
      val frac = step.toFloat() / gridLevels.toFloat()
      val y = plotBottom - frac * plotHeight
      val price = paddedMin + priceSpan * frac.toDouble()
      drawLine(
        color = gridColor,
        start = Offset(plotLeft, y),
        end = Offset(plotRight, y),
        strokeWidth = 0.75.dp.toPx(),
      )
      val text = snapshot.instrument.formatPrice(price)
      val measured = textMeasurer.measure(text, priceLabelStyle)
      drawText(
        textLayoutResult = measured,
        topLeft =
          Offset(
            x = plotRight + 6.dp.toPx(),
            y = (y - measured.size.height / 2f).coerceIn(2f, plotBottom - measured.size.height),
          ),
      )
    }

    // Divider lines separating axes
    drawLine(color = borderColor, start = Offset(plotRight, plotTop), end = Offset(plotRight, plotBottom), strokeWidth = 0.75.dp.toPx())
    drawLine(color = borderColor, start = Offset(plotLeft, plotBottom), end = Offset(plotRight, plotBottom), strokeWidth = 0.75.dp.toPx())

    // 2. Clipped plot area: ORB box, breakout zones, extensions, candlesticks, EMA 200
    clipRect(left = plotLeft, top = plotTop, right = plotRight, bottom = plotBottom) {
      val orbStartX = slotToX(epochSecToSlot(snapshot.window.startMillis / 1000L))
      val orbEndX = slotToX(epochSecToSlot(snapshot.window.endMillis / 1000L))
      val orbExpireX = slotToX(epochSecToSlot(snapshot.window.expireMillis / 1000L))
      val orbTopY = priceToY(snapshot.orbHigh)
      val orbBottomY = priceToY(snapshot.orbLow)

      // 2a. ORB Box fill + border
      val boxLeft = orbStartX
      val boxRight = max(orbEndX, orbStartX + 4.dp.toPx())
      val boxHeight = max(orbBottomY - orbTopY, 2.dp.toPx())
      drawRect(
        color = boxColor.copy(alpha = if (isLight) 0.14f else 0.18f),
        topLeft = Offset(boxLeft, orbTopY),
        size = Size(boxRight - boxLeft, boxHeight),
      )
      drawRect(
        color = boxColor.copy(alpha = 0.90f),
        topLeft = Offset(boxLeft, orbTopY),
        size = Size(boxRight - boxLeft, boxHeight),
        style = Stroke(width = 1.6.dp.toPx()),
      )

      // Subtle dashed market open anchor inside the box (Open = start + 60m)
      val openX = slotToX(epochSecToSlot(snapshot.window.openMillis / 1000L))
      if (openX in boxLeft..boxRight) {
        drawLine(
          color = boxColor.copy(alpha = 0.45f),
          start = Offset(openX, plotTop),
          end = Offset(openX, plotBottom),
          strokeWidth = 1.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
        )
      }

      // 2b. Breakout Risk/Reward shading (read-only visual guide!)
      val bo = snapshot.breakout
      if (bo.direction != 0 && bo.breakoutEpochSec != null && bo.entryPrice != null && bo.stopLoss != null && bo.takeProfit1To1 != null) {
        val boX = slotToX(epochSecToSlot(bo.breakoutEpochSec)).coerceAtLeast(boxRight)
        val zoneRight = max(orbExpireX, boX + 20.dp.toPx())
        val entryY = priceToY(bo.entryPrice)
        val slY = priceToY(bo.stopLoss)
        val tpY = priceToY(bo.takeProfit1To1)

        // Risk zone (Entry -> SL)
        drawRect(
          color = tradingColors.loss.copy(alpha = if (isLight) 0.09f else 0.13f),
          topLeft = Offset(boX, min(entryY, slY)),
          size = Size(zoneRight - boX, abs(slY - entryY).coerceAtLeast(1f)),
        )
        // Reward zone (Entry -> TP 1:1)
        drawRect(
          color = tradingColors.profit.copy(alpha = if (isLight) 0.10f else 0.14f),
          topLeft = Offset(boX, min(entryY, tpY)),
          size = Size(zoneRight - boX, abs(tpY - entryY).coerceAtLeast(1f)),
        )

        // Solid horizontal reference lines for Entry, SL, TP 1:1
        drawLine(color = boxColor.copy(alpha = 0.9f), start = Offset(boX, entryY), end = Offset(zoneRight, entryY), strokeWidth = 1.4.dp.toPx())
        drawLine(color = tradingColors.loss.copy(alpha = 0.9f), start = Offset(boX, slY), end = Offset(zoneRight, slY), strokeWidth = 1.4.dp.toPx())
        drawLine(color = tradingColors.profit.copy(alpha = 0.95f), start = Offset(boX, tpY), end = Offset(zoneRight, tpY), strokeWidth = 1.6.dp.toPx())
      }

      // 2c. Dashed ±0.5x and ±1.0x extensions (from end of box to expireMillis)
      if (!snapshot.window.isForming && snapshot.orbSize > 0.0) {
        val extRight = max(orbExpireX, boxRight + 16.dp.toPx())
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        val extSpecs =
          listOf(
            snapshot.extUp05 to "+0.5x" to tradingColors.profit.copy(alpha = 0.55f),
            snapshot.extUp10 to "+1.0x" to tradingColors.profit.copy(alpha = 0.85f),
            snapshot.extDn05 to "-0.5x" to tradingColors.loss.copy(alpha = 0.55f),
            snapshot.extDn10 to "-1.0x" to tradingColors.loss.copy(alpha = 0.85f),
          )
        extSpecs.forEach { (levelPair, extColor) ->
          val (levelPrice, tag) = levelPair
          val y = priceToY(levelPrice)
          drawLine(
            color = extColor,
            start = Offset(boxRight, y),
            end = Offset(extRight, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dash,
          )
          val tagLayout =
            textMeasurer.measure(
              tag,
              TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = extColor,
              ),
            )
          val labelX = (min(extRight, plotRight) - tagLayout.size.width - 3.dp.toPx()).coerceAtLeast(boxRight + 3.dp.toPx())
          drawText(
            textLayoutResult = tagLayout,
            topLeft = Offset(labelX, y - tagLayout.size.height - 1.dp.toPx()),
          )
        }
      }

      // 2d. ORB Tag pill inside top-left corner of the box
      val orbTagText = if (snapshot.window.isForming) "ORB · Formando" else "ORB"
      val orbTagStyle =
        TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontSize = 9.5.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
      val orbTagMeasured = textMeasurer.measure(orbTagText, orbTagStyle)
      val pillPadH = 5.dp.toPx()
      val pillPadV = 2.dp.toPx()
      val pillW = orbTagMeasured.size.width + pillPadH * 2f
      val pillH = orbTagMeasured.size.height + pillPadV * 2f
      val pillLeft = (boxLeft + 4.dp.toPx()).coerceIn(plotLeft + 2f, plotRight - pillW - 2f)
      val pillTop = (orbTopY - pillH - 3.dp.toPx()).coerceAtLeast(plotTop + 2f)
      drawRoundRect(
        color = boxColor.copy(alpha = 0.92f),
        topLeft = Offset(pillLeft, pillTop),
        size = Size(pillW, pillH),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx()),
      )
      drawText(orbTagMeasured, topLeft = Offset(pillLeft + pillPadH, pillTop + pillPadV))

      // 2e. Candlesticks
      val candleBodyWidth = (slotWidth * 0.62f).coerceIn(2.dp.toPx(), 14.dp.toPx())
      for (i in firstCandleIdx..lastCandleIdx) {
        val c = displayCandles[i]
        val cx = slotToX(i + 0.5f)
        val isBull = c.close >= c.open
        val candleColor = if (isBull) tradingColors.profit else tradingColors.loss

        val highY = priceToY(c.high)
        val lowY = priceToY(c.low)
        val openY = priceToY(c.open)
        val closeY = priceToY(c.close)

        drawLine(
          color = candleColor.copy(alpha = 0.90f),
          start = Offset(cx, highY),
          end = Offset(cx, lowY),
          strokeWidth = 1.15.dp.toPx(),
          cap = StrokeCap.Round,
        )

        val bodyTop = min(openY, closeY)
        val bodyH = max(abs(closeY - openY), 1.4.dp.toPx())
        drawRect(
          color = candleColor,
          topLeft = Offset(cx - candleBodyWidth / 2f, bodyTop),
          size = Size(candleBodyWidth, bodyH),
        )
      }

      // 2f. Breakout confirmation marker dot on exact breakout bar
      if (bo.direction != 0 && bo.breakoutEpochSec != null) {
        val boIdx = displayCandles.indexOfFirst { it.timeEpochSec == bo.breakoutEpochSec }
        if (boIdx >= 0) {
          val boCandle = displayCandles[boIdx]
          val bx = slotToX(boIdx + 0.5f)
          val by = if (bo.direction == 1) priceToY(boCandle.low) + 9.dp.toPx() else priceToY(boCandle.high) - 9.dp.toPx()
          drawCircle(color = boxColor, radius = 4.5.dp.toPx(), center = Offset(bx, by))
          drawCircle(color = surfaceColor, radius = 2.dp.toPx(), center = Offset(bx, by))
        }
      }

      // 2g. EMA 200 1H smooth curve
      val emaPath = Path()
      var started = false
      for (i in firstCandleIdx..lastCandleIdx) {
        val emaVal = snapshot.ema200ByCandleIndex.getOrNull(i) ?: continue
        val x = slotToX(i + 0.5f)
        val y = priceToY(emaVal)
        if (!started) {
          emaPath.moveTo(x, y)
          started = true
        } else {
          emaPath.lineTo(x, y)
        }
      }
      if (started) {
        drawPath(
          path = emaPath,
          color = OrbEma200Color,
          style =
            Stroke(
              width = 2.dp.toPx(),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            ),
        )
      }

      // 2h. Crosshair line if user tapped a candle
      viewport.selectedIndex?.let { selIdx ->
        if (selIdx in displayCandles.indices) {
          val selX = slotToX(selIdx + 0.5f)
          val selY = priceToY(displayCandles[selIdx].close)
          val guideDash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
          drawLine(
            color = primaryColor.copy(alpha = 0.65f),
            start = Offset(selX, plotTop),
            end = Offset(selX, plotBottom),
            strokeWidth = 1.dp.toPx(),
            pathEffect = guideDash,
          )
          drawLine(
            color = primaryColor.copy(alpha = 0.45f),
            start = Offset(plotLeft, selY),
            end = Offset(plotRight, selY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = guideDash,
          )
          drawCircle(color = primaryColor, radius = 4.dp.toPx(), center = Offset(selX, selY))
          drawCircle(color = surfaceColor, radius = 1.8.dp.toPx(), center = Offset(selX, selY))
        }
      }

      // 2i. Live price line
      val lastClose = displayCandles.last().close
      val liveY = priceToY(lastClose)
      drawLine(
        color = primaryColor.copy(alpha = 0.55f),
        start = Offset(plotLeft, liveY),
        end = Offset(plotRight, liveY),
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)),
      )
    }

    // 3. Right-axis live price pill
    val lastClose = displayCandles.last().close
    drawRightAxisPill(
      priceText = snapshot.instrument.formatPrice(lastClose),
      y = priceToY(lastClose).coerceIn(plotTop + 9.dp.toPx(), plotBottom - 9.dp.toPx()),
      plotRight = plotRight,
      rightAxisWidth = rightAxisWidth,
      bgColor = primaryColor,
      fgColor = Color.White,
      textMeasurer = textMeasurer,
    )

    // 4. Right-axis Breakout Level pills (Entry / SL / TP 1:1) when confirmed
    val bo = snapshot.breakout
    if (bo.direction != 0 && bo.stopLoss != null && bo.takeProfit1To1 != null) {
      drawRightAxisPill(
        priceText = "TP ${snapshot.instrument.formatPrice(bo.takeProfit1To1)}",
        y = priceToY(bo.takeProfit1To1).coerceIn(plotTop + 9.dp.toPx(), plotBottom - 9.dp.toPx()),
        plotRight = plotRight,
        rightAxisWidth = rightAxisWidth,
        bgColor = tradingColors.profit.copy(alpha = 0.92f),
        fgColor = Color.White,
        textMeasurer = textMeasurer,
        compact = true,
      )
      drawRightAxisPill(
        priceText = "SL ${snapshot.instrument.formatPrice(bo.stopLoss)}",
        y = priceToY(bo.stopLoss).coerceIn(plotTop + 9.dp.toPx(), plotBottom - 9.dp.toPx()),
        plotRight = plotRight,
        rightAxisWidth = rightAxisWidth,
        bgColor = tradingColors.loss.copy(alpha = 0.92f),
        fgColor = Color.White,
        textMeasurer = textMeasurer,
        compact = true,
      )
    }

    // 5. Bottom X-axis ticks formatted strictly in Costa Rica time (HH:mm)
    val tickCount = 4
    val visibleCandleSpan = max(lastCandleIdx - firstCandleIdx, 1)
    for (t in 0..tickCount) {
      val idx = (firstCandleIdx + (visibleCandleSpan * t) / tickCount).coerceIn(0, displayCandles.lastIndex)
      val x = slotToX(idx + 0.5f)
      if (x < plotLeft + 10.dp.toPx() || x > plotRight - 10.dp.toPx()) continue
      val label = OrbSessionResolver.formatCostaRicaTime(displayCandles[idx].timeEpochSec * 1000L, "HH:mm")
      val measured = textMeasurer.measure(label, axisLabelStyle)
      drawText(
        textLayoutResult = measured,
        topLeft =
          Offset(
            x = (x - measured.size.width / 2f).coerceIn(plotLeft, plotRight - measured.size.width),
            y = plotBottom + 5.dp.toPx(),
          ),
      )
    }
  }
}

private fun DrawScope.drawRightAxisPill(
  priceText: String,
  y: Float,
  plotRight: Float,
  rightAxisWidth: Float,
  bgColor: Color,
  fgColor: Color,
  textMeasurer: TextMeasurer,
  compact: Boolean = false,
) {
  val style =
    TextStyle(
      fontFamily = JetBrainsMonoFamily,
      fontSize = if (compact) 8.5.sp else 9.5.sp,
      fontWeight = FontWeight.Bold,
      color = fgColor,
    )
  val measured = textMeasurer.measure(priceText, style)
  val padH = 4.dp.toPx()
  val padV = 2.dp.toPx()
  val w = min(measured.size.width + padH * 2f, rightAxisWidth - 4.dp.toPx())
  val h = measured.size.height + padV * 2f
  drawRoundRect(
    color = bgColor,
    topLeft = Offset(plotRight + 2.dp.toPx(), y - h / 2f),
    size = Size(w, h),
    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx()),
  )
  drawText(
    textLayoutResult = measured,
    topLeft = Offset(plotRight + 2.dp.toPx() + padH, y - measured.size.height / 2f),
  )
}
