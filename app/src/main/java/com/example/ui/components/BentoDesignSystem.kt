package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.OrderSide
import com.example.ui.theme.LocalTradingColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Returns true when the current MaterialTheme background is light.
 * Automatically adapts Liquid Glass specular highlights to Android Material You Dynamic Colors.
 */
@Composable
fun isCurrentThemeLight(): Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f

/**
 * Builds a luminous translucent gradient for futuristic iOS / visionOS Liquid Glass cards.
 * Lower opacity lets the living animated aurora backdrop refract richly through each pane.
 */
fun bentoCardGradient(
  surface: Color,
  accent: Color,
  topAlpha: Float = 0.22f,
  midAlpha: Float = 0.08f,
  endColor: Color = surface,
  glassOpacity: Float = 0.68f,
): Brush =
  Brush.linearGradient(
    colorStops =
      arrayOf(
        0.0f to lerp(surface, accent, topAlpha).copy(alpha = (glassOpacity + 0.14f).coerceAtMost(0.92f)),
        0.46f to lerp(surface, accent, midAlpha).copy(alpha = glassOpacity),
        1.0f to lerp(endColor, accent, midAlpha * 0.45f).copy(alpha = (glassOpacity - 0.10f).coerceAtLeast(0.46f)),
      ),
  )

/**
 * Dual-refraction specular rim border evoking curved optical Liquid Glass edges.
 */
fun bentoBorderGradient(
  baseBorder: Color,
  accent: Color,
  accentAlpha: Float = 0.62f,
  isLight: Boolean = false,
): Brush {
  val specular = if (isLight) Color.White.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.46f)
  val bounce = if (isLight) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)
  return Brush.linearGradient(
    colorStops =
      arrayOf(
        0.0f to lerp(accent.copy(alpha = accentAlpha), specular, 0.60f),
        0.30f to accent.copy(alpha = accentAlpha * 0.85f),
        0.65f to baseBorder.copy(alpha = if (isLight) 0.34f else 0.22f),
        1.0f to lerp(accent.copy(alpha = accentAlpha * 0.45f), bounce, 0.50f),
      ),
  )
}

/**
 * Vibrant frosted diagonal gradient for spatial glass pills, badges, and metric pods.
 */
fun bentoPillGradient(
  container: Color,
  accent: Color,
  startAlpha: Float = 0.30f,
  endAlpha: Float = 0.08f,
  glassOpacity: Float = 0.72f,
): Brush =
  Brush.linearGradient(
    colors =
      listOf(
        lerp(container, accent, startAlpha).copy(alpha = (glassOpacity + 0.12f).coerceAtMost(0.94f)),
        lerp(container, accent, endAlpha).copy(alpha = glassOpacity.coerceAtLeast(0.44f)),
      ),
  )

/**
 * Sculpted iOS Liquid Glass sheen: top curved gloss band, razor-sharp top rim gleam,
 * and subtle lower bounce highlight.
 */
fun Modifier.liquidGlassSheen(isLight: Boolean): Modifier =
  this.drawWithContent {
    drawContent()
    val topGloss = if (isLight) Color.White.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.15f)
    val rimColor = if (isLight) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.42f)
    val bottomBounce = if (isLight) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f)

    // Upper curved specular reflection band
    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(topGloss, Color.Transparent),
          startY = 0f,
          endY = size.height * 0.38f,
        ),
      topLeft = Offset.Zero,
      size = Size(size.width, size.height * 0.38f),
    )

    // Razor top specular rim highlight
    drawLine(
      brush =
        Brush.horizontalGradient(
          colorStops =
            arrayOf(
              0.0f to Color.Transparent,
              0.18f to rimColor.copy(alpha = rimColor.alpha * 0.7f),
              0.50f to rimColor,
              0.82f to rimColor.copy(alpha = rimColor.alpha * 0.7f),
              1.0f to Color.Transparent,
            ),
        ),
      start = Offset(size.width * 0.08f, 0.9.dp.toPx()),
      end = Offset(size.width * 0.92f, 0.9.dp.toPx()),
      strokeWidth = 1.1.dp.toPx(),
    )

    // Subtle bottom internal light bounce
    drawLine(
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color.Transparent, bottomBounce, Color.Transparent),
        ),
      start = Offset(size.width * 0.20f, size.height - 1.dp.toPx()),
      end = Offset(size.width * 0.80f, size.height - 1.dp.toPx()),
      strokeWidth = 0.9.dp.toPx(),
    )
  }

