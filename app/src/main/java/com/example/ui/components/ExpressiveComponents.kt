package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.QuoteStreamStatus
import com.example.domain.model.AccountInfo
import com.example.domain.model.EquityEventType
import com.example.domain.model.EquityPoint
import com.example.domain.model.Instrument
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.LimitCalculation
import com.example.domain.model.LiveCapitalSummary
import com.example.domain.model.OrbBoxState
import com.example.domain.model.OrderExecutionState
import com.example.domain.model.OrderSide
import com.example.domain.model.QuoteTick
import com.example.domain.model.TickDirection
import com.example.domain.model.TpExecutionMode
import com.example.domain.model.TradeCalculator
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoNumericStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun TradingHeader(
  activeAccount: AccountInfo?,
  accounts: List<AccountInfo>,
  hasCredentials: Boolean,
  isRefreshing: Boolean,
  accountError: String?,
  onSelectAccount: (String) -> Unit,
  onRefreshBalance: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  var showAccountMenu by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
          }
        }
        Column {
          Text(
            text = stringResource(R.string.header_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "QuickTrade • LIMIT",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      FilledTonalIconButton(
        onClick = onOpenSettings,
        colors =
          IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
          ),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Settings,
          contentDescription = stringResource(R.string.settings_desc),
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Box(modifier = Modifier.fillMaxWidth()) {
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tradingColors.subtleBorder.copy(alpha = 0.65f)),
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = hasCredentials) {
              if (accounts.size > 1) showAccountMenu = true else onRefreshBalance()
            }
            .testTag("balance_header_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (activeAccount != null) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(8.dp)
                      .background(tradingColors.profit, CircleShape)
                )
                Text(
                  text = "${stringResource(R.string.balance_label)} • ${activeAccount.reality}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = TradeCalculator.formatBalance(activeAccount.balance, activeAccount.currency),
                style =
                  MonoNumericStyle.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            if (accounts.size > 1) {
              Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.balance_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "$0.00",
                style =
                  MonoNumericStyle.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            if (isRefreshing) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
              )
            } else if (accounts.size > 1) {
              Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      DropdownMenu(
        expanded = showAccountMenu,
        onDismissRequest = { showAccountMenu = false },
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        accounts.forEach { account ->
          DropdownMenuItem(
            text = {
              Text(
                text =
                  "${account.reality} (${account.login}) • ${TradeCalculator.formatBalance(account.balance, account.currency)}",
                color = MaterialTheme.colorScheme.onSurface,
              )
            },
            onClick = {
              onSelectAccount(account.login)
              showAccountMenu = false
            },
          )
        }
      }
    }
  }
}

