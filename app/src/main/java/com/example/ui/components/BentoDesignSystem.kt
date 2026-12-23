package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.OrderSide
import com.example.ui.theme.LocalTradingColors

/**
 * Builds a smooth opaque diagonal tonal gradient for rounded cards based on an accent color.
 * Keeps contrast readable across all dark and light themes.
 */
fun bentoCardGradient(
  surface: Color,
  accent: Color,
  topAlpha: Float = 0.17f,
  midAlpha: Float = 0.06f,
  endColor: Color = surface,
): Brush =
  Brush.linearGradient(
    colorStops =
      arrayOf(
        0.0f to lerp(surface, accent, topAlpha),
        0.5f to lerp(surface, accent, midAlpha),
        1.0f to endColor,
      ),
  )

/**
 * Builds a subtle diagonal hairline border gradient tinted with the card's contextual accent.
 */
fun bentoBorderGradient(
  baseBorder: Color,
  accent: Color,
  accentAlpha: Float = 0.48f,
): Brush =
  Brush.linearGradient(
    colors = listOf(accent.copy(alpha = accentAlpha), baseBorder.copy(alpha = 0.38f)),
  )

/**
 * Builds a soft diagonal tonal gradient for compact metric pills and badges.
 */
fun bentoPillGradient(
  container: Color,
  accent: Color,
  startAlpha: Float = 0.24f,
  endAlpha: Float = 0.06f,
): Brush =
  Brush.linearGradient(
    colors = listOf(lerp(container, accent, startAlpha), lerp(container, accent, endAlpha)),
  )

/**
 * High-contrast twin-pill BUY / SELL segmented switch inspired by the matte bento aesthetic.
 */
@Composable
fun BentoPairedSideSwitch(
  selectedSide: OrderSide,
  onSideSelected: (OrderSide) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    OrderSide.entries.forEach { side ->
      val selected = side == selectedSide
      val targetBg =
        if (selected) MaterialTheme.colorScheme.onBackground
        else MaterialTheme.colorScheme.surface
      val targetFg =
        if (selected) MaterialTheme.colorScheme.background
        else MaterialTheme.colorScheme.onSurfaceVariant
      val bg by animateColorAsState(targetBg, spring(stiffness = Spring.StiffnessMediumLow), label = "bento_side_bg")
      val fg by animateColorAsState(targetFg, spring(stiffness = Spring.StiffnessMediumLow), label = "bento_side_fg")
      val dotColor = if (side == OrderSide.BUY) tradingColors.profit else tradingColors.loss

      Surface(
        shape = CircleShape,
        color = bg,
        border =
          if (selected) null
          else BorderStroke(1.dp, tradingColors.subtleBorder.copy(alpha = 0.55f)),
        modifier =
          Modifier.weight(1f)
            .heightIn(min = 50.dp)
            .clip(CircleShape)
            .clickable {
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
          Box(
            modifier =
              Modifier.size(8.dp)
                .background(
                  color = if (selected) dotColor else dotColor.copy(alpha = 0.55f),
                  shape = CircleShape,
                )
          )
          Spacer(modifier = Modifier.size(8.dp))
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
 * Floating rounded pill bottom dock adapted cleanly to the app's 2 real tabs (Operar / Posiciones).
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

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 24.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(32.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, tradingColors.subtleBorder.copy(alpha = 0.6f)),
      modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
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
  val bg by
    animateColorAsState(
      targetValue =
        if (selected) MaterialTheme.colorScheme.primary
        else Color.Transparent,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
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
        .clip(CircleShape)
        .clickable(onClick = onClick),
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
