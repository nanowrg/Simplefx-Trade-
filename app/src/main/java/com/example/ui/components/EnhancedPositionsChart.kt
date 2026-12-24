package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CandleBar
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.Instrument
import com.example.domain.model.LivePositionMetrics
import com.example.domain.model.OrderSide
import com.example.domain.model.QuoteTick
import com.example.domain.model.StopProtectionStatus
import com.example.domain.model.TradeCalculator
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoNumericStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ChartDisplayMode {
  CANDLES,
  LINE,
}

@Composable
fun EnhancedOpenPositionsChartCard(
  activeSymbol: String?,
  openSymbols: List<String>,
  allMetrics: List<LivePositionMetrics>,
  chartPositions: List<LivePositionMetrics>,
  instrument: Instrument?,
  liveQuote: QuoteTick?,
  candles: List<CandleBar>,
  selectedTimeframe: ChartTimeframe,
  isLoadingChart: Boolean,
  chartError: String?,
  currencySymbol: String,
  onSelectSymbol: (String) -> Unit,
  onSelectTimeframe: (ChartTimeframe) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  var displayMode by remember { mutableStateOf(ChartDisplayMode.CANDLES) }
  var visibleCount by remember(activeSymbol, selectedTimeframe) { mutableIntStateOf(42) }
  var panOffsetBars by remember(activeSymbol, selectedTimeframe) { mutableFloatStateOf(0f) }
  var fitAllLevels by remember(activeSymbol, selectedTimeframe) { mutableStateOf(false) }
  var crosshairIndex by remember(activeSymbol, selectedTimeframe) { mutableStateOf<Int?>(null) }

  val allCandles =
    remember(candles, liveQuote?.bid) {
      val base = candles.takeLast(120).toMutableList()
      val tickPrice = liveQuote?.bid
      if (base.isNotEmpty() && tickPrice != null && tickPrice > 0.0) {
        val last = base.last()
        base[base.lastIndex] =
          last.copy(
            high = max(last.high, tickPrice),
            low = min(last.low, tickPrice),
            close = tickPrice,
          )
      }
      base
    }

  val safeVisible = visibleCount.coerceIn(16, max(16, min(100, allCandles.size.coerceAtLeast(16))))
  val maxPan = (allCandles.size - safeVisible).coerceAtLeast(0).toFloat()
  val clampedPan = panOffsetBars.coerceIn(0f, maxPan)
  val endExclusive = (allCandles.size - clampedPan.roundToInt()).coerceIn(0, allCandles.size)
  val startInclusive = (endExclusive - safeVisible).coerceAtLeast(0)
  val displayCandles =
    remember(allCandles, startInclusive, endExclusive) {
      if (allCandles.isEmpty()) emptyList() else allCandles.subList(startInclusive, endExclusive)
    }

  val inspectedCandle =
    crosshairIndex?.let { idx -> displayCandles.getOrNull(idx) }

  val isZoomedOrPanned = clampedPan > 0.5f || fitAllLevels || visibleCount != 42

  val timeFormat =
    remember(selectedTimeframe) {
      val pattern = if (selectedTimeframe == ChartTimeframe.H1) "dd/MM HH:mm" else "HH:mm"
      SimpleDateFormat(pattern, Locale.US)
    }

  fun fmtPrice(price: Double): String =
    instrument?.formatPrice(price) ?: String.format(Locale.US, "%.4f", price)

  // Compute out-of-range bracket pills cleanly so trader never loses sight of far SL/TP
  val outOfRangeBadges =
    remember(displayCandles, chartPositions, liveQuote?.bid, fitAllLevels) {
      if (fitAllLevels) return@remember emptyList<Triple<String, Color, Boolean>>()
      val anchors = mutableListOf<Double>()
      displayCandles.forEach {
        anchors.add(it.high)
        anchors.add(it.low)
      }
      liveQuote?.bid?.takeIf { it > 0.0 }?.let { anchors.add(it) }
      chartPositions.forEach { m ->
        if (m.position.openPrice > 0.0) anchors.add(m.position.openPrice)
        if (m.livePrice > 0.0) anchors.add(m.livePrice)
      }
      if (anchors.isEmpty()) return@remember emptyList()
      var minP = anchors.min()
      var maxP = anchors.max()
      val baseSpan = (maxP - minP).coerceAtLeast(maxP * 0.0008)
      chartPositions.forEach { m ->
        val sl = m.position.stopLoss
        val tp = m.position.takeProfit
        if (sl > 0.0 && abs(sl - minP) <= baseSpan * 2.5 && abs(maxP - sl) <= baseSpan * 2.5) {
          minP = min(minP, sl)
          maxP = max(maxP, sl)
        }
        if (tp > 0.0 && abs(tp - minP) <= baseSpan * 2.5 && abs(maxP - tp) <= baseSpan * 2.5) {
          minP = min(minP, tp)
          maxP = max(maxP, tp)
        }
      }
      val finalSpan = (maxP - minP).coerceAtLeast(maxP * 0.0008)
      val pMin = minP - finalSpan * 0.14
      val pMax = maxP + finalSpan * 0.14

      buildList {
        chartPositions.forEach { m ->
          val pos = m.position
          if (pos.takeProfit > 0.0 && pos.takeProfit !in pMin..pMax) {
            val arrow = if (pos.takeProfit > pMax) "↑" else "↓"
            val money =
              m.tpPnlAtTarget?.let {
                " ${TradeCalculator.formatCurrencySigned(it, it >= 0.0, currencySymbol)}"
              }.orEmpty()
            add(Triple("$arrow TP ${fmtPrice(pos.takeProfit)}$money", tradingColors.profit, pos.takeProfit > pMax))
          }
          if (pos.stopLoss > 0.0 && pos.stopLoss !in pMin..pMax) {
            val arrow = if (pos.stopLoss > pMax) "↑" else "↓"
            val isProt = m.stopProtection.isProtected
            val tag =
              when (m.stopProtection.status) {
                StopProtectionStatus.STOP_PROFIT -> "SP"
                StopProtectionStatus.BREAK_EVEN -> "BE"
                StopProtectionStatus.NONE -> "SL"
              }
            val color = if (isProt) tradingColors.profit else tradingColors.loss
            val money =
              m.slPnlAtStop?.let {
                " ${TradeCalculator.formatCurrencySigned(it, it >= 0.0, currencySymbol)}"
              }.orEmpty()
            add(Triple("$arrow $tag ${fmtPrice(pos.stopLoss)}$money", color, pos.stopLoss > pMax))
          }
        }
      }.take(2)
    }

  val isLightChart = isCurrentThemeLight()
  val symbolNetPnl = remember(chartPositions) { chartPositions.sumOf { it.netPnl } }
  val chartAccent =
    when {
      chartPositions.isEmpty() -> MaterialTheme.colorScheme.primary
      symbolNetPnl >= 0.0 -> tradingColors.profit
      else -> tradingColors.loss
    }
  Surface(
    shape = RoundedCornerShape(30.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        width = 1.2.dp,
        brush = bentoBorderGradient(tradingColors.subtleBorder, chartAccent, accentAlpha = 0.60f, isLight = isLightChart),
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .liquidGlassCard(
          shape = RoundedCornerShape(30.dp),
          surface = MaterialTheme.colorScheme.surface,
          accent = chartAccent,
          isLight = isLightChart,
          topAlpha = 0.20f,
          midAlpha = 0.07f,
        )
        .testTag("open_positions_chart_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Header: symbol + live price (or crosshair OHLC readout) + chart mode toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = activeSymbol ?: "Gráfico",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (inspectedCandle != null) {
            val ts =
              if (inspectedCandle.timeEpochSec > 0L) {
                timeFormat.format(Date(inspectedCandle.timeEpochSec * 1000L)) + " • "
              } else {
                ""
              }
            Text(
              text = "${ts}C ${fmtPrice(inspectedCandle.close)} (H ${fmtPrice(inspectedCandle.high)} L ${fmtPrice(inspectedCandle.low)})",
              style = MonoNumericStyle.copy(fontSize = 10.sp),
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          } else {
            val livePrice = liveQuote?.bid ?: chartPositions.firstOrNull()?.livePrice
            val priceLabel = if (livePrice != null) fmtPrice(livePrice) else "—"
            Text(
              text = "Precio actual: $priceLabel",
              style = MonoNumericStyle.copy(fontSize = 12.sp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (isZoomedOrPanned || outOfRangeBadges.isNotEmpty()) {
            Surface(
              shape = CircleShape,
              color =
                if (fitAllLevels) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
              border =
                if (fitAllLevels) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .clickable {
                    if (outOfRangeBadges.isNotEmpty() && !fitAllLevels) {
                      fitAllLevels = true
                    } else {
                      fitAllLevels = false
                      visibleCount = 42
                      panOffsetBars = 0f
                      crosshairIndex = null
                    }
                  }
                  .testTag("chart_fit_levels_button"),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(7.dp)) {
                Icon(
                  imageVector = Icons.Rounded.CenterFocusStrong,
                  contentDescription = "Encuadrar niveles",
                  tint =
                    if (fitAllLevels) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }

          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable {
                  displayMode =
                    if (displayMode == ChartDisplayMode.CANDLES) ChartDisplayMode.LINE
                    else ChartDisplayMode.CANDLES
                }
                .testTag("chart_mode_toggle_button"),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(7.dp)) {
              Icon(
                imageVector =
                  if (displayMode == ChartDisplayMode.CANDLES) Icons.AutoMirrored.Rounded.ShowChart
                  else Icons.Rounded.CandlestickChart,
                contentDescription = "Alternar velas o línea",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      // Timeframe strip + optional multi-symbol selector
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          ChartTimeframe.entries.forEach { tf ->
            val selected = tf == selectedTimeframe
            Surface(
              shape = CircleShape,
              color =
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              border =
                if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                else null,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .clickable { onSelectTimeframe(tf) }
                  .testTag("chart_tf_${tf.label}"),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Text(
                  text = tf.label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        val protectedInChart = chartPositions.count { it.stopProtection.isProtected }
        if (protectedInChart > 0) {
          val lockedSum = chartPositions.sumOf { it.stopProtection.lockedPnl }
          val anySp =
            chartPositions.any { it.stopProtection.status == StopProtectionStatus.STOP_PROFIT }
          Surface(
            shape = CircleShape,
            color = tradingColors.profitContainer.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, tradingColors.profit.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = tradingColors.profit,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text =
                  if (anySp) {
                    "SP ${TradeCalculator.formatCurrencySigned(lockedSum, true, currencySymbol)}"
                  } else {
                    "BE"
                  },
                style = MonoNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = tradingColors.onProfitContainer,
              )
            }
          }
        }
      }

      if (openSymbols.size > 1) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          openSymbols.forEach { sym ->
            val symPositions = allMetrics.filter { it.position.symbol == sym }
            val symNet = symPositions.sumOf { it.netPnl }
            val anyProt = symPositions.any { it.stopProtection.isProtected }
            val selected = sym == activeSymbol
            val dotColor = if (symNet >= 0.0) tradingColors.profit else tradingColors.loss

            FilterChip(
              selected = selected,
              onClick = { onSelectSymbol(sym) },
              leadingIcon = {
                if (anyProt) {
                  Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = tradingColors.profit,
                    modifier = Modifier.size(14.dp),
                  )
                } else {
                  Box(modifier = Modifier.size(8.dp).background(dotColor, CircleShape))
                }
              },
              label = {
                val countLabel = if (symPositions.size > 1) " (${symPositions.size})" else ""
                Text(
                  text = "$sym$countLabel",
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
              },
              shape = CircleShape,
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                  labelColor = MaterialTheme.colorScheme.onSurface,
                  selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                  selectedLabelColor = MaterialTheme.colorScheme.primary,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = tradingColors.subtleBorder.copy(alpha = 0.45f),
                  selectedBorderColor = MaterialTheme.colorScheme.primary,
                ),
              modifier = Modifier.testTag("chart_symbol_chip_$sym"),
            )
          }
        }
      }

      // Out-of-range bracket notice pills (clickable to fit all levels)
      if (outOfRangeBadges.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          outOfRangeBadges.forEach { (label, color, _) ->
            Surface(
              shape = CircleShape,
              color = color.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
              modifier =
                Modifier.clip(CircleShape).clickable { fitAllLevels = true },
            ) {
              Text(
                text = label,
                style = MonoNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = color,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      // Interactive Chart Canvas: pinch-zoom, horizontal pan, tap/long-press crosshair
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(232.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.26f))
            .pointerInput(allCandles.size, displayCandles.size) {
              detectTapGestures(
                onTap = { offset ->
                  val axisWidth = 74.dp.toPx()
                  val chartW = (size.width - axisWidth).coerceAtLeast(40f)
                  if (displayCandles.isEmpty() || offset.x > chartW) {
                    crosshairIndex = null
                  } else {
                    val slotCount = max(displayCandles.size, 16)
                    val startSlot = slotCount - displayCandles.size
                    val slotW = chartW / slotCount.toFloat()
                    val idx = ((offset.x / slotW) - startSlot).toInt()
                    crosshairIndex =
                      if (idx in displayCandles.indices && crosshairIndex != idx) idx else null
                  }
                },
                onDoubleTap = {
                  fitAllLevels = false
                  visibleCount = 42
                  panOffsetBars = 0f
                  crosshairIndex = null
                },
              )
            }
            .pointerInput(allCandles.size) {
              awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                  val event = awaitPointerEvent()
                  val pressed = event.changes.count { it.pressed }
                  if (pressed >= 2) {
                    val zoom = event.calculateZoom()
                    if (zoom != 1f && allCandles.isNotEmpty()) {
                      val next = (visibleCount / zoom).roundToInt().coerceIn(16, max(16, min(100, allCandles.size)))
                      visibleCount = next
                      event.changes.forEach { it.consume() }
                    }
                  } else if (pressed == 1 && allCandles.size > safeVisible) {
                    val dragX = event.changes.first().positionChange().x
                    if (abs(dragX) > 2f) {
                      val axisWidth = 74.dp.toPx()
                      val chartW = (size.width - axisWidth).coerceAtLeast(40f)
                      val barsPerPx = safeVisible.toFloat() / chartW
                      panOffsetBars = (panOffsetBars + dragX * barsPerPx).coerceIn(0f, maxPan)
                      crosshairIndex = null
                      event.changes.first().consume()
                    }
                  }
                } while (event.changes.any { it.pressed })
              }
            },
        contentAlignment = Alignment.Center,
      ) {
        when {
          isLoadingChart && allCandles.isEmpty() -> {
            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
          }
          displayCandles.isEmpty() && chartPositions.isEmpty() -> {
            Text(
              text = chartError ?: "Sin datos de gráfico",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          else -> {
            EnhancedChartCanvas(
              candles = displayCandles,
              positions = chartPositions,
              instrument = instrument,
              liveQuote = liveQuote,
              displayMode = displayMode,
              fitAllLevels = fitAllLevels,
              crosshairIndex = crosshairIndex,
              currencySymbol = currencySymbol,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }

      // Position summary pills under chart (with Stop Profit badge)
      if (chartPositions.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          chartPositions.forEach { metrics ->
            val pos = metrics.position
            val isBuy = pos.side == OrderSide.BUY
            val sideColor = if (isBuy) tradingColors.profit else tradingColors.loss
            val pnlColor = if (metrics.netPnl >= 0.0) tradingColors.profit else tradingColors.loss
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(modifier = Modifier.size(7.dp).background(sideColor, CircleShape))
                Text(
                  text =
                    "${if (isBuy) "BUY" else "SELL"} ${String.format(Locale.US, "%.2f", pos.volume)} @ ${fmtPrice(pos.openPrice)}",
                  style = MonoNumericStyle.copy(fontSize = 11.sp),
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (metrics.stopProtection.isProtected) {
                  Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Protegida",
                    tint = tradingColors.profit,
                    modifier = Modifier.size(12.dp),
                  )
                }
                Text(
                  text =
                    TradeCalculator.formatCurrencySigned(
                      metrics.netPnl,
                      isPositive = metrics.netPnl >= 0.0,
                      symbol = currencySymbol,
                    ),
                  style = MonoNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                  color = pnlColor,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EnhancedChartCanvas(
  candles: List<CandleBar>,
  positions: List<LivePositionMetrics>,
  instrument: Instrument?,
  liveQuote: QuoteTick?,
  displayMode: ChartDisplayMode,
  fitAllLevels: Boolean,
  crosshairIndex: Int?,
  currencySymbol: String,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val surfaceColor = MaterialTheme.colorScheme.surface
  val onSurfaceColor = MaterialTheme.colorScheme.onSurface
  val mutedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
  val gridColor = tradingColors.subtleBorder.copy(alpha = 0.25f)
  val profitColor = tradingColors.profit
  val lossColor = tradingColors.loss
  val textMeasurer = rememberTextMeasurer()

  val labelStyle = MonoNumericStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)

  Canvas(modifier = modifier.padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)) {
    val axisWidth = 74.dp.toPx()
    val chartWidth = (size.width - axisWidth).coerceAtLeast(40f)
    val chartHeight = size.height.coerceAtLeast(40f)

    // Subtle theme-matched background gradient
    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(primaryColor.copy(alpha = 0.055f), Color.Transparent)
        ),
      size = Size(chartWidth, chartHeight),
    )

    val anchorPrices = mutableListOf<Double>()
    candles.forEach {
      anchorPrices.add(it.high)
      anchorPrices.add(it.low)
    }
    liveQuote?.bid?.takeIf { it > 0.0 }?.let { anchorPrices.add(it) }
    positions.forEach { m ->
      if (m.position.openPrice > 0.0) anchorPrices.add(m.position.openPrice)
      if (m.livePrice > 0.0) anchorPrices.add(m.livePrice)
      if (fitAllLevels) {
        if (m.position.stopLoss > 0.0) anchorPrices.add(m.position.stopLoss)
        if (m.position.takeProfit > 0.0) anchorPrices.add(m.position.takeProfit)
      }
    }
    if (anchorPrices.isEmpty()) return@Canvas

    var minPrice = anchorPrices.min()
    var maxPrice = anchorPrices.max()
    val baseSpan = (maxPrice - minPrice).coerceAtLeast(maxPrice * 0.0008)

    if (!fitAllLevels) {
      positions.forEach { m ->
        val sl = m.position.stopLoss
        val tp = m.position.takeProfit
        if (sl > 0.0 && abs(sl - minPrice) <= baseSpan * 2.5 && abs(maxPrice - sl) <= baseSpan * 2.5) {
          minPrice = min(minPrice, sl)
          maxPrice = max(maxPrice, sl)
        }
        if (tp > 0.0 && abs(tp - minPrice) <= baseSpan * 2.5 && abs(maxPrice - tp) <= baseSpan * 2.5) {
          minPrice = min(minPrice, tp)
          maxPrice = max(maxPrice, tp)
        }
      }
    }

    val finalSpan = (maxPrice - minPrice).coerceAtLeast(maxPrice * 0.0008)
    val paddedMin = minPrice - finalSpan * 0.14
    val paddedMax = maxPrice + finalSpan * 0.14
    val totalSpan = (paddedMax - paddedMin).coerceAtLeast(1e-8)

    fun priceToY(price: Double): Float {
      val norm = ((price - paddedMin) / totalSpan).toFloat().coerceIn(0f, 1f)
      return chartHeight - (norm * chartHeight)
    }

    fun formatAxisPrice(price: Double): String =
      instrument?.formatPrice(price) ?: String.format(Locale.US, "%.2f", price)

    // Horizontal grid lines & Y-axis labels
    val gridSteps = 4
    for (step in 0..gridSteps) {
      val frac = step.toFloat() / gridSteps.toFloat()
      val y = chartHeight * frac
      val levelPrice = paddedMax - (totalSpan * frac)
      drawLine(
        color = gridColor,
        start = Offset(0f, y),
        end = Offset(chartWidth, y),
        strokeWidth = 1.dp.toPx(),
      )
      val measured =
        textMeasurer.measure(
          text = formatAxisPrice(levelPrice),
          style = labelStyle.copy(color = mutedTextColor),
        )
      drawText(
        textLayoutResult = measured,
        topLeft =
          Offset(
            x = chartWidth + 6.dp.toPx(),
            y = (y - measured.size.height / 2f).coerceIn(0f, chartHeight - measured.size.height),
          ),
      )
    }

    // Soft pastel risk / reward & Stop Profit protected zone shading
    positions.forEach { metrics ->
      val pos = metrics.position
      if (pos.openPrice > 0.0 && pos.openPrice in paddedMin..paddedMax) {
        val entryY = priceToY(pos.openPrice)

        // TP reward zone
        if (pos.takeProfit > 0.0 && pos.takeProfit in paddedMin..paddedMax) {
          val tpY = priceToY(pos.takeProfit)
          val topY = min(entryY, tpY)
          val h = abs(tpY - entryY)
          drawRect(
            color = profitColor.copy(alpha = 0.08f),
            topLeft = Offset(0f, topY),
            size = Size(chartWidth, h),
          )
        }

        // SL zone: green locked-profit tint if in Stop Profit, soft red if at risk
        if (pos.stopLoss > 0.0 && pos.stopLoss in paddedMin..paddedMax) {
          val slY = priceToY(pos.stopLoss)
          val topY = min(entryY, slY)
          val h = abs(slY - entryY)
          val zoneColor =
            if (metrics.stopProtection.status == StopProtectionStatus.STOP_PROFIT) {
              profitColor.copy(alpha = 0.16f)
            } else if (metrics.stopProtection.status == StopProtectionStatus.BREAK_EVEN) {
              primaryColor.copy(alpha = 0.12f)
            } else {
              lossColor.copy(alpha = 0.09f)
            }
          drawRect(
            color = zoneColor,
            topLeft = Offset(0f, topY),
            size = Size(chartWidth, h),
          )
        }
      }
    }

    // Draw candles or smooth minimalist line
    val slotCount = max(candles.size, 16)
    val slotWidth = chartWidth / slotCount.toFloat()
    val startSlot = slotCount - candles.size

    if (candles.isNotEmpty()) {
      if (displayMode == ChartDisplayMode.CANDLES) {
        val candleBodyWidth = (slotWidth * 0.62f).coerceIn(2.5f, 13.dp.toPx())
        candles.forEachIndexed { idx, bar ->
          val centerX = (startSlot + idx + 0.5f) * slotWidth
          val isBullish = bar.close >= bar.open
          val candleColor = if (isBullish) profitColor else lossColor

          drawLine(
            color = candleColor.copy(alpha = 0.85f),
            start = Offset(centerX, priceToY(bar.high)),
            end = Offset(centerX, priceToY(bar.low)),
            strokeWidth = 1.3.dp.toPx(),
          )

          val yOpen = priceToY(bar.open)
          val yClose = priceToY(bar.close)
          val bodyTop = min(yOpen, yClose)
          val bodyHeight = max(abs(yClose - yOpen), 1.8.dp.toPx())
          drawRoundRect(
            color = candleColor,
            topLeft = Offset(centerX - candleBodyWidth / 2f, bodyTop),
            size = Size(candleBodyWidth, bodyHeight),
            cornerRadius = CornerRadius(1.8.dp.toPx(), 1.8.dp.toPx()),
          )
        }
      } else {
        val linePath = Path()
        val fillPath = Path()
        val points =
          candles.mapIndexed { idx, bar ->
            Offset(
              x = (startSlot + idx + 0.5f) * slotWidth,
              y = priceToY(bar.close),
            )
          }
        points.forEachIndexed { idx, pt ->
          if (idx == 0) {
            linePath.moveTo(pt.x, pt.y)
            fillPath.moveTo(pt.x, chartHeight)
            fillPath.lineTo(pt.x, pt.y)
          } else {
            val prev = points[idx - 1]
            val midX = (prev.x + pt.x) / 2f
            linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
            fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
          }
        }
        fillPath.lineTo(points.last().x, chartHeight)
        fillPath.close()

        val lineColor =
          if (candles.last().close >= candles.first().close) profitColor else lossColor
        drawPath(
          path = fillPath,
          brush =
            Brush.verticalGradient(
              colors = listOf(lineColor.copy(alpha = 0.34f), lineColor.copy(alpha = 0.04f), Color.Transparent),
              startY = 0f,
              endY = chartHeight,
            ),
        )
        drawPath(
          path = linePath,
          color = lineColor.copy(alpha = 0.32f),
          style =
            Stroke(
              width = 6.dp.toPx(),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            ),
        )
        drawPath(
          path = linePath,
          color = lineColor,
          style =
            Stroke(
              width = 2.3.dp.toPx(),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            ),
        )
      }
    }

    fun drawRightBadge(y: Float, label: String, bgColor: Color, textColor: Color) {
      val measured = textMeasurer.measure(label, style = labelStyle.copy(color = textColor))
      val padH = 5.dp.toPx()
      val padV = 2.dp.toPx()
      val boxW = min(measured.size.width + padH * 2, axisWidth - 2.dp.toPx())
      val boxH = measured.size.height + padV * 2
      val clampedY = (y - boxH / 2f).coerceIn(0f, (chartHeight - boxH).coerceAtLeast(0f))
      drawRoundRect(
        color = bgColor,
        topLeft = Offset(chartWidth + 3.dp.toPx(), clampedY),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
      )
      drawText(
        textLayoutResult = measured,
        topLeft = Offset(chartWidth + 3.dp.toPx() + padH, clampedY + padV),
      )
    }

    fun drawLeftLineTag(y: Float, label: String, bgColor: Color, textColor: Color) {
      val measured = textMeasurer.measure(label, style = labelStyle.copy(color = textColor))
      val padH = 6.dp.toPx()
      val padV = 2.dp.toPx()
      val boxH = measured.size.height + padV * 2
      val clampedY = (y - boxH / 2f).coerceIn(0f, (chartHeight - boxH).coerceAtLeast(0f))
      drawRoundRect(
        color = bgColor,
        topLeft = Offset(4.dp.toPx(), clampedY),
        size = Size(measured.size.width + padH * 2, boxH),
        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
      )
      drawText(
        textLayoutResult = measured,
        topLeft = Offset(4.dp.toPx() + padH, clampedY + padV),
      )
    }

    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

    // Overlay Entry / SL (or SP/BE!) / TP with money amounts
    positions.forEach { metrics ->
      val pos = metrics.position
      val entryColor = if (pos.side == OrderSide.BUY) primaryColor else secondaryColor

      if (pos.stopLoss > 0.0 && pos.stopLoss in paddedMin..paddedMax) {
        val slY = priceToY(pos.stopLoss)
        val status = metrics.stopProtection.status
        val slColor =
          when (status) {
            StopProtectionStatus.STOP_PROFIT -> profitColor
            StopProtectionStatus.BREAK_EVEN -> primaryColor
            StopProtectionStatus.NONE -> lossColor
          }
        val badgeText =
          when (status) {
            StopProtectionStatus.STOP_PROFIT -> "SP"
            StopProtectionStatus.BREAK_EVEN -> "BE"
            StopProtectionStatus.NONE -> "SL"
          }
        drawLine(
          color = slColor.copy(alpha = 0.92f),
          start = Offset(0f, slY),
          end = Offset(chartWidth, slY),
          strokeWidth =
            if (status != StopProtectionStatus.NONE) 1.7.dp.toPx() else 1.2.dp.toPx(),
          pathEffect = if (status == StopProtectionStatus.STOP_PROFIT) null else dashEffect,
        )
        drawRightBadge(slY, badgeText, slColor, surfaceColor)

        val slMoneyText =
          when (status) {
            StopProtectionStatus.BREAK_EVEN -> "BE ${currencySymbol}0.00"
            StopProtectionStatus.STOP_PROFIT ->
              "SP ${TradeCalculator.formatCurrencySigned(metrics.stopProtection.lockedPnl, true, currencySymbol)}"
            StopProtectionStatus.NONE ->
              metrics.slPnlAtStop?.let {
                "SL ${TradeCalculator.formatCurrencySigned(it, it >= 0.0, currencySymbol)}"
              }
          }
        if (!slMoneyText.isNullOrBlank()) {
          drawLeftLineTag(slY, slMoneyText, slColor.copy(alpha = 0.92f), surfaceColor)
        }
      }

      if (pos.takeProfit > 0.0 && pos.takeProfit in paddedMin..paddedMax) {
        val tpY = priceToY(pos.takeProfit)
        drawLine(
          color = profitColor.copy(alpha = 0.85f),
          start = Offset(0f, tpY),
          end = Offset(chartWidth, tpY),
          strokeWidth = 1.3.dp.toPx(),
          pathEffect = dashEffect,
        )
        drawRightBadge(tpY, "TP", profitColor, surfaceColor)

        metrics.tpPnlAtTarget?.let { tpMoney ->
          drawLeftLineTag(
            tpY,
            "TP ${TradeCalculator.formatCurrencySigned(tpMoney, tpMoney >= 0.0, currencySymbol)}",
            profitColor.copy(alpha = 0.92f),
            surfaceColor,
          )
        }
      }

      if (pos.openPrice > 0.0 && pos.openPrice in paddedMin..paddedMax) {
        val entryY = priceToY(pos.openPrice)
        drawLine(
          color = entryColor,
          start = Offset(0f, entryY),
          end = Offset(chartWidth, entryY),
          strokeWidth = 1.6.dp.toPx(),
          pathEffect = dashEffect,
        )
        val tag = "${if (pos.side == OrderSide.BUY) "B" else "S"} ${String.format(Locale.US, "%.2f", pos.volume)}"
        drawLeftLineTag(entryY, tag, entryColor, surfaceColor)
      }
    }

    // Live market price line
    val currentPrice = liveQuote?.bid ?: positions.firstOrNull()?.livePrice
    if (currentPrice != null && currentPrice > 0.0 && currentPrice in paddedMin..paddedMax) {
      val liveY = priceToY(currentPrice)
      drawLine(
        color = onSurfaceColor.copy(alpha = 0.65f),
        start = Offset(0f, liveY),
        end = Offset(chartWidth, liveY),
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f),
      )
      drawRightBadge(liveY, formatAxisPrice(currentPrice), onSurfaceColor, surfaceColor)
    }

    // Interactive Crosshair
    if (crosshairIndex != null && crosshairIndex in candles.indices) {
      val bar = candles[crosshairIndex]
      val cx = (startSlot + crosshairIndex + 0.5f) * slotWidth
      val cy = priceToY(bar.close)
      val crossEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
      drawLine(
        color = primaryColor.copy(alpha = 0.7f),
        start = Offset(cx, 0f),
        end = Offset(cx, chartHeight),
        strokeWidth = 1.dp.toPx(),
        pathEffect = crossEffect,
      )
      drawLine(
        color = primaryColor.copy(alpha = 0.7f),
        start = Offset(0f, cy),
        end = Offset(chartWidth, cy),
        strokeWidth = 1.dp.toPx(),
        pathEffect = crossEffect,
      )
      drawCircle(color = primaryColor.copy(alpha = 0.25f), radius = 6.dp.toPx(), center = Offset(cx, cy))
      drawCircle(color = primaryColor, radius = 3.dp.toPx(), center = Offset(cx, cy))
      drawRightBadge(cy, formatAxisPrice(bar.close), primaryColor, surfaceColor)
    }
  }
}