/**
 * Convenience modifier applying deep spatial Liquid Glass surface, prismatic corner bloom,
 * and dual-edge optical sheen.
 */
fun Modifier.liquidGlassCard(
  shape: Shape,
  surface: Color,
  accent: Color,
  isLight: Boolean,
  topAlpha: Float = 0.22f,
  midAlpha: Float = 0.08f,
): Modifier =
  this
    .clip(shape)
    .background(
      brush =
        bentoCardGradient(
          surface = surface,
          accent = accent,
          topAlpha = topAlpha,
          midAlpha = midAlpha,
          glassOpacity = if (isLight) 0.78f else 0.58f,
        ),
    )
    .drawWithContent {
      drawContent()
      val glowAlpha = if (isLight) 0.19f else 0.20f
      val rTop = size.minDimension * 0.95f
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
            center = Offset(size.width * 0.06f, 0f),
            radius = rTop,
          ),
        radius = rTop,
        center = Offset(size.width * 0.06f, 0f),
      )
      val rBottom = size.minDimension * 0.70f
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = if (isLight) 0.20f else 0.055f), Color.Transparent),
            center = Offset(size.width * 0.96f, size.height * 0.96f),
            radius = rBottom,
          ),
        radius = rBottom,
        center = Offset(size.width * 0.96f, size.height * 0.96f),
      )
    }
    .liquidGlassSheen(isLight)

/**
 * Periodic angled light-sweep gleam gliding across heroic futuristic CTAs and banners.
 */
@Composable
fun Modifier.specularSweep(
  enabled: Boolean = true,
  isLight: Boolean = false,
  durationMillis: Int = 3800,
): Modifier {
  if (!enabled) return this
  val transition = rememberInfiniteTransition(label = "specular_sweep")
  val progress by
    transition.animateFloat(
      initialValue = -0.35f,
      targetValue = 1.45f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "sweep_progress",
    )
  return this.drawWithContent {
    drawContent()
    val bandWidth = size.width * 0.28f
    val startX = progress * size.width - bandWidth
    val peakColor = if (isLight) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.24f)
    drawRect(
      brush =
        Brush.linearGradient(
          colors = listOf(Color.Transparent, peakColor, Color.Transparent),
          start = Offset(startX, 0f),
          end = Offset(startX + bandWidth, size.height * 0.65f),
        ),
      size = size,
    )
  }
}

/**
 * Living animated spatial aurora mesh + subtle telemetry crosshair grid rendered behind screens
 * so futuristic Liquid Glass cards genuinely refract shifting atmospheric light.
 */
