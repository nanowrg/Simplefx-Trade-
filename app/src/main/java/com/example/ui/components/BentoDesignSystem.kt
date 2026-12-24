package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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

/**
 * Returns true when the current MaterialTheme surface/background is light.
 * Automatically adapts Liquid Glass specular highlights across all 19 themes.
 */
@Composable
fun isCurrentThemeLight(): Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f

/**
 * Builds a translucent frosted diagonal gradient for Liquid Glass cards.
 */
fun bentoCardGradient(
  surface: Color,
  accent: Color,
  topAlpha: Float = 0.17f,
  midAlpha: Float = 0.06f,
  endColor: Color = surface,
  glassOpacity: Float = 0.86f,
): Brush =
  Brush.linearGradient(
    colorStops =
      arrayOf(
        0.0f to lerp(surface, accent, topAlpha).copy(alpha = (glassOpacity + 0.06f).coerceAtMost(0.96f)),
        0.5f to lerp(surface, accent, midAlpha).copy(alpha = glassOpacity),
        1.0f to endColor.copy(alpha = (glassOpacity - 0.06f).coerceAtLeast(0.72f)),
      ),
  )

/**
 * Specular rim border evoking curved iOS Liquid Glass edge refraction.
 */
fun bentoBorderGradient(
  baseBorder: Color,
  accent: Color,
  accentAlpha: Float = 0.48f,
  isLight: Boolean = false,
): Brush {
  val specular = if (isLight) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.28f)
  return Brush.linearGradient(
    colorStops =
      arrayOf(
        0.0f to lerp(accent.copy(alpha = accentAlpha), specular, 0.52f),
        0.45f to accent.copy(alpha = accentAlpha * 0.65f),
        1.0f to baseBorder.copy(alpha = 0.28f),
      ),
  )
}

/**
 * Soft diagonal tonal gradient for frosted glass metric pills and badges.
 */
fun bentoPillGradient(
  container: Color,
  accent: Color,
  startAlpha: Float = 0.24f,
  endAlpha: Float = 0.06f,
  glassOpacity: Float = 0.88f,
): Brush =
  Brush.linearGradient(
    colors =
      listOf(
        lerp(container, accent, startAlpha).copy(alpha = (glassOpacity + 0.05f).coerceAtMost(0.96f)),
        lerp(container, accent, endAlpha).copy(alpha = glassOpacity),
      ),
  )

/**
 * Adds a subtle top glass specular sheen evoking iOS Liquid Glass light reflection.
 */
fun Modifier.liquidGlassSheen(isLight: Boolean): Modifier =
  this.drawWithContent {
    drawContent()
    val highlight = if (isLight) Color.White.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.09f)
    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(highlight, Color.Transparent),
          startY = 0f,
          endY = size.height * 0.32f,
        ),
      topLeft = Offset.Zero,
      size = Size(size.width, size.height * 0.32f),
    )
    drawLine(
      brush =
        Brush.horizontalGradient(
          colors =
            listOf(
              Color.Transparent,
              if (isLight) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.24f),
              Color.Transparent,
            ),
        ),
      start = Offset(size.width * 0.12f, 0.8.dp.toPx()),
      end = Offset(size.width * 0.88f, 0.8.dp.toPx()),
      strokeWidth = 0.9.dp.toPx(),
    )
  }

/**
 * Convenience modifier applying translucent Liquid Glass background + top specular sheen.
 */
fun Modifier.liquidGlassCard(
  shape: Shape,
  surface: Color,
  accent: Color,
  isLight: Boolean,
  topAlpha: Float = 0.18f,
  midAlpha: Float = 0.06f,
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
          glassOpacity = if (isLight) 0.91f else 0.82f,
        ),
    )
    .drawWithContent {
      drawContent()
      val glowAlpha = if (isLight) 0.14f else 0.11f
      val radius = size.minDimension * 0.85f
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
            center = Offset(size.width * 0.08f, 0f),
            radius = radius,
          ),
        radius = radius,
        center = Offset(size.width * 0.08f, 0f),
      )
    }
    .liquidGlassSheen(isLight)

/**
 * Diffused ambient color orbs rendered behind screens so Liquid Glass cards refract depth.
 */
fun Modifier.ambientGlassBackdrop(
  primaryOrb: Color,
  secondaryOrb: Color,
  isLight: Boolean,
): Modifier =
  this.drawBehind {
    val dotColor =
      if (isLight) primaryOrb.copy(alpha = 0.085f) else Color.White.copy(alpha = 0.042f)
    val step = 28.dp.toPx()
    val dotR = 1.05.dp.toPx()
    var y = step * 0.5f
    while (y < size.height) {
      var x = step * 0.5f
      while (x < size.width) {
        drawCircle(color = dotColor, radius = dotR, center = Offset(x, y))
        x += step
      }
      y += step
    }

    val primaryAlpha = if (isLight) 0.16f else 0.15f
    val secondaryAlpha = if (isLight) 0.12f else 0.11f
    val r1 = size.maxDimension * 0.56f
    val c1 = Offset(size.width * 0.18f, size.height * 0.06f)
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
    val r2 = size.maxDimension * 0.50f
    val c2 = Offset(size.width * 0.88f, size.height * 0.38f)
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
    val r3 = size.maxDimension * 0.44f
    val c3 = Offset(size.width * 0.25f, size.height * 0.86f)
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(primaryOrb.copy(alpha = primaryAlpha * 0.65f), Color.Transparent),
          center = c3,
          radius = r3,
        ),
      radius = r3,
      center = c3,
    )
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
 * Subtle breathing outer glow ring for live status badges and instant CTA affordances.
 */
