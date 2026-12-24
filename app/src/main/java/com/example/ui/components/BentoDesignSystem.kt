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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
 * Returns true when the active MaterialTheme background is light.
 */
@Composable
fun isCurrentThemeLight(): Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f

/**
 * Calm iOS elevated smoked-glass gradient for content tiles.
 * Honors Apple iOS 26 HIG: restrained tonal depth for content cards, preserving readability.
 */
fun bentoCardGradient(
  surface: Color,
  accent: Color,
  topAlpha: Float = 0.08f,
  midAlpha: Float = 0.02f,
  endColor: Color = surface,
  glassOpacity: Float = 0.88f,
): Brush =
  Brush.linearGradient(
    colorStops =
      arrayOf(
        0.0f to lerp(surface, accent, (topAlpha * 0.45f).coerceAtMost(0.14f)).copy(alpha = (glassOpacity + 0.05f).coerceAtMost(0.96f)),
        0.55f to lerp(surface, accent, (midAlpha * 0.4f).coerceAtMost(0.05f)).copy(alpha = glassOpacity),
        1.0f to endColor.copy(alpha = (glassOpacity - 0.04f).coerceAtLeast(0.76f)),
      ),
  )

/**
 * Crisp hairline iOS separator rim with gentle top specular edge reflection.
 */
fun bentoBorderGradient(
  baseBorder: Color,
  accent: Color,
  accentAlpha: Float = 0.24f,
  isLight: Boolean = false,
): Brush {
  val rim = if (isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f)
  val hairline = if (isLight) baseBorder.copy(alpha = 0.36f) else baseBorder.copy(alpha = 0.44f)
  return Brush.linearGradient(
    colorStops =
      arrayOf(
        0.0f to lerp(hairline, rim, 0.55f),
        0.45f to lerp(hairline, accent.copy(alpha = accentAlpha.coerceAtMost(0.32f)), 0.35f),
        1.0f to hairline.copy(alpha = hairline.alpha * 0.65f),
      ),
  )
}

/**
 * Subtle tinted gradient for recessed pills, badges, and iOS metric chips.
 */
fun bentoPillGradient(
  container: Color,
  accent: Color,
  startAlpha: Float = 0.14f,
  endAlpha: Float = 0.04f,
  glassOpacity: Float = 0.88f,
): Brush =
  Brush.linearGradient(
    colors =
      listOf(
        lerp(container, accent, (startAlpha * 0.65f).coerceAtMost(0.24f)).copy(alpha = (glassOpacity + 0.04f).coerceAtMost(0.96f)),
        lerp(container, accent, (endAlpha * 0.5f).coerceAtMost(0.10f)).copy(alpha = glassOpacity.coerceAtLeast(0.72f)),
      ),
  )

/**
 * Whisper-thin top edge highlight reflecting soft overhead light on iOS tiles.
 */
fun Modifier.liquidGlassSheen(isLight: Boolean): Modifier =
  this.drawWithContent {
    drawContent()
    val rimColor = if (isLight) Color.White.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.11f)
    drawLine(
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color.Transparent, rimColor, Color.Transparent),
        ),
      start = Offset(size.width * 0.14f, 0.7.dp.toPx()),
      end = Offset(size.width * 0.86f, 0.7.dp.toPx()),
      strokeWidth = 0.75.dp.toPx(),
    )
  }

/**
 * Standard calm iOS grouped content tile surface (lightweight, high-contrast, minimal GPU cost).
 */
fun Modifier.liquidGlassCard(
  shape: Shape,
  surface: Color,
  accent: Color,
  isLight: Boolean,
  topAlpha: Float = 0.08f,
  midAlpha: Float = 0.02f,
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
          glassOpacity = if (isLight) 0.96f else 0.86f,
        ),
    )
    .liquidGlassSheen(isLight)

/**
 * Intentionally no-op for performance & HIG visual calm (prevents continuous glare overdraw).
 * Signature kept for clean source compatibility.
 */
@Composable
fun Modifier.specularSweep(
  enabled: Boolean = true,
  isLight: Boolean = false,
  durationMillis: Int = 3800,
): Modifier = this

/**
 * Calm, zero-overhead static radial ambient glow pool rendered behind screens.
 * Inspired by iOS smoked-glass depth: zero per-frame redraws, silky 120fps scrolling.
 */