@Composable
fun Modifier.ambientGlassBackdrop(
  primaryOrb: Color,
  secondaryOrb: Color,
  isLight: Boolean,
): Modifier {
  val transition = rememberInfiniteTransition(label = "aurora_backdrop")
  val phase by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 14000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "aurora_phase",
    )
  val tertiaryOrb = MaterialTheme.colorScheme.tertiary

  return this.drawBehind {
    // 1. Living breathing spatial aurora orbs
    val primaryAlpha = if (isLight) 0.26f else 0.30f
    val secondaryAlpha = if (isLight) 0.20f else 0.24f
    val tertiaryAlpha = if (isLight) 0.14f else 0.17f

    val dx1 = sin(phase.toDouble()).toFloat() * 0.08f
    val dy1 = cos(phase.toDouble()).toFloat() * 0.04f
    val c1 = Offset(size.width * (0.18f + dx1), size.height * (0.08f + dy1))
    val r1 = size.maxDimension * 0.62f
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(primaryOrb.copy(alpha = primaryAlpha), Color.Transparent),
          center = c1,
          radius = r1,
        ),
      radius = r1,
      center = c1,
    )

    val dx2 = cos((phase * 0.8f).toDouble()).toFloat() * 0.07f
    val dy2 = sin((phase * 0.9f).toDouble()).toFloat() * 0.06f
    val c2 = Offset(size.width * (0.88f + dx2), size.height * (0.36f + dy2))
    val r2 = size.maxDimension * 0.56f
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(secondaryOrb.copy(alpha = secondaryAlpha), Color.Transparent),
          center = c2,
          radius = r2,
        ),
      radius = r2,
      center = c2,
    )

    val dx3 = sin((phase * 0.6f + 1.4f).toDouble()).toFloat() * 0.09f
    val dy3 = cos((phase * 0.7f + 0.5f).toDouble()).toFloat() * 0.05f
    val c3 = Offset(size.width * (0.28f + dx3), size.height * (0.84f + dy3))
    val r3 = size.maxDimension * 0.52f
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(tertiaryOrb.copy(alpha = tertiaryAlpha), Color.Transparent),
          center = c3,
          radius = r3,
        ),
      radius = r3,
      center = c3,
    )

    // 2. Subtle spatial horizon orbital arc in the upper field
    val arcColor = if (isLight) primaryOrb.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.055f)
    val arcR = size.width * 0.86f
    drawCircle(
      color = arcColor,
      radius = arcR,
      center = Offset(size.width * 0.5f, -arcR * 0.68f),
      style = Stroke(width = 1.dp.toPx()),
    )
    drawCircle(
      color = arcColor.copy(alpha = arcColor.alpha * 0.6f),
      radius = arcR * 1.18f,
      center = Offset(size.width * 0.5f, -arcR * 0.68f),
      style = Stroke(width = 0.8.dp.toPx()),
    )

    // 3. Futuristic precision telemetry dot-matrix grid
    val dotColor = if (isLight) primaryOrb.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.055f)
    val step = 28.dp.toPx()
    val dotR = 1.dp.toPx()
    val crossLen = 2.5.dp.toPx()
    var row = 0
    var y = step * 0.5f
    while (y < size.height) {
      var col = 0
      var x = step * 0.5f
      while (x < size.width) {
        if (row % 3 == 0 && col % 3 == 0) {
          drawLine(
            color = dotColor.copy(alpha = dotColor.alpha * 1.45f),
            start = Offset(x - crossLen, y),
            end = Offset(x + crossLen, y),
            strokeWidth = 0.8.dp.toPx(),
          )
          drawLine(
            color = dotColor.copy(alpha = dotColor.alpha * 1.45f),
            start = Offset(x, y - crossLen),
            end = Offset(x, y + crossLen),
            strokeWidth = 0.8.dp.toPx(),
          )
        } else {
          drawCircle(color = dotColor, radius = dotR, center = Offset(x, y))
        }
        x += step
        col++
      }
      y += step
      row++
    }
  }
}

/**
 * Elastic spring press feedback using GPU-accelerated graphicsLayer scaling.
 */
@Composable
fun Modifier.springPressScale(
  interactionSource: MutableInteractionSource,
  pressedScale: Float = 0.955f,
): Modifier {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) pressedScale else 1f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      label = "spring_press_scale",
    )
  return this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

/**
 * Luminous breathing outer pulse halo for live telemetry cards, badges, and instant CTAs.
 */
@Composable
fun Modifier.liquidPulseHalo(
  color: Color,
  cornerRadius: Dp = 24.dp,
  enabled: Boolean = true,
  durationMillis: Int = 1900,
  maxSpreadDp: Dp = 5.5.dp,
  maxAlpha: Float = 0.52f,
): Modifier {
  if (!enabled) return this
  val transition = rememberInfiniteTransition(label = "liquid_pulse_halo")
  val pulse by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "halo_phase",
    )
  return this.drawWithContent {
    drawContent()
    val alpha = ((1f - pulse) * maxAlpha).coerceIn(0f, 0.58f)
    val spread = pulse * maxSpreadDp.toPx()
    val rad = cornerRadius.toPx() + spread
    drawRoundRect(
      color = color.copy(alpha = alpha),
      topLeft = Offset(-spread, -spread),
      size = Size(size.width + spread * 2f, size.height + spread * 2f),
      cornerRadius = CornerRadius(rad, rad),
      style = Stroke(width = 1.8.dp.toPx()),
    )
  }
}

