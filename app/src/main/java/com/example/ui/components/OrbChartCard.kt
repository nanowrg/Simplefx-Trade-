package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.OrbAmplitudeStatus
import com.example.domain.model.OrbChartSnapshot
import com.example.domain.model.OrbChartState
import com.example.domain.model.OrbPhase
import com.example.domain.model.OrbSessionResolver
import com.example.domain.model.QuoteTick
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoNumericStyle
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Minimalist, chart-first ORB Evo section shown strictly for the 9 supported equity indices
 * during their active 3h 30m window (1h 30m formation + 2h post-formation).
 * When a breakout is confirmed, exposes a single Copy button below the chart that copies
 * Entry Point, Stop Loss, and Take Profit (1:1) to the order form and clipboard without
 * auto-executing any order.
 */
@Composable
fun OrbChartCard(
  orbChartState: OrbChartState,
  selectedTimeframe: ChartTimeframe,
  activeQuote: QuoteTick?,
  onSelectTimeframe: (ChartTimeframe) -> Unit,
  onRefresh: () -> Unit,
  onCopyLevels: (OrbChartSnapshot) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (orbChartState is OrbChartState.Hidden) return

  val isLight = isCurrentThemeLight()
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current
  val context = LocalContext.current

  var isFullscreen by remember { mutableStateOf(false) }
  var viewport by remember { mutableStateOf(OrbViewportState()) }
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var justCopied by remember { mutableStateOf(false) }

  LaunchedEffect(orbChartState) {
    viewport = OrbViewportState()
  }

  LaunchedEffect(justCopied) {
    if (justCopied) {
      delay(2_000L)
      justCopied = false
    }
  }

  LaunchedEffect(Unit) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      delay(1_000L)
    }
  }

  val readySnapshot = (orbChartState as? OrbChartState.Ready)?.snapshot

  val accentColor =
    when (readySnapshot?.breakout?.phase) {
      OrbPhase.BREAKOUT_LONG -> tradingColors.profit
      OrbPhase.BREAKOUT_SHORT -> tradingColors.loss
      OrbPhase.NO_BREAKOUT -> OrbAmberWarning
      else -> OrbNeutralBlue
    }

  val copyBreakoutLevels: (OrbChartSnapshot) -> Unit = { snap ->
    val bo = snap.breakout
    val entry = bo.entryPrice
    val sl = bo.stopLoss
    val tp = bo.takeProfit1To1
    if (entry != null && sl != null && tp != null && bo.direction != 0) {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
      onCopyLevels(snap)
      val dir = if (bo.direction == 1) "LONG" else "SHORT"
      val text =
        "${snap.instrument.symbol} $dir | Entry: ${snap.instrument.formatPrice(entry)} | SL: ${snap.instrument.formatPrice(sl)} | TP 1:1: ${snap.instrument.formatPrice(tp)}"
      context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("ORB Levels", text))
      justCopied = true
    }
  }

  // Ultra-minimal outer container: flat neutral surface, whisper-thin border, maximum room for chart
  Surface(
    shape = RoundedCornerShape(18.dp),
    color =
      if (isLight) MaterialTheme.colorScheme.surface
      else Color(0xFF14171E),
    border =
      BorderStroke(
        width = 0.5.dp,
        color =
          if (isLight) Color.Black.copy(alpha = 0.08f)
          else Color.White.copy(alpha = 0.08f),
      ),
    modifier = modifier.fillMaxWidth().testTag("orb_chart_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      when (orbChartState) {
        is OrbChartState.Hidden -> Unit

        is OrbChartState.Loading -> {
          MinimalOrbHeader(
            title = orbChartState.indexSpec.displayName,
            phase = if (orbChartState.window.isForming) OrbPhase.FORMING else OrbPhase.WAITING_BREAKOUT,
            metaLine = "${orbChartState.window.localTimeLabel} CR · ${orbChartState.window.session.shortLabel} · ${buildShortCountdown(orbChartState.window.isForming, orbChartState.window.endMillis, orbChartState.window.expireMillis, nowMillis)}",
            accentColor = OrbNeutralBlue,
            canExpand = false,
            onExpand = {},
            onRefresh = onRefresh,
          )
          MinimalTimeframeStrip(
            selected = selectedTimeframe,
            latestEmaText = null,
            showReset = false,
            onSelect = onSelectTimeframe,
            onReset = {},
          )
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isLight) Color(0xFFF6F7FA) else Color(0xFF0E1116)),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              strokeWidth = 2.dp,
              color = OrbNeutralBlue,
            )
          }
        }

        is OrbChartState.Error -> {
          MinimalOrbHeader(
            title = orbChartState.indexSpec.displayName,
            phase = if (orbChartState.window.isForming) OrbPhase.FORMING else OrbPhase.WAITING_BREAKOUT,
            metaLine = "${orbChartState.window.localTimeLabel} CR · ${orbChartState.window.session.shortLabel}",
            accentColor = OrbAmberWarning,
            canExpand = false,
            onExpand = {},
            onRefresh = onRefresh,
          )
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = OrbAmberWarning,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = orbChartState.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        is OrbChartState.Ready -> {
          val snap = orbChartState.snapshot
          MinimalOrbHeader(
            title = snap.indexSpec.displayName,
            phase = snap.breakout.phase,
            metaLine = "${snap.window.localTimeLabel} CR (→ ${snap.window.expireLocalTimeLabel}) · ${snap.window.exchangeTzAbbr} · ${buildShortCountdown(snap.window.isForming, snap.window.endMillis, snap.window.expireMillis, nowMillis)}",
            accentColor = accentColor,
            canExpand = true,
            onExpand = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              isFullscreen = true
            },
            onRefresh = onRefresh,
          )

          // Flat inline stats row — zero nested cards or background pills
          MinimalInlineMetrics(snapshot = snap)

          // Compact timeframe tabs + inline EMA 200 1H legend
          MinimalTimeframeStrip(
            selected = selectedTimeframe,
            latestEmaText = snap.latestEma200?.let { snap.instrument.formatPrice(it) },
            showReset = viewport.zoom > 1.01f || viewport.selectedIndex != null,
            onSelect = { tf ->
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelectTimeframe(tf)
            },
            onReset = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              viewport = OrbViewportState()
            },
          )

          // Crosshair OHLC line shown only when tapping a candle
          viewport.selectedIndex?.let { idx ->
            snap.candles.getOrNull(idx)?.let { bar ->
              MinimalCrosshairLine(
                snapshot = snap,
                candleTimeSec = bar.timeEpochSec,
                open = bar.open,
                high = bar.high,
                low = bar.low,
                close = bar.close,
                ema200 = snap.ema200ByCandleIndex.getOrNull(idx),
              )
            }
          }

          // Hero candlestick canvas — extra tall & crisp
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(352.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isLight) Color(0xFFF6F7FA) else Color(0xFF0E1116))
                .testTag("orb_chart_canvas_container"),
          ) {
            OrbChartCanvas(
              snapshot = snap,
              activeQuote = activeQuote,
              viewport = viewport,
              onViewportChange = { viewport = it },
            )
          }

          // Clean Copy Levels button strictly below the chart (only when breakout gives Entry/SL/TP)
          if (snap.breakout.direction != 0 && snap.breakout.entryPrice != null && snap.breakout.stopLoss != null && snap.breakout.takeProfit1To1 != null) {
            CopyLevelsButton(
              snapshot = snap,
              accentColor = accentColor,
              justCopied = justCopied,
              onClick = { copyBreakoutLevels(snap) },
            )
          }
        }
      }
    }
  }

  if (isFullscreen && readySnapshot != null) {
    OrbFullscreenDialog(
      snapshot = readySnapshot,
      selectedTimeframe = selectedTimeframe,
      activeQuote = activeQuote,
      nowMillis = nowMillis,
      accentColor = accentColor,
      justCopied = justCopied,
      onSelectTimeframe = onSelectTimeframe,
      onRefresh = onRefresh,
      onCopyLevels = { copyBreakoutLevels(readySnapshot) },
      onDismiss = { isFullscreen = false },
    )
  }
}