@Composable
fun Modifier.ambientGlassBackdrop(
  primaryOrb: Color,
  secondaryOrb: Color,
  isLight: Boolean,
): Modifier =
  this.drawBehind {
    val primaryAlpha = if (isLight) 0.08f else 0.16f
    val secondaryAlpha = if (isLight) 0.05f else 0.12f

    // Soft upper ambient warmth pool behind hero tile
    val r1 = size.width * 0.88f
    val c1 = Offset(size.width * 0.50f, size.height * 0.24f)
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

    // Subtle secondary balance glow lower right
    val r2 = size.width * 0.72f
    val c2 = Offset(size.width * 0.82f, size.height * 0.68f)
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
  }

/**
 * Hairline horizontal iOS separator line (leading-inset friendly for Inset Grouped lists).
 */
@Composable
fun IosHairlineDivider(
  modifier: Modifier = Modifier,
  startIndent: Dp = 0.dp,
) {
  val tradingColors = LocalTradingColors.current
  val isLight = isCurrentThemeLight()
  val color =
    if (isLight) tradingColors.subtleBorder.copy(alpha = 0.45f)
    else tradingColors.subtleBorder.copy(alpha = 0.55f)
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(start = startIndent)
        .height(0.75.dp)
        .background(color)
  )
}

/**
 * Matching iOS continuous-squircle header icon button (`48.dp` accessible touch target,
 * `40.dp` sculpted rounded-square visual matching the reference top-bar icons).
 */
@Composable
fun IosSquircleIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  showLiveDot: Boolean = false,
  tint: Color = MaterialTheme.colorScheme.onSurface,
) {
  val tradingColors = LocalTradingColors.current
  val isLight = isCurrentThemeLight()
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val visualShape = RoundedCornerShape(14.dp)

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(48.dp)
        .springPressScale(interactionSource, pressedScale = 0.92f)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
        ) {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onClick()
        },
  ) {
    Surface(
      shape = visualShape,
      color =
        if (isLight) MaterialTheme.colorScheme.surface
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
      border =
        BorderStroke(
          width = 0.75.dp,
          color =
            if (isLight) tradingColors.subtleBorder.copy(alpha = 0.40f)
            else Color.White.copy(alpha = 0.08f),
        ),
      modifier = Modifier.size(40.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
        if (showLiveDot) {
          Box(
            modifier =
              Modifier.align(Alignment.TopEnd)
                .offset(x = (-7).dp, y = 7.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
          )
        }
      }
    }
  }
}

/**
 * Elastic spring press feedback using GPU-accelerated graphicsLayer scaling.
 */
@Composable
fun Modifier.springPressScale(
  interactionSource: MutableInteractionSource,
  pressedScale: Float = 0.965f,
): Modifier {
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) pressedScale else 1f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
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
 * Subtle breathing outer glow ring reserved strictly for live/protected affordances.
 */
@Composable
fun Modifier.liquidPulseHalo(
  color: Color,
  cornerRadius: Dp = 22.dp,
  enabled: Boolean = true,
  durationMillis: Int = 2200,
  maxSpreadDp: Dp = 3.5.dp,
  maxAlpha: Float = 0.28f,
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
    val alpha = ((1f - pulse) * maxAlpha).coerceIn(0f, 0.36f)
    val spread = pulse * maxSpreadDp.toPx()
    val rad = cornerRadius.toPx() + spread
    drawRoundRect(
      color = color.copy(alpha = alpha),
      topLeft = Offset(-spread, -spread),
      size = Size(size.width + spread * 2f, size.height + spread * 2f),
      cornerRadius = CornerRadius(rad, rad),
      style = Stroke(width = 1.2.dp.toPx()),
    )
  }
}

/**
 * Minimal breathing iOS live status dot (single soft expanding halo only when active).
 */
@Composable
fun LivePulseDot(
  color: Color,
  dotSize: Dp = 6.dp,
  active: Boolean = true,
  modifier: Modifier = Modifier,
) {
  if (!active) {
    Canvas(modifier = modifier.size(dotSize * 2f)) {
      drawCircle(color = color, radius = dotSize.toPx() / 2f, center = center)
    }
    return
  }
  val transition = rememberInfiniteTransition(label = "live_pulse_dot")
  val phase by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "dot_phase",
    )
  Canvas(modifier = modifier.size(dotSize * 2f)) {
    val coreR = dotSize.toPx() / 2f
    val ringR = coreR * (1f + phase * 1.45f)
    drawCircle(color = color.copy(alpha = (1f - phase) * 0.45f), radius = ringR, center = center)
    drawCircle(color = color, radius = coreR, center = center)
  }
}