/**
 * Breathing live signal dot with dual concentric telemetry rings.
 */
@Composable
fun LivePulseDot(
  color: Color,
  dotSize: Dp = 7.dp,
  active: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val transition = rememberInfiniteTransition(label = "live_pulse_dot")
  val phase by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "dot_phase",
    )
  Canvas(modifier = modifier.size(dotSize * 2.4f)) {
    val coreR = dotSize.toPx() / 2f
    if (active) {
      val ringR1 = coreR * (1f + phase * 1.65f)
      val ringAlpha1 = (1f - phase) * 0.65f
      drawCircle(color = color.copy(alpha = ringAlpha1), radius = ringR1, center = center)
      val p2 = (phase + 0.5f) % 1f
      val ringR2 = coreR * (1f + p2 * 1.65f)
      drawCircle(
        color = color.copy(alpha = (1f - p2) * 0.35f),
        radius = ringR2,
        center = center,
        style = Stroke(width = 0.9.dp.toPx()),
      )
    }
    drawCircle(color = color, radius = coreR, center = center)
    if (active) {
      drawCircle(color = Color.White.copy(alpha = 0.65f), radius = coreR * 0.38f, center = center)
    }
  }
}

/**
 * Futuristic Liquid Glass BUY / SELL paired pill toggle with semantic luminous glow fill,
 * pulsing live signal dot, spring bounce physics, and haptic feedback.
 */
@Composable
fun BentoPairedSideSwitch(
  selectedSide: OrderSide,
  onSideSelected: (OrderSide) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current
  val isLight = isCurrentThemeLight()

  Surface(
    shape = CircleShape,
    color = Color.Transparent,
    border =
      BorderStroke(
        width = 1.dp,
        brush =
          bentoBorderGradient(
            baseBorder = tradingColors.subtleBorder,
            accent = if (selectedSide == OrderSide.BUY) tradingColors.profit else tradingColors.loss,
            accentAlpha = 0.48f,
            isLight = isLight,
          ),
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .liquidGlassCard(
          shape = CircleShape,
          surface = MaterialTheme.colorScheme.surface,
          accent = if (selectedSide == OrderSide.BUY) tradingColors.profit else tradingColors.loss,
          isLight = isLight,
          topAlpha = 0.14f,
          midAlpha = 0.04f,
        ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(5.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      OrderSide.entries.forEach { side ->
        val selected = side == selectedSide
        val interactionSource = remember { MutableInteractionSource() }
        val sideAccent = if (side == OrderSide.BUY) tradingColors.profit else tradingColors.loss
        val targetFg =
          when {
            selected -> if (sideAccent.luminance() > 0.52f) Color(0xFF06150E) else Color.White
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          }
        val fg by
          animateColorAsState(
            targetFg,
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "bento_side_fg",
          )

        val pillGradient =
          if (selected) {
            Brush.linearGradient(
              colors =
                listOf(
                  lerp(sideAccent, Color.White, 0.14f),
                  sideAccent,
                  lerp(sideAccent, MaterialTheme.colorScheme.primary, 0.20f),
                ),
            )
          } else {
            Brush.linearGradient(colors = listOf(Color.Transparent, Color.Transparent))
          }

        Surface(
          shape = CircleShape,
          color = Color.Transparent,
          border =
            if (selected) {
              BorderStroke(
                width = 1.dp,
                brush =
                  bentoBorderGradient(
                    baseBorder = sideAccent,
                    accent = Color.White,
                    accentAlpha = 0.55f,
                    isLight = isLight,
                  ),
              )
            } else null,
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 48.dp)
              .springPressScale(interactionSource, pressedScale = 0.95f)
              .then(
                if (selected) {
                  Modifier.shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = sideAccent.copy(alpha = 0.55f),
                    spotColor = sideAccent.copy(alpha = 0.55f),
                  )
                } else Modifier
              )
              .clip(CircleShape)
              .background(brush = pillGradient)
              .then(if (selected) Modifier.liquidGlassSheen(isLight = isLight) else Modifier)
              .clickable(
                interactionSource = interactionSource,
                indication = null,
              ) {
                if (!selected) {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSideSelected(side)
                }
              }
              .testTag(if (side == OrderSide.BUY) "side_buy_button" else "side_sell_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            LivePulseDot(
              color = if (selected) fg else sideAccent.copy(alpha = 0.65f),
              dotSize = 6.5.dp,
              active = selected,
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
              text = side.label,
              style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.6.sp),
              fontWeight = FontWeight.ExtraBold,
              color = fg,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

/**
 * Floating visionOS / iOS 26 Liquid Glass bottom dock adapted to the app's 2 real tabs.
 */
@Composable
fun BentoFloatingBottomDock(
  selectedTab: Int,
  openPositionsCount: Int,
  onSelectTab: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current
  val isLight = isCurrentThemeLight()

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 24.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(36.dp),
      color = Color.Transparent,
      border =
        BorderStroke(
          width = 1.2.dp,
          brush =
            bentoBorderGradient(
              baseBorder = tradingColors.subtleBorder,
              accent = MaterialTheme.colorScheme.primary,
              accentAlpha = 0.56f,
              isLight = isLight,
            ),
        ),
      modifier =
        Modifier.widthIn(max = 360.dp)
          .fillMaxWidth()
          .shadow(
            elevation = if (isLight) 14.dp else 24.dp,
            shape = RoundedCornerShape(36.dp),
            ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
            spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
          )
          .liquidGlassCard(
            shape = RoundedCornerShape(36.dp),
            surface = MaterialTheme.colorScheme.surface,
            accent = MaterialTheme.colorScheme.primary,
            isLight = isLight,
            topAlpha = 0.18f,
            midAlpha = 0.06f,
          ),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        DockTabPill(
          icon = Icons.Rounded.Bolt,
          label = stringResource(R.string.tab_trade),
          selected = selectedTab == 0,
          badgeCount = 0,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectTab(0)
          },
          modifier = Modifier.weight(1f).testTag("nav_tab_trade"),
        )

        DockTabPill(
          icon = Icons.Rounded.CandlestickChart,
          label = stringResource(R.string.tab_positions),
          selected = selectedTab == 1,
          badgeCount = openPositionsCount,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectTab(1)
          },
          modifier = Modifier.weight(1f).testTag("nav_tab_positions"),
        )
      }
    }
  }
}