@Composable
fun Modifier.liquidPulseHalo(
  color: Color,
  cornerRadius: Dp = 24.dp,
  enabled: Boolean = true,
  durationMillis: Int = 1900,
  maxSpreadDp: Dp = 4.5.dp,
  maxAlpha: Float = 0.42f,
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
    val alpha = ((1f - pulse) * maxAlpha).coerceIn(0f, 0.50f)
    val spread = pulse * maxSpreadDp.toPx()
    val rad = cornerRadius.toPx() + spread
    drawRoundRect(
      color = color.copy(alpha = alpha),
      topLeft = Offset(-spread, -spread),
      size = Size(size.width + spread * 2f, size.height + spread * 2f),
      cornerRadius = CornerRadius(rad, rad),
      style = Stroke(width = 1.6.dp.toPx()),
    )
  }
}

/**
 * Breathing live signal dot with expanding concentric ring (iOS-style live telemetry dot).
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
          animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "dot_phase",
    )
  Canvas(modifier = modifier.size(dotSize * 2.2f)) {
    val coreR = dotSize.toPx() / 2f
    if (active) {
      val ringR = coreR * (1f + phase * 1.45f)
      val ringAlpha = (1f - phase) * 0.58f
      drawCircle(color = color.copy(alpha = ringAlpha), radius = ringR, center = center)
    }
    drawCircle(color = color, radius = coreR, center = center)
  }
}

/**
 * High-contrast twin-pill BUY / SELL segmented switch with Liquid Glass material,
 * pulsing active signal dot, spring bounce physics, and haptic feedback.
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

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    OrderSide.entries.forEach { side ->
      val selected = side == selectedSide
      val interactionSource = remember { MutableInteractionSource() }
      val targetBg =
        if (selected) MaterialTheme.colorScheme.onBackground
        else MaterialTheme.colorScheme.surface.copy(alpha = if (isLight) 0.88f else 0.72f)
      val targetFg =
        if (selected) MaterialTheme.colorScheme.background
        else MaterialTheme.colorScheme.onSurfaceVariant
      val bg by
        animateColorAsState(
          targetBg,
          spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
          label = "bento_side_bg",
        )
      val fg by
        animateColorAsState(
          targetFg,
          spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
          label = "bento_side_fg",
        )
      val dotColor = if (side == OrderSide.BUY) tradingColors.profit else tradingColors.loss

      Surface(
        shape = CircleShape,
        color = bg,
        border =
          BorderStroke(
            width = 1.dp,
            brush =
              bentoBorderGradient(
                baseBorder = tradingColors.subtleBorder,
                accent = if (selected) dotColor else tradingColors.subtleBorder,
                accentAlpha = if (selected) 0.55f else 0.25f,
                isLight = isLight,
              ),
          ),
        modifier =
          Modifier.weight(1f)
            .heightIn(min = 50.dp)
            .springPressScale(interactionSource, pressedScale = 0.96f)
            .clip(CircleShape)
            .liquidGlassSheen(isLight = isLight && !selected)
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
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          LivePulseDot(
            color = if (selected) dotColor else dotColor.copy(alpha = 0.55f),
            dotSize = 7.dp,
            active = selected,
          )
          Spacer(modifier = Modifier.size(4.dp))
          Text(
            text = side.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
          )
        }
      }
    }
  }
}

/**
 * Floating Liquid Glass bottom pill dock adapted cleanly to the app's 2 real tabs (Operar / Posiciones).
 * Includes frosted translucency, specular rim highlight, spring press physics, and haptic feedback.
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
      shape = RoundedCornerShape(34.dp),
      color = Color.Transparent,
      border =
        BorderStroke(
          width = 1.dp,
          brush =
            bentoBorderGradient(
              baseBorder = tradingColors.subtleBorder,
              accent = MaterialTheme.colorScheme.primary,
              accentAlpha = 0.34f,
              isLight = isLight,
            ),
        ),
      modifier =
        Modifier.widthIn(max = 360.dp)
          .fillMaxWidth()
          .shadow(
            elevation = if (isLight) 10.dp else 18.dp,
            shape = RoundedCornerShape(34.dp),
            ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            spotColor = Color.Black.copy(alpha = 0.45f),
          )
          .liquidGlassCard(
            shape = RoundedCornerShape(34.dp),
            surface = MaterialTheme.colorScheme.surface,
            accent = MaterialTheme.colorScheme.primary,
            isLight = isLight,
            topAlpha = 0.12f,
            midAlpha = 0.04f,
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
  val bg by
    animateColorAsState(
      targetValue =
        if (selected) MaterialTheme.colorScheme.primary
        else Color.Transparent,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
      label = "dock_pill_bg",
    )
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
    color = bg,
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .springPressScale(interactionSource, pressedScale = 0.94f)
        .clip(CircleShape)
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
                else MaterialTheme.colorScheme.primary,
              contentColor =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onPrimary,
              modifier =
                Modifier.liquidPulseHalo(
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.primary,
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
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = fg,
        maxLines = 1,
      )
    }
  }
}