@Composable
private fun MinimalOrbHeader(
  title: String,
  phase: OrbPhase,
  metaLine: String,
  accentColor: Color,
  canExpand: Boolean,
  onExpand: () -> Unit,
  onRefresh: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        LivePulseDot(
          color = accentColor,
          dotSize = 4.5.dp,
          active = phase == OrbPhase.FORMING || phase == OrbPhase.WAITING_BREAKOUT,
        )
        Text(
          text = phase.label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = accentColor,
          maxLines = 1,
        )
      }
      Text(
        text = metaLine,
        style = MonoNumericStyle.copy(fontSize = 10.5.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onRefresh,
        modifier = Modifier.testTag("orb_chart_refresh_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = "Actualizar gráfico ORB",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
      if (canExpand) {
        IconButton(
          onClick = onExpand,
          modifier = Modifier.testTag("orb_chart_fullscreen_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.OpenInFull,
            contentDescription = "Ampliar gráfico ORB",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun MinimalInlineMetrics(snapshot: OrbChartSnapshot) {
  val tradingColors = LocalTradingColors.current
  val ampColor =
    when (snapshot.amplitudeStatus) {
      OrbAmplitudeStatus.LOW, OrbAmplitudeStatus.HIGH -> OrbAmberWarning
      OrbAmplitudeStatus.VALID -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  val ampSuffix =
    when (snapshot.amplitudeStatus) {
      OrbAmplitudeStatus.LOW -> " BAJO"
      OrbAmplitudeStatus.HIGH -> " ALTO"
      OrbAmplitudeStatus.VALID -> ""
    }

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      InlineKv(label = "H", value = snapshot.instrument.formatPrice(snapshot.orbHigh), valueColor = MaterialTheme.colorScheme.onSurface)
      InlineKv(label = "L", value = snapshot.instrument.formatPrice(snapshot.orbLow), valueColor = MaterialTheme.colorScheme.onSurface)
      InlineKv(
        label = "Amp",
        value = String.format(Locale.US, "%.2f%%%s", snapshot.amplitudePct, ampSuffix),
        valueColor = ampColor,
      )
    }

    val bo = snapshot.breakout
    if (bo.direction != 0 && bo.entryPrice != null && bo.stopLoss != null && bo.takeProfit1To1 != null) {
      val entryColor = if (bo.direction == 1) tradingColors.profit else tradingColors.loss
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        InlineKv(label = "Entry", value = snapshot.instrument.formatPrice(bo.entryPrice), valueColor = entryColor)
        InlineKv(label = "SL", value = snapshot.instrument.formatPrice(bo.stopLoss), valueColor = tradingColors.loss)
        InlineKv(label = "TP", value = snapshot.instrument.formatPrice(bo.takeProfit1To1), valueColor = tradingColors.profit)
      }
    }
  }
}

@Composable
private fun InlineKv(
  label: String,
  value: String,
  valueColor: Color,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
    )
    Text(
      text = value,
      style = MonoNumericStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
      color = valueColor,
      maxLines = 1,
    )
  }
}

@Composable
private fun MinimalTimeframeStrip(
  selected: ChartTimeframe,
  latestEmaText: String?,
  showReset: Boolean,
  onSelect: (ChartTimeframe) -> Unit,
  onReset: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ChartTimeframe.entries.forEach { tf ->
          val isSel = tf == selected
          val textColor by
            animateColorAsState(
              targetValue =
                if (isSel) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
              animationSpec = spring(stiffness = Spring.StiffnessMedium),
              label = "orb_tf_fg",
            )
          val interaction = remember { MutableInteractionSource() }
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(interactionSource = interaction, indication = null) { onSelect(tf) }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("orb_tf_${tf.label}"),
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = tf.label,
                style = MonoNumericStyle.copy(fontSize = 12.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium),
                color = textColor,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Box(
                modifier =
                  Modifier.width(if (isSel) 18.dp else 0.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent)
              )
            }
          }
        }
      }

      if (showReset) {
        IconButton(
          onClick = onReset,
          modifier = Modifier.testTag("orb_chart_reset_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = "Encuadrar gráfico ORB",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    // Bare inline legend (no enclosing chip)
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(modifier = Modifier.size(width = 10.dp, height = 2.dp).clip(CircleShape).background(OrbEma200Color))
        Text(
          text = if (latestEmaText != null) "EMA 200 $latestEmaText" else "EMA 200 1H",
          style = MonoNumericStyle.copy(fontSize = 10.sp),
          color = OrbEma200Color,
        )
      }
      Text(
        text = "±0.5x / ±1x",
        style = MonoNumericStyle.copy(fontSize = 10.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f),
      )
    }
  }
}