@Composable
private fun DockTabPill(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  badgeCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isLight = isCurrentThemeLight()
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  val pillGradient =
    if (selected) {
      Brush.linearGradient(
        colors = listOf(lerp(primary, Color.White, 0.14f), primary, lerp(primary, secondary, 0.30f)),
      )
    } else {
      Brush.linearGradient(colors = listOf(Color.Transparent, Color.Transparent))
    }
  val fg by
    animateColorAsState(
      targetValue =
        if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "dock_pill_fg",
    )

  Surface(
    shape = CircleShape,
    color = Color.Transparent,
    border =
      if (selected) {
        BorderStroke(
          width = 1.dp,
          brush = bentoBorderGradient(primary, Color.White, accentAlpha = 0.50f, isLight = isLight),
        )
      } else null,
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .springPressScale(interactionSource, pressedScale = 0.93f)
        .then(
          if (selected) {
            Modifier.shadow(
              elevation = 10.dp,
              shape = CircleShape,
              ambientColor = primary.copy(alpha = 0.45f),
              spotColor = primary.copy(alpha = 0.45f),
            )
          } else Modifier
        )
        .clip(CircleShape)
        .background(brush = pillGradient)
        .then(if (selected) Modifier.liquidGlassSheen(isLight = isLight) else Modifier)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      BadgedBox(
        badge = {
          if (badgeCount > 0) {
            Badge(
              containerColor =
                if (selected) MaterialTheme.colorScheme.onPrimary
                else primary,
              contentColor =
                if (selected) primary
                else MaterialTheme.colorScheme.onPrimary,
              modifier =
                Modifier.liquidPulseHalo(
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimary
                    else primary,
                  cornerRadius = 10.dp,
                  enabled = !selected,
                ),
            ) {
              Text(badgeCount.toString(), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = fg,
          modifier = Modifier.size(19.dp),
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.2.sp),
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = fg,
        maxLines = 1,
      )
    }
  }
}