@Composable
fun LiveEquityCurveCard(
  equityHistory: List<EquityPoint>,
  capitalSummary: LiveCapitalSummary,
  hasCredentials: Boolean,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val primaryColor = MaterialTheme.colorScheme.primary
  val surfaceColor = MaterialTheme.colorScheme.surface
  val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
  val textMeasurer = rememberTextMeasurer()

  val displayPoints =
    remember(equityHistory, capitalSummary.totalCapital, capitalSummary.balance, hasCredentials) {
      if (!hasCredentials || (equityHistory.isEmpty() && capitalSummary.totalCapital <= 0.0)) {
        emptyList()
      } else if (equityHistory.isEmpty()) {
        listOf(
          EquityPoint(
            timestampMillis = System.currentTimeMillis(),
            totalCapital = capitalSummary.totalCapital,
            balance = capitalSummary.balance,
          )
        )
      } else {
        val last = equityHistory.last()
        if (abs(last.totalCapital - capitalSummary.totalCapital) > 0.005) {
          equityHistory.dropLast(1) + last.copy(totalCapital = capitalSummary.totalCapital)
        } else {
          equityHistory
        }
      }
    }

  val startCapital = displayPoints.firstOrNull()?.totalCapital ?: capitalSummary.totalCapital
  val endCapital = displayPoints.lastOrNull()?.totalCapital ?: capitalSummary.totalCapital
  val periodDelta = endCapital - startCapital
  val isUp = periodDelta >= -0.005
  val curveColor =
    if (!hasCredentials || displayPoints.isEmpty()) primaryColor
    else if (isUp) tradingColors.profit
    else tradingColors.loss

  val animatedCapital by
    animateFloatAsState(
      targetValue = endCapital.toFloat(),
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "equity_curve_live_val",
    )

  val sweepProgress = remember { Animatable(0f) }
  LaunchedEffect(displayPoints.size > 1) {
    if (displayPoints.size > 1 && sweepProgress.value < 0.99f) {
      sweepProgress.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
    } else if (displayPoints.size <= 1) {
      sweepProgress.snapTo(1f)
    }
  }

  val hasDeposits = remember(displayPoints) { displayPoints.any { it.eventType == EquityEventType.DEPOSIT } }
  val hasWithdrawals = remember(displayPoints) { displayPoints.any { it.eventType == EquityEventType.WITHDRAWAL } }
  val currencySymbol =
    when (capitalSummary.currency.uppercase(Locale.US)) {
      "EUR" -> "€"
      "GBP" -> "£"
      "JPY" -> "¥"
      else -> "$"
    }
  val labelStyle = MonoNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold)

  Surface(
    shape = RoundedCornerShape(28.dp),
    color = surfaceColor,
    border = BorderStroke(1.dp, tradingColors.subtleBorder.copy(alpha = 0.65f)),
    modifier = modifier.fillMaxWidth().testTag("live_equity_curve_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ShowChart,
              contentDescription = null,
              tint = curveColor,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.equity_curve_title),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (hasCredentials) {
              Surface(
                shape = CircleShape,
                color = curveColor.copy(alpha = 0.14f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Box(modifier = Modifier.size(6.dp).background(curveColor, CircleShape))
                  Text(
                    text = "En vivo",
                    style = MaterialTheme.typography.labelSmall,
                    color = curveColor,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 2.dp),
          ) {
            Text(
              text =
                if (hasCredentials) {
                  TradeCalculator.formatBalance(animatedCapital.toDouble(), capitalSummary.currency)
                } else {
                  "$0.00"
                },
              style = MonoNumericStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (hasCredentials && displayPoints.size >= 2) {
              val pct =
                if (abs(startCapital) > 0.01) (periodDelta / abs(startCapital)) * 100.0 else 0.0
              Text(
                text =
                  "${TradeCalculator.formatCurrencySigned(periodDelta, isUp, currencySymbol)} (${String.format(Locale.US, "%+.2f%%", pct)})",
                style = MonoNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = curveColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (hasDeposits || hasWithdrawals) {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (hasDeposits) {
              Surface(
                shape = CircleShape,
                color = tradingColors.profitContainer.copy(alpha = 0.75f),
              ) {
                Text(
                  text = "+Dep",
                  style = MaterialTheme.typography.labelSmall,
                  color = tradingColors.onProfitContainer,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
            if (hasWithdrawals) {
              Surface(
                shape = CircleShape,
                color = tradingColors.lossContainer.copy(alpha = 0.75f),
              ) {
                Text(
                  text = "-Ret",
                  style = MaterialTheme.typography.labelSmall,
                  color = tradingColors.onLossContainer,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }
        }
      }

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(98.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center,
      ) {
        if (!hasCredentials || displayPoints.isEmpty()) {
          Text(
            text = "Conecta tu cuenta para seguir tu capital en tiempo real",
            style = MaterialTheme.typography.bodySmall,
            color = onSurfaceVariant,
          )
        } else {
          val profitColor = tradingColors.profit
          val lossColor = tradingColors.loss
          val gridColor = tradingColors.subtleBorder.copy(alpha = 0.26f)

          Canvas(
            modifier =
              Modifier.fillMaxSize().padding(start = 8.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
          ) {
            val axisWidth = 58.dp.toPx()
            val chartW = (size.width - axisWidth).coerceAtLeast(32f)
            val chartH = size.height.coerceAtLeast(24f)

            val values = displayPoints.map { it.totalCapital }
            val minVal = values.min()
            val maxVal = values.max()
            val rawSpan = maxVal - minVal
            val minDisplaySpan = max(abs(endCapital) * 0.0025, 1.0)
            val effectiveSpan = max(rawSpan, minDisplaySpan)
            val center = (maxVal + minVal) / 2.0
            val paddedMin =
              if (rawSpan < minDisplaySpan) center - effectiveSpan * 0.55
              else minVal - effectiveSpan * 0.18
            val paddedMax =
              if (rawSpan < minDisplaySpan) center + effectiveSpan * 0.55
              else maxVal + effectiveSpan * 0.18
            val totalSpan = (paddedMax - paddedMin).coerceAtLeast(1e-6)

            fun valToY(v: Double): Float {
              val norm = ((v - paddedMin) / totalSpan).toFloat().coerceIn(0f, 1f)
              return chartH - norm * chartH
            }

            // Grid lines + right-axis capital ticks
            val gridSteps = 2
            for (step in 0..gridSteps) {
              val frac = step.toFloat() / gridSteps.toFloat()
              val y = chartH * frac
              val levelVal = paddedMax - (totalSpan * frac)
              drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(chartW, y),
                strokeWidth = 1.dp.toPx(),
              )
              val labelText = "$currencySymbol${String.format(Locale.US, "%.0f", levelVal)}"
              val measured =
                textMeasurer.measure(
                  text = labelText,
                  style = labelStyle.copy(color = onSurfaceVariant),
                )
              drawText(
                textLayoutResult = measured,
                topLeft =
                  Offset(
                    x = chartW + 6.dp.toPx(),
                    y = (y - measured.size.height / 2f).coerceIn(0f, chartH - measured.size.height),
                  ),
              )
            }

            // Build coordinates
            val coords =
              if (displayPoints.size == 1) {
                val y = valToY(displayPoints.first().totalCapital)
                listOf(Offset(0f, y), Offset(chartW, y))
              } else {
                val stepX = chartW / (displayPoints.size - 1).coerceAtLeast(1)
                displayPoints.mapIndexed { idx, pt ->
                  Offset(x = idx * stepX, y = valToY(pt.totalCapital))
                }
              }

            // Baseline reference dashed line at starting capital
            val baseY = valToY(startCapital)
            drawLine(
              color = onSurfaceVariant.copy(alpha = 0.35f),
              start = Offset(0f, baseY),
              end = Offset(chartW, baseY),
              strokeWidth = 1.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
            )

            // Smooth cubic bezier curve + vertical area fill clipped to sweepProgress
            val linePath = Path()
            val fillPath = Path()
            coords.forEachIndexed { idx, pt ->
              if (idx == 0) {
                linePath.moveTo(pt.x, pt.y)
                fillPath.moveTo(pt.x, chartH)
                fillPath.lineTo(pt.x, pt.y)
              } else {
                val prev = coords[idx - 1]
                val midX = (prev.x + pt.x) / 2f
                linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
              }
            }
            fillPath.lineTo(coords.last().x, chartH)
            fillPath.close()

            val revealRight = (chartW + 8.dp.toPx()) * sweepProgress.value
            clipRect(right = revealRight) {
              drawPath(
                path = fillPath,
                brush =
                  Brush.verticalGradient(
                    colors = listOf(curveColor.copy(alpha = 0.30f), curveColor.copy(alpha = 0.02f)),
                    startY = 0f,
                    endY = chartH,
                  ),
              )
              drawPath(
                path = linePath,
                color = curveColor,
                style =
                  Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                  ),
              )

              // Deposit & withdrawal event markers
              if (displayPoints.size > 1) {
                displayPoints.forEachIndexed { idx, pt ->
                  if (pt.eventType == EquityEventType.DEPOSIT || pt.eventType == EquityEventType.WITHDRAWAL) {
                    val centerPt = coords[idx]
                    val markerColor =
                      if (pt.eventType == EquityEventType.DEPOSIT) profitColor else lossColor
                    drawCircle(
                      color = markerColor.copy(alpha = 0.24f),
                      radius = 8.dp.toPx(),
                      center = centerPt,
                    )
                    drawCircle(
                      color = markerColor,
                      radius = 4.2.dp.toPx(),
                      center = centerPt,
                    )
                    drawCircle(
                      color = surfaceColor,
                      radius = 1.6.dp.toPx(),
                      center = centerPt,
                    )
                  }
                }
              }

              // Live endpoint halo + dot
              val tip = coords.last()
              drawCircle(
                color = curveColor.copy(alpha = 0.24f),
                radius = 7.5.dp.toPx(),
                center = tip,
              )
              drawCircle(
                color = curveColor,
                radius = 4.dp.toPx(),
                center = tip,
              )
              drawCircle(
                color = surfaceColor,
                radius = 1.6.dp.toPx(),
                center = tip,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun categoryAccentColor(category: InstrumentCategory): Color {
  val tradingColors = LocalTradingColors.current
  return when (category) {
    InstrumentCategory.CRYPTO -> MaterialTheme.colorScheme.primary
    InstrumentCategory.FOREX -> MaterialTheme.colorScheme.secondary
    InstrumentCategory.INDICES -> tradingColors.profit
    InstrumentCategory.COMMODITIES -> MaterialTheme.colorScheme.tertiary
    InstrumentCategory.EQUITIES -> MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
    InstrumentCategory.ALL,
    InstrumentCategory.FAVORITES,
    InstrumentCategory.OTHER -> MaterialTheme.colorScheme.onSurfaceVariant
  }
}

@Composable
private fun ShimmerInstrumentPlaceholder() {
  val transition = rememberInfiniteTransition(label = "shimmer")
  val shift by
    transition.animateFloat(
      initialValue = -200f,
      targetValue = 600f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1100),
          repeatMode = RepeatMode.Restart,
        ),
      label = "shimmer_shift",
    )
  val base = MaterialTheme.colorScheme.surfaceVariant
  val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
  val brush =
    Brush.linearGradient(
      colors = listOf(base, highlight, base),
      start = Offset(shift, 0f),
      end = Offset(shift + 220f, 80f),
    )

  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Box(modifier = Modifier.width(96.dp).height(18.dp).clip(CircleShape).background(brush))
      Box(modifier = Modifier.width(56.dp).height(18.dp).clip(CircleShape).background(brush))
    }
    Box(modifier = Modifier.width(170.dp).height(12.dp).clip(CircleShape).background(brush))
  }
}

@Composable
fun InstrumentSelectorPill(
  selectedInstrument: Instrument?,
  isFavorite: Boolean,
  isLoading: Boolean,
  errorMessage: String?,
  onOpenPicker: () -> Unit,
  onToggleFavorite: () -> Unit,
  onRetryLoad: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current

  Surface(
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, tradingColors.subtleBorder.copy(alpha = 0.65f)),
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(28.dp))
        .clickable {
          if (selectedInstrument == null && errorMessage != null) onRetryLoad() else onOpenPicker()
        }
        .testTag("instrument_selector_button"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      if (isLoading && selectedInstrument == null) {
        ShimmerInstrumentPlaceholder()
      } else if (selectedInstrument == null) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.padding(vertical = 8.dp).weight(1f),
        ) {
          Text(
            text = errorMessage ?: stringResource(R.string.select_instrument),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = onRetryLoad,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Reintentar",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      } else {
        val catColor = categoryAccentColor(selectedInstrument.category)
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = selectedInstrument.symbol,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              shape = CircleShape,
              color = catColor.copy(alpha = 0.16f),
            ) {
              Text(
                text = selectedInstrument.category.label,
                style = MaterialTheme.typography.labelSmall,
                color = catColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = selectedInstrument.name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onToggleFavorite()
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("favorite_toggle_button"),
          ) {
            Icon(
              imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
              contentDescription = stringResource(R.string.favorite_toggle_desc),
              tint =
                if (isFavorite) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = stringResource(R.string.select_instrument),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 10.dp),
          )
        }
      }
    }
  }
}

@Composable
fun LiveQuoteDisplay(
  instrument: Instrument?,
  quote: QuoteTick?,
  streamStatus: QuoteStreamStatus,
  onUsePrice: (Double) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current

  val statusLabel =
    when (streamStatus) {
      QuoteStreamStatus.LIVE -> "En vivo"
      QuoteStreamStatus.CONNECTING -> "Conectando…"
      QuoteStreamStatus.RECONNECTING -> "Reconectando…"
      QuoteStreamStatus.DISCONNECTED -> "Sin conexión"
    }

  val priceText =
    if (instrument != null && quote != null) instrument.formatPrice(quote.bid) else "—"
  val direction = quote?.bidDirection ?: TickDirection.NEUTRAL
  val directionColor =
    when (direction) {
      TickDirection.UP -> tradingColors.profit
      TickDirection.DOWN -> tradingColors.loss
      TickDirection.NEUTRAL -> MaterialTheme.colorScheme.onSurface
    }

  val flashAlpha = remember { Animatable(0f) }
  LaunchedEffect(priceText) {
    if (priceText != "—" && direction != TickDirection.NEUTRAL) {
      flashAlpha.snapTo(0.24f)
      flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 320))
    }
  }

  val flashTint =
    when (direction) {
      TickDirection.UP -> tradingColors.profit
      TickDirection.DOWN -> tradingColors.loss
      TickDirection.NEUTRAL -> MaterialTheme.colorScheme.primary
    }

  Surface(
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (direction != TickDirection.NEUTRAL) {
            flashTint.copy(alpha = (0.35f + flashAlpha.value * 2f).coerceAtMost(0.9f))
          } else {
            tradingColors.subtleBorder.copy(alpha = 0.65f)
          },
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 72.dp)
        .clip(RoundedCornerShape(28.dp))
        .clickable(enabled = quote != null) {
          quote?.let {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onUsePrice(it.bid)
          }
        }
        .testTag("live_price_card"),
  ) {
    Box(modifier = Modifier.background(flashTint.copy(alpha = flashAlpha.value))) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier.size(7.dp)
                  .background(
                    color =
                      if (streamStatus == QuoteStreamStatus.LIVE) tradingColors.profit
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = CircleShape,
                  )
            )
            Text(
              text = "Precio • $statusLabel",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = priceText,
              style = MonoNumericStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
              color = directionColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (direction != TickDirection.NEUTRAL) {
              Icon(
                imageVector =
                  if (direction == TickDirection.UP) Icons.AutoMirrored.Rounded.TrendingUp
                  else Icons.AutoMirrored.Rounded.TrendingDown,
                contentDescription = null,
                tint = directionColor,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        if (quote != null) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
          ) {
            Text(
              text = "Fijar",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun SideTogglePill(
  selectedSide: OrderSide,
  onSideSelected: (OrderSide) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current

  val indicatorBg by
    animateColorAsState(
      targetValue =
        if (selectedSide == OrderSide.BUY) tradingColors.profitContainer
        else tradingColors.lossContainer,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "side_indicator_bg",
    )

  Surface(
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, tradingColors.subtleBorder.copy(alpha = 0.65f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(5.dp)) {
      val gap = 6.dp
      val pillWidth = ((maxWidth - gap) / 2f).coerceAtLeast(0.dp)
      val indicatorOffset by
        animateDpAsState(
          targetValue = if (selectedSide == OrderSide.BUY) 0.dp else pillWidth + gap,
          animationSpec =
            spring(
              dampingRatio = Spring.DampingRatioMediumBouncy,
              stiffness = Spring.StiffnessMediumLow,
            ),
          label = "side_indicator_offset",
        )

      Box(
        modifier =
          Modifier.offset(x = indicatorOffset)
            .width(pillWidth)
            .height(48.dp)
            .clip(CircleShape)
            .background(indicatorBg)
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gap),
      ) {
        OrderSide.entries.forEach { side ->
          val selected = side == selectedSide
          val targetText =
            when {
              selected && side == OrderSide.BUY -> tradingColors.profit
              selected && side == OrderSide.SELL -> tradingColors.loss
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
          val fgColor by animateColorAsState(targetText, spring(), label = "side_fg")

          Box(
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .clickable {
                  if (!selected) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSideSelected(side)
                  }
                }
                .testTag(if (side == OrderSide.BUY) "side_buy_button" else "side_sell_button"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = side.label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = fgColor,
            )
          }
        }
      }
    }
  }
}

@Composable
fun EntryAndLevelsCard(
  instrument: Instrument?,
  activeQuote: QuoteTick?,
  autoStopLossPrice: Double?,
  entryPriceText: String,
  stopLossText: String,
  ratioPercent: Double,
  lotSize: Double,
  tpExecutionMode: TpExecutionMode,
  calculation: LimitCalculation,
  onEntryPriceChange: (String) -> Unit,
  onStopLossChange: (String) -> Unit,
  onResetStopLossToAuto: () -> Unit,
  onTpExecutionModeChange: (TpExecutionMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val ratioFormatted =
    String.format(Locale.US, "%.2f", ratioPercent).trimEnd('0').trimEnd('.')
  val supportsPartialChoice = lotSize > 0.02 + 1e-9

  val parsedEntry = entryPriceText.toDoubleOrNull()
  val parsedSl = stopLossText.toDoubleOrNull()

  val entryValidationError: String?
  val pendingTypeHint: String?
  if (instrument != null && activeQuote != null && parsedEntry != null && parsedEntry > 0.0) {
    val roundedEntry = instrument.roundPrice(parsedEntry)
    val minDist = instrument.minStopDistance()
    val refPrice = if (calculation.side == OrderSide.BUY) activeQuote.ask else activeQuote.bid
    val tooClose = abs(roundedEntry - refPrice) < minDist
    if (tooClose) {
      entryValidationError =
        "Muy cerca del precio actual (${instrument.formatPrice(refPrice)}). Respeta la distancia mínima (stopsLevel)."
      pendingTypeHint = null
    } else {
      entryValidationError = null
      pendingTypeHint =
        when {
          calculation.side == OrderSide.BUY && roundedEntry > activeQuote.ask ->
            "Entry encima del mercado: SimpleFX lo toma como pendiente Buy Stop (Buy Limit es debajo)."
          calculation.side == OrderSide.SELL && roundedEntry < activeQuote.bid ->
            "Entry debajo del mercado: SimpleFX lo toma como pendiente Sell Stop (Sell Limit es encima)."
          else -> null
        }
    }
  } else {
    entryValidationError = null
    pendingTypeHint = null
  }

  val slValidationError: String? =
    if (parsedSl != null) {
      when {
        parsedSl <= 0.0 -> "El Stop Loss debe ser mayor a 0."
        parsedEntry != null && parsedEntry > 0.0 -> {
          val sideMismatch =
            when (calculation.side) {
              OrderSide.BUY -> parsedSl >= parsedEntry
              OrderSide.SELL -> parsedSl <= parsedEntry
            }
          when {
            sideMismatch && calculation.side == OrderSide.BUY ->
              "En LONG, el Stop Loss debe ser menor al Entry Point."
            sideMismatch && calculation.side == OrderSide.SELL ->
              "En SHORT, el Stop Loss debe ser mayor al Entry Point."
            instrument != null && instrument.roundPrice(parsedSl) == instrument.roundPrice(parsedEntry) ->
              "El Stop Loss está demasiado cerca del Entry Point."
            !calculation.isValid && calculation.takeProfit <= 0.0 ->
              "La distancia al SL hace que el Take Profit 1:$ratioFormatted sea <= 0."
            else -> null
          }
        }
        else -> null
      }
    } else {
      null
    }

  val autoSlFormatted =
    if (instrument != null && autoStopLossPrice != null && autoStopLossPrice > 0.0) {
      instrument.formatPrice(autoStopLossPrice)
    } else {
      null
    }
  val showAutoSlPill =
    autoSlFormatted != null && stopLossText != autoSlFormatted

  val isLightEntry = isCurrentThemeLight()
  val sideAccent = if (calculation.side == OrderSide.BUY) tradingColors.profit else tradingColors.loss
  Surface(
    shape = RoundedCornerShape(30.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        width = 1.2.dp,
        brush = bentoBorderGradient(tradingColors.subtleBorder, sideAccent, accentAlpha = 0.62f, isLight = isLightEntry),
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .liquidGlassCard(
          shape = RoundedCornerShape(30.dp),
          surface = MaterialTheme.colorScheme.surface,
          accent = sideAccent,
          isLight = isLightEntry,
          topAlpha = 0.20f,
          midAlpha = 0.07f,
        ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 15.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      OutlinedTextField(
        value = entryPriceText,
        onValueChange = onEntryPriceChange,
        label = { Text(stringResource(R.string.entry_point_label)) },
        placeholder = {
          Text(
            text = "0.00",
            style = MonoNumericStyle,
          )
        },
        textStyle = MonoNumericStyle.copy(fontSize = 21.sp, fontWeight = FontWeight.ExtraBold),
        singleLine = true,
        isError = entryValidationError != null,
        supportingText =
          (entryValidationError ?: pendingTypeHint)?.let { note ->
            {
              Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color =
                  if (entryValidationError != null) MaterialTheme.colorScheme.error
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(22.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = tradingColors.subtleBorder.copy(alpha = 0.55f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f),
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            cursorColor = MaterialTheme.colorScheme.primary,
          ),
        trailingIcon = {
          if (entryPriceText.isNotEmpty()) {
            IconButton(
              onClick = { onEntryPriceChange("") },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Limpiar Entry Point",
              )
            }
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("entry_point_input"),
      )

      OutlinedTextField(
        value = stopLossText,
        onValueChange = onStopLossChange,
        label = { Text(stringResource(R.string.stop_loss_label)) },
        placeholder = {
          Text(
            text = autoSlFormatted ?: "0.00",
            style = MonoNumericStyle,
          )
        },
        textStyle = MonoNumericStyle.copy(fontSize = 21.sp, fontWeight = FontWeight.ExtraBold),
        singleLine = true,
        isError = slValidationError != null,
        supportingText =
          slValidationError?.let { note ->
            {
              Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
          },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(22.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = tradingColors.loss,
            unfocusedBorderColor = tradingColors.subtleBorder.copy(alpha = 0.55f),
            focusedContainerColor = tradingColors.lossContainer.copy(alpha = 0.24f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f),
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedLabelColor = tradingColors.loss,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            cursorColor = tradingColors.loss,
          ),
        trailingIcon = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(end = 4.dp),
          ) {
            if (showAutoSlPill) {
              Surface(
                shape = CircleShape,
                color = tradingColors.lossContainer.copy(alpha = 0.65f),
                modifier =
                  Modifier.clip(CircleShape)
                    .clickable { onResetStopLossToAuto() }
                    .minimumInteractiveComponentSize()
                    .testTag("stop_loss_auto_button"),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Text(
                    text = stringResource(R.string.stop_loss_auto_cta),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tradingColors.onLossContainer,
                  )
                }
              }
            }
            if (stopLossText.isNotEmpty()) {
              IconButton(
                onClick = { onStopLossChange("") },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("stop_loss_clear_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Limpiar Stop Loss",
                )
              }
            }
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("stop_loss_input"),
      )

      if (supportsPartialChoice) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.tp_execution_mode_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TpExecutionMode.entries.forEach { mode ->
              val selected = mode == tpExecutionMode
              Surface(
                shape = CircleShape,
                color =
                  if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border =
                  BorderStroke(
                    width = if (selected) 1.4.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else tradingColors.subtleBorder.copy(alpha = 0.45f),
                  ),
                modifier =
                  Modifier.weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable { onTpExecutionModeChange(mode) }
                    .testTag(
                      if (mode == TpExecutionMode.AUTO_CLOSE) "tp_mode_auto" else "tp_mode_alert"
                    ),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  if (mode == TpExecutionMode.ALERT_ONLY) {
                    Icon(
                      imageVector = Icons.Rounded.NotificationsActive,
                      contentDescription = null,
                      tint =
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                  }
                  Text(
                    text = mode.shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
          Text(
            text =
              if (tpExecutionMode == TpExecutionMode.ALERT_ONLY) {
                "Al tocar el TP 1:1 recibirás una alerta para cerrar completo o sacar parcial (sin cierre automático)."
              } else {
                "El broker cerrará todo el lote automáticamente al llegar al TP 1:1 (y recibirás notificación)."
              },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      val tpSubtitle =
        when {
          supportsPartialChoice && tpExecutionMode == TpExecutionMode.ALERT_ONLY && calculation.isValid -> {
            val dist = abs(calculation.takeProfit - calculation.entryPrice)
            "Solo alerta • Δ ${instrument?.formatPrice(dist) ?: String.format(Locale.US, "%.4f", dist)}"
          }
          supportsPartialChoice && tpExecutionMode == TpExecutionMode.ALERT_ONLY ->
            "Solo alerta • Gestión"
          calculation.isValid -> {
            val dist = abs(calculation.takeProfit - calculation.entryPrice)
            "Calculado 1:$ratioFormatted • Δ ${instrument?.formatPrice(dist) ?: String.format(Locale.US, "%.4f", dist)}"
          }
          else -> "Ingresa Entry y Stop Loss"
        }

      AutoLevelPill(
        title = stringResource(R.string.take_profit_label),
        valueText =
          if (calculation.isValid) {
            instrument?.formatPrice(calculation.takeProfit)
              ?: String.format(Locale.US, "%.4f", calculation.takeProfit)
          } else {
            "—"
          },
        subtitleText = tpSubtitle,
        accentColor = tradingColors.profit,
        containerColor = tradingColors.profitContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth().testTag("take_profit_display"),
      )

      RiskRewardPositionBar(
        side = calculation.side,
        isValid = calculation.isValid,
      )
    }
  }
}

@Composable
private fun RiskRewardPositionBar(
  side: OrderSide,
  isValid: Boolean,
) {
  val tradingColors = LocalTradingColors.current
  val leftColor by
    animateColorAsState(
      targetValue =
        when {
          !isValid -> MaterialTheme.colorScheme.surfaceVariant
          side == OrderSide.BUY -> tradingColors.loss
          else -> tradingColors.profit
        },
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "rr_left_color",
    )
  val rightColor by
    animateColorAsState(
      targetValue =
        when {
          !isValid -> MaterialTheme.colorScheme.surfaceVariant
          side == OrderSide.BUY -> tradingColors.profit
          else -> tradingColors.loss
        },
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "rr_right_color",
    )

  val leftLabel = if (side == OrderSide.BUY) "SL" else "TP"
  val rightLabel = if (side == OrderSide.BUY) "TP" else "SL"

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(7.dp),
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().height(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Box(
          modifier =
            Modifier.weight(1f)
              .height(7.dp)
              .background(
                Brush.horizontalGradient(
                  colors =
                    listOf(
                      leftColor.copy(alpha = if (isValid) 0.95f else 0.45f),
                      leftColor.copy(alpha = if (isValid) 0.42f else 0.25f),
                    ),
                ),
              )
        )
        Box(
          modifier =
            Modifier.weight(1f)
              .height(7.dp)
              .background(
                Brush.horizontalGradient(
                  colors =
                    listOf(
                      rightColor.copy(alpha = if (isValid) 0.42f else 0.25f),
                      rightColor.copy(alpha = if (isValid) 0.95f else 0.45f),
                    ),
                ),
              )
        )
      }

      // Luminous center Entry fulcrum beacon
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(16.dp)
            .clip(CircleShape)
            .background(
              if (isValid) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
              else Color.Transparent
            ),
      ) {
        Box(
          modifier =
            Modifier.size(10.dp)
              .clip(CircleShape)
              .background(
                if (isValid) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline
              )
        )
        if (isValid) {
          Box(
            modifier =
              Modifier.size(4.dp)
                .clip(CircleShape)
                .background(Color.White)
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = leftLabel,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
        fontWeight = FontWeight.Bold,
        color = if (isValid) leftColor else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "ENTRY",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
        fontWeight = FontWeight.ExtraBold,
        color =
          if (isValid) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = rightLabel,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
        fontWeight = FontWeight.Bold,
        color = if (isValid) rightColor else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun AutoLevelPill(
  title: String,
  valueText: String,
  subtitleText: String?,
  accentColor: Color,
  containerColor: Color,
  modifier: Modifier = Modifier,
) {
  val isLightPill = isCurrentThemeLight()
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        width = 1.1.dp,
        brush = bentoBorderGradient(MaterialTheme.colorScheme.outlineVariant, accentColor, accentAlpha = 0.68f, isLight = isLightPill),
      ),
    modifier =
      modifier
        .clip(RoundedCornerShape(24.dp))
        .background(
          brush =
            bentoPillGradient(
              container = containerColor,
              accent = accentColor,
              startAlpha = 0.36f,
              endAlpha = 0.08f,
              glassOpacity = if (isLightPill) 0.80f else 0.64f,
            ),
        )
        .liquidGlassSheen(isLightPill),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.width(4.dp)
            .height(38.dp)
            .clip(CircleShape)
            .background(
              Brush.verticalGradient(
                colors = listOf(accentColor, accentColor.copy(alpha = 0.32f)),
              ),
            )
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = title.uppercase(Locale.US),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.7.sp),
          color = accentColor,
          fontWeight = FontWeight.ExtraBold,
        )
        AnimatedContent(
          targetState = valueText,
          transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
          label = "level_value_anim",
        ) { animatedValue ->
          Text(
            text = animatedValue,
            style = MonoNumericStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (!subtitleText.isNullOrBlank()) {
          Text(
            text = subtitleText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun ProfitLossPreviewRow(
  calculation: LimitCalculation,
  currencySymbol: String = "$",
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current

  val lossText =
    if (calculation.isValid) {
      "Pérdida en SL: ${TradeCalculator.formatCurrencySigned(calculation.lossAtSl, isPositive = false, symbol = currencySymbol)}"
    } else {
      "Pérdida en SL: -${currencySymbol}0.00"
    }

  val profitText =
    if (calculation.isValid) {
      "Ganancia en TP: ${TradeCalculator.formatCurrencySigned(calculation.profitAtTp, isPositive = true, symbol = currencySymbol)}"
    } else {
      "Ganancia en TP: +${currencySymbol}0.00"
    }

  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val stackVertically = maxWidth < 340.dp
    if (stackVertically) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PnlPreviewCard(
          fullText = lossText,
          containerColor = tradingColors.lossContainer,
          contentColor = tradingColors.onLossContainer,
          accentColor = tradingColors.loss,
          modifier = Modifier.fillMaxWidth().testTag("loss_preview_card"),
        )
        PnlPreviewCard(
          fullText = profitText,
          containerColor = tradingColors.profitContainer,
          contentColor = tradingColors.onProfitContainer,
          accentColor = tradingColors.profit,
          modifier = Modifier.fillMaxWidth().testTag("profit_preview_card"),
        )
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        PnlPreviewCard(
          fullText = lossText,
          containerColor = tradingColors.lossContainer,
          contentColor = tradingColors.onLossContainer,
          accentColor = tradingColors.loss,
          modifier = Modifier.weight(1f).testTag("loss_preview_card"),
        )
        PnlPreviewCard(
          fullText = profitText,
          containerColor = tradingColors.profitContainer,
          contentColor = tradingColors.onProfitContainer,
          accentColor = tradingColors.profit,
          modifier = Modifier.weight(1f).testTag("profit_preview_card"),
        )
      }
    }
  }
}

@Composable
private fun PnlPreviewCard(
  fullText: String,
  containerColor: Color,
  contentColor: Color,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val parts = fullText.split(": ", limit = 2)
  val title = parts.getOrElse(0) { "" }
  val amount = parts.getOrElse(1) { fullText }

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = containerColor,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = contentColor.copy(alpha = 0.85f),
      )
      AnimatedContent(
        targetState = amount,
        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
        label = "pnl_amount_anim",
      ) { animatedAmount ->
        Text(
          text = animatedAmount,
          style = MonoNumericStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
          color = accentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstrumentPickerBottomSheet(
  instruments: List<Instrument>,
  selectedSymbol: String?,
  favoriteSymbols: Set<String>,
  searchQuery: String,
  selectedCategory: InstrumentCategory,
  onSearchQueryChanged: (String) -> Unit,
  onCategorySelected: (InstrumentCategory) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onSelectInstrument: (Instrument) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp)
    ) {
      Text(
        text = stringResource(R.string.select_instrument),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(12.dp))

      val tradingColors = LocalTradingColors.current
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChanged,
        placeholder = { Text(stringResource(R.string.search_instrument_hint)) },
        leadingIcon = {
          Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
        },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { onSearchQueryChanged("") },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(imageVector = Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
            }
          }
        },
        singleLine = true,
        shape = CircleShape,
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = tradingColors.subtleBorder.copy(alpha = 0.6f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            cursorColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("instrument_search_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        InstrumentCategory.entries.forEach { category ->
          val selected = category == selectedCategory
          FilterChip(
            selected = selected,
            onClick = { onCategorySelected(category) },
            label = { Text(category.label) },
            shape = CircleShape,
            colors =
              FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                labelColor = MaterialTheme.colorScheme.onSurface,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
            border =
              FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = tradingColors.subtleBorder.copy(alpha = 0.45f),
                selectedBorderColor = MaterialTheme.colorScheme.primary,
              ),
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      if (instruments.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().height(200.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "No se encontraron instrumentos",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
          contentPadding = PaddingValues(vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(instruments, key = { it.symbol }) { instrument ->
            val isSelected = instrument.symbol == selectedSymbol
            val isFavorite = instrument.symbol in favoriteSymbols

            Surface(
              shape = RoundedCornerShape(22.dp),
              color =
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(22.dp))
                  .clickable {
                    onSelectInstrument(instrument)
                    onDismiss()
                  },
            ) {
              Row(
                modifier =
                  Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  val rowCatColor = categoryAccentColor(instrument.category)
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = instrument.symbol,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                      shape = CircleShape,
                      color = rowCatColor.copy(alpha = 0.14f),
                    ) {
                      Text(
                        text = instrument.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = rowCatColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }
                  Text(
                    text = instrument.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                IconButton(
                  onClick = { onToggleFavorite(instrument.symbol) },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector =
                      if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = stringResource(R.string.favorite_toggle_desc),
                    tint =
                      if (isFavorite) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderConfirmationDialog(
  instrument: Instrument,
  activeQuote: QuoteTick?,
  calculation: LimitCalculation,
  tpExecutionMode: TpExecutionMode,
  executionState: OrderExecutionState,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current
  val isSubmitting = executionState is OrderExecutionState.Submitting
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isAlertOnlyTp =
    calculation.lotSize > 0.02 + 1e-9 && tpExecutionMode == TpExecutionMode.ALERT_ONLY
  val limitBoundaryWarning =
    if (activeQuote != null) {
      val minDist = instrument.minStopDistance()
      val roundedEntry = instrument.roundPrice(calculation.entryPrice)
      val refPrice = if (calculation.side == OrderSide.BUY) activeQuote.ask else activeQuote.bid
      if (kotlin.math.abs(roundedEntry - refPrice) < minDist) {
        "Advertencia: El Entry está muy cerca del precio actual (${instrument.formatPrice(refPrice)}) y SimpleFX podría devolver HTTP 409 por stopsLevel."
      } else null
    } else null

  ModalBottomSheet(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.SwapVert,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Column {
          Text(
            text = stringResource(R.string.confirm_order_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${instrument.symbol} • ${calculation.side.label}",
            style = MaterialTheme.typography.labelMedium,
            color =
              if (calculation.side == OrderSide.BUY) tradingColors.profit else tradingColors.loss,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, tradingColors.subtleBorder.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SummaryRow("Entry Point", instrument.formatPrice(calculation.entryPrice), mono = true)
          SummaryRow(
            "Stop Loss (SL)",
            instrument.formatPrice(calculation.stopLoss),
            valueColor = tradingColors.loss,
            mono = true,
          )
          SummaryRow(
            if (isAlertOnlyTp) "TP 1:1 (Solo alerta)" else "Take Profit (TP)",
            instrument.formatPrice(calculation.takeProfit),
            valueColor = tradingColors.profit,
            mono = true,
          )
          SummaryRow(
            "Cantidad (Lote)",
            String.format(Locale.US, "%.2f", calculation.lotSize),
            mono = true,
          )
          HorizontalDivider(color = tradingColors.subtleBorder.copy(alpha = 0.45f))
          SummaryRow(
            "Pérdida en SL",
            TradeCalculator.formatCurrencySigned(calculation.lossAtSl, isPositive = false),
            valueColor = tradingColors.loss,
            mono = true,
          )
          SummaryRow(
            "Ganancia en TP",
            TradeCalculator.formatCurrencySigned(calculation.profitAtTp, isPositive = true),
            valueColor = tradingColors.profit,
            mono = true,
          )
        }
      }

      if (isAlertOnlyTp) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Se enviará con SL en SimpleFX y sin TP automático. Al tocar el 1:1 recibirás una alerta para sacar parciales o cerrar completo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          )
        }
      }

      if (limitBoundaryWarning != null) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = tradingColors.lossContainer.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, tradingColors.loss.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = limitBoundaryWarning,
            style = MaterialTheme.typography.bodySmall,
            color = tradingColors.onLossContainer,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          enabled = !isSubmitting,
          shape = CircleShape,
          modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("cancel_order_button"),
        ) {
          Text(stringResource(R.string.cancel_cta))
        }

        Button(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onConfirm()
          },
          enabled = !isSubmitting,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.weight(1.4f).heightIn(min = 52.dp).testTag("confirm_order_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.confirm_order_cta),
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SummaryRow(
  label: String,
  value: String,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
  mono: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style =
        if (mono) MonoNumericStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold)
        else MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = valueColor,
    )
  }
}