/**
 * Authentic iOS Segmented Control for BUY / SELL selection.
 * Calm recessed track with a raised crisp pill thumb, subtle semantic dot, and spring feedback.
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
    shape = RoundedCornerShape(16.dp),
    color =
      if (isLight) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
    border =
      BorderStroke(
        width = 0.75.dp,
        color =
          if (isLight) tradingColors.subtleBorder.copy(alpha = 0.30f)
          else Color.White.copy(alpha = 0.06f),
      ),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      OrderSide.entries.forEach { side ->
        val selected = side == selectedSide
        val interactionSource = remember { MutableInteractionSource() }
        val sideAccent = if (side == OrderSide.BUY) tradingColors.profit else tradingColors.loss

        val targetBg =
          when {
            selected && isLight -> MaterialTheme.colorScheme.surface
            selected && !isLight -> Color(0xFF343843)
            else -> Color.Transparent
          }
        val bg by
          animateColorAsState(
            targetValue = targetBg,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            label = "ios_seg_bg",
          )
        val fg by
          animateColorAsState(
            targetValue =
              if (selected) sideAccent
              else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "ios_seg_fg",
          )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = bg,
          border =
            if (selected) {
              BorderStroke(
                width = 0.75.dp,
                color = if (isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.12f),
              )
            } else null,
          shadowElevation = if (selected && isLight) 1.5.dp else 0.dp,
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 48.dp)
              .springPressScale(interactionSource, pressedScale = 0.96f)
              .clip(RoundedCornerShape(12.dp))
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Box(
              modifier =
                Modifier.size(7.dp)
                  .clip(CircleShape)
                  .background(if (selected) sideAccent else sideAccent.copy(alpha = 0.45f))
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
              text = side.label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
 * Floating iOS Liquid Glass Tab Bar modeled directly on Apple iOS 26 HIG and the user reference:
 * rounded translucent capsule floating cleanly above system navigation insets, with stacked
 * icon + Caption 2 label inside a calm rounded-squircle active highlight.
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
      shape = RoundedCornerShape(28.dp),
      color =
        if (isLight) MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
        else Color(0xFF1F2229).copy(alpha = 0.92f),
      border =
        BorderStroke(
          width = 0.75.dp,
          brush =
            bentoBorderGradient(
              baseBorder = tradingColors.subtleBorder,
              accent = MaterialTheme.colorScheme.primary,
              accentAlpha = 0.18f,
              isLight = isLight,
            ),
        ),
      modifier =
        Modifier.widthIn(max = 320.dp)
          .fillMaxWidth()
          .shadow(
            elevation = if (isLight) 10.dp else 18.dp,
            shape = RoundedCornerShape(28.dp),
            ambientColor = Color.Black.copy(alpha = if (isLight) 0.12f else 0.45f),
            spotColor = Color.Black.copy(alpha = if (isLight) 0.14f else 0.50f),
          )
          .clip(RoundedCornerShape(28.dp))
          .liquidGlassSheen(isLight),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IosDockTabItem(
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

        IosDockTabItem(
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
private fun IosDockTabItem(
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
        when {
          selected && isLight -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
          selected && !isLight -> Color.White.copy(alpha = 0.10f)
          else -> Color.Transparent
        },
      animationSpec = spring(stiffness = Spring.StiffnessMedium),
      label = "ios_dock_bg",
    )
  val fg by
    animateColorAsState(
      targetValue =
        when {
          selected && isLight -> MaterialTheme.colorScheme.primary
          selected && !isLight -> MaterialTheme.colorScheme.onSurface
          else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
        },
      animationSpec = spring(stiffness = Spring.StiffnessMedium),
      label = "ios_dock_fg",
    )

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = bg,
    modifier =
      modifier
        .heightIn(min = 50.dp)
        .springPressScale(interactionSource, pressedScale = 0.94f)
        .clip(RoundedCornerShape(18.dp))
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        ),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      BadgedBox(
        badge = {
          if (badgeCount > 0) {
            Badge(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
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
          modifier = Modifier.size(21.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = fg,
        maxLines = 1,
      )
    }
  }
}