@Composable
private fun MinimalCrosshairLine(
  snapshot: OrbChartSnapshot,
  candleTimeSec: Long,
  open: Double,
  high: Double,
  low: Double,
  close: Double,
  ema200: Double?,
) {
  val tradingColors = LocalTradingColors.current
  val timeCr = OrbSessionResolver.formatCostaRicaTime(candleTimeSec * 1000L, "HH:mm")
  val closeColor = if (close >= open) tradingColors.profit else tradingColors.loss

  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "$timeCr CR",
      style = MonoNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = "O ${snapshot.instrument.formatPrice(open)} H ${snapshot.instrument.formatPrice(high)} L ${snapshot.instrument.formatPrice(low)} C ${snapshot.instrument.formatPrice(close)}",
      style = MonoNumericStyle.copy(fontSize = 9.5.sp),
      color = closeColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (ema200 != null) {
      Text(
        text = "E ${snapshot.instrument.formatPrice(ema200)}",
        style = MonoNumericStyle.copy(fontSize = 9.5.sp),
        color = OrbEma200Color,
      )
    }
  }
}

@Composable
private fun CopyLevelsButton(
  snapshot: OrbChartSnapshot,
  accentColor: Color,
  justCopied: Boolean,
  onClick: () -> Unit,
) {
  val interaction = remember { MutableInteractionSource() }
  val isLight = isCurrentThemeLight()
  val bgColor by
    animateColorAsState(
      targetValue =
        if (justCopied) LocalTradingColors.current.profit.copy(alpha = 0.16f)
        else if (isLight) Color.Black.copy(alpha = 0.045f)
        else Color.White.copy(alpha = 0.065f),
      animationSpec = spring(stiffness = Spring.StiffnessMedium),
      label = "copy_btn_bg",
    )
  val fgColor = if (justCopied) LocalTradingColors.current.profit else MaterialTheme.colorScheme.onSurface
  val borderCol =
    if (justCopied) LocalTradingColors.current.profit.copy(alpha = 0.35f)
    else accentColor.copy(alpha = 0.25f)

  Surface(
    shape = RoundedCornerShape(13.dp),
    color = bgColor,
    border = BorderStroke(0.75.dp, borderCol),
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(min = 48.dp)
        .springPressScale(interaction, pressedScale = 0.98f)
        .clip(RoundedCornerShape(13.dp))
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .testTag("orb_copy_levels_button"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = if (justCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
        contentDescription = null,
        tint = fgColor,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text =
          if (justCopied) "Niveles copiados al formulario"
          else "Copiar Entry, SL y TP (${if (snapshot.breakout.direction == 1) "BUY" else "SELL"})",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = fgColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun OrbFullscreenDialog(
  snapshot: OrbChartSnapshot,
  selectedTimeframe: ChartTimeframe,
  activeQuote: QuoteTick?,
  nowMillis: Long,
  accentColor: Color,
  justCopied: Boolean,
  onSelectTimeframe: (ChartTimeframe) -> Unit,
  onRefresh: () -> Unit,
  onCopyLevels: () -> Unit,
  onDismiss: () -> Unit,
) {
  var fsViewport by remember(snapshot.instrument.symbol, selectedTimeframe) { mutableStateOf(OrbViewportState()) }
  val isLight = isCurrentThemeLight()

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 14.dp),
      shape = RoundedCornerShape(22.dp),
      color = if (isLight) MaterialTheme.colorScheme.surface else Color(0xFF14171E),
      border =
        BorderStroke(
          0.5.dp,
          if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.08f),
        ),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${snapshot.indexSpec.displayName} · ${snapshot.breakout.phase.label}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "${snapshot.window.localTimeLabel} CR (→ ${snapshot.window.expireLocalTimeLabel}) · ${buildShortCountdown(snapshot.window.isForming, snapshot.window.endMillis, snapshot.window.expireMillis, nowMillis)}",
              style = MonoNumericStyle.copy(fontSize = 10.5.sp),
              color = accentColor,
            )
          }
          IconButton(onClick = onRefresh) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Actualizar gráfico", modifier = Modifier.size(19.dp))
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("orb_fullscreen_close_button"),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "Cerrar vista ampliada", modifier = Modifier.size(19.dp))
          }
        }

        MinimalInlineMetrics(snapshot = snapshot)

        MinimalTimeframeStrip(
          selected = selectedTimeframe,
          latestEmaText = snapshot.latestEma200?.let { snapshot.instrument.formatPrice(it) },
          showReset = fsViewport.zoom > 1.01f || fsViewport.selectedIndex != null,
          onSelect = onSelectTimeframe,
          onReset = { fsViewport = OrbViewportState() },
        )

        fsViewport.selectedIndex?.let { idx ->
          snapshot.candles.getOrNull(idx)?.let { bar ->
            MinimalCrosshairLine(
              snapshot = snapshot,
              candleTimeSec = bar.timeEpochSec,
              open = bar.open,
              high = bar.high,
              low = bar.low,
              close = bar.close,
              ema200 = snapshot.ema200ByCandleIndex.getOrNull(idx),
            )
          }
        }

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .background(if (isLight) Color(0xFFF6F7FA) else Color(0xFF0E1116)),
        ) {
          OrbChartCanvas(
            snapshot = snapshot,
            activeQuote = activeQuote,
            viewport = fsViewport,
            onViewportChange = { fsViewport = it },
          )
        }

        if (snapshot.breakout.direction != 0 && snapshot.breakout.entryPrice != null && snapshot.breakout.stopLoss != null && snapshot.breakout.takeProfit1To1 != null) {
          CopyLevelsButton(
            snapshot = snapshot,
            accentColor = accentColor,
            justCopied = justCopied,
            onClick = onCopyLevels,
          )
        }
      }
    }
  }
}

private fun buildShortCountdown(
  isForming: Boolean,
  endMillis: Long,
  expireMillis: Long,
  nowMillis: Long,
): String {
  return if (isForming) {
    OrbSessionResolver.formatCountdown(endMillis - nowMillis)
  } else {
    val rem = expireMillis - nowMillis
    if (rem > 0L) OrbSessionResolver.formatCountdown(rem) else "Cerrada"
  }
}
