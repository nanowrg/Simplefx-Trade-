package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.domain.model.QuoteTick
import com.example.domain.model.TickDirection
import com.example.domain.model.TradeCalculator
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoNumericStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

@Composable
fun CompactCapitalEquityCard(
  activeAccount: AccountInfo?,
  accounts: List<AccountInfo>,
  equityHistory: List<EquityPoint>,
  capitalSummary: LiveCapitalSummary,
  hasCredentials: Boolean,
  isRefreshing: Boolean,
  lotSize: Double,
  ratio: Double,
  onSelectAccount: (String) -> Unit,
  onRefreshBalance: () -> Unit,
  onOpenQuickParams: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val primaryColor = MaterialTheme.colorScheme.primary
  val surfaceColor = MaterialTheme.colorScheme.surface
  val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
  var showAccountMenu by remember { mutableStateOf(false) }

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
      label = "compact_equity_val",
    )

  val sweepProgress = remember { Animatable(0f) }
  LaunchedEffect(displayPoints.size > 1) {
    if (displayPoints.size > 1 && sweepProgress.value < 0.99f) {
      sweepProgress.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    } else if (displayPoints.size <= 1) {
      sweepProgress.snapTo(1f)
    }
  }

  val hasDeposits =
    remember(displayPoints) { displayPoints.any { it.eventType == EquityEventType.DEPOSIT } }
  val hasWithdrawals =
    remember(displayPoints) { displayPoints.any { it.eventType == EquityEventType.WITHDRAWAL } }

  val currencySymbol =
    when (capitalSummary.currency.uppercase(Locale.US)) {
      "EUR" -> "€"
      "GBP" -> "£"
      "JPY" -> "¥"
      else -> "$"
    }
  val ratioLabel =
    String.format(Locale.US, "%.2f", ratio).trimEnd('0').trimEnd('.')

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    // Ultra-slim top bar: brand + 1-tap lot/ratio badge + settings icon
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val brandInteraction = isCurrentThemeLight()
        Surface(
          shape = CircleShape,
          color = Color.Transparent,
          border =
            BorderStroke(
              1.dp,
              bentoBorderGradient(
                tradingColors.subtleBorder,
                MaterialTheme.colorScheme.primary,
                accentAlpha = 0.70f,
                isLight = brandInteraction,
              ),
            ),
          modifier =
            Modifier.size(38.dp)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.34f),
                      MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                    ),
                ),
              )
              .liquidGlassSheen(brandInteraction),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Column {
          Text(
            text = stringResource(R.string.header_title),
            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = (-0.4).sp),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }

      val isLight = isCurrentThemeLight()
      val haptics = LocalHapticFeedback.current
      val quickInteraction = remember { MutableInteractionSource() }
      val settingsInteraction = remember { MutableInteractionSource() }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = Color.Transparent,
          border =
            BorderStroke(
              1.dp,
              bentoBorderGradient(tradingColors.subtleBorder, MaterialTheme.colorScheme.primary, accentAlpha = 0.36f, isLight = isLight),
            ),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .springPressScale(quickInteraction, pressedScale = 0.94f)
              .clip(CircleShape)
              .background(
                bentoPillGradient(
                  container = MaterialTheme.colorScheme.surfaceVariant,
                  accent = MaterialTheme.colorScheme.primary,
                  startAlpha = 0.16f,
                  endAlpha = 0.04f,
                  glassOpacity = if (isLight) 0.90f else 0.76f,
                ),
              )
              .liquidGlassSheen(isLight)
              .clickable(interactionSource = quickInteraction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenQuickParams()
              }
              .testTag("quick_params_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "${String.format(Locale.US, "%.2f", lotSize)}L • 1:$ratioLabel",
              style = MonoNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Surface(
          shape = CircleShape,
          color = Color.Transparent,
          border =
            BorderStroke(
              1.dp,
              bentoBorderGradient(tradingColors.subtleBorder, MaterialTheme.colorScheme.primary, accentAlpha = 0.30f, isLight = isLight),
            ),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .size(48.dp)
              .springPressScale(settingsInteraction, pressedScale = 0.92f)
              .clip(CircleShape)
              .background(
                bentoPillGradient(
                  container = MaterialTheme.colorScheme.surface,
                  accent = MaterialTheme.colorScheme.primary,
                  startAlpha = 0.14f,
                  endAlpha = 0.03f,
                  glassOpacity = if (isLight) 0.92f else 0.78f,
                ),
              )
              .liquidGlassSheen(isLight)
              .clickable(interactionSource = settingsInteraction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenSettings()
              }
              .testTag("settings_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.Settings,
              contentDescription = stringResource(R.string.settings_desc),
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(21.dp),
            )
            if (hasCredentials) {
              LivePulseDot(
                color = MaterialTheme.colorScheme.primary,
                dotSize = 6.dp,
                active = true,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 6.dp),
              )
            }
          }
        }
      }
    }

    // Unified Capital + Live Animated Equity Curve Card
    val isLightCard = isCurrentThemeLight()
    Box(modifier = Modifier.fillMaxWidth()) {
      Surface(
        shape = RoundedCornerShape(30.dp),
        color = Color.Transparent,
        border =
          BorderStroke(
            width = 1.2.dp,
            brush = bentoBorderGradient(tradingColors.subtleBorder, curveColor, accentAlpha = 0.68f, isLight = isLightCard),
          ),
        modifier =
          Modifier.fillMaxWidth()
            .liquidPulseHalo(
              color = curveColor,
              cornerRadius = 30.dp,
              enabled = hasCredentials,
              durationMillis = 2700,
              maxSpreadDp = 5.dp,
              maxAlpha = 0.36f,
            )
            .liquidGlassCard(
              shape = RoundedCornerShape(30.dp),
              surface = surfaceColor,
              accent = curveColor,
              isLight = isLightCard,
              topAlpha = 0.26f,
              midAlpha = 0.10f,
            )
            .specularSweep(enabled = hasCredentials, isLight = isLightCard, durationMillis = 4800)
            .clickable(enabled = hasCredentials) {
              if (accounts.size > 1) showAccountMenu = true else onRefreshBalance()
            }
            .testTag("live_equity_curve_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().testTag("balance_header_card"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                LivePulseDot(
                  color = if (hasCredentials) curveColor else onSurfaceVariant.copy(alpha = 0.45f),
                  dotSize = 6.dp,
                  active = hasCredentials,
                )
                Text(
                  text =
                    if (activeAccount != null) {
                      "${stringResource(R.string.total_capital_label)} • ${activeAccount.reality}"
                    } else {
                      stringResource(R.string.total_capital_label)
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = onSurfaceVariant,
                )
                if (activeAccount != null && accounts.size > 1) {
                  Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }

              Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text =
                    if (hasCredentials) {
                      TradeCalculator.formatBalance(
                        animatedCapital.toDouble(),
                        capitalSummary.currency,
                      )
                    } else {
                      "$0.00"
                    },
                  style =
                    MonoNumericStyle.copy(
                      fontSize = 29.sp,
                      fontWeight = FontWeight.ExtraBold,
                      letterSpacing = (-0.8).sp,
                    ),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (hasCredentials && displayPoints.size >= 2) {
                  val pct =
                    if (abs(startCapital) > 0.01) (periodDelta / abs(startCapital)) * 100.0 else 0.0
                  val badgeBg =
                    if (isUp) tradingColors.profitContainer.copy(alpha = 0.85f)
                    else tradingColors.lossContainer.copy(alpha = 0.85f)
                  val badgeFg =
                    if (isUp) tradingColors.onProfitContainer
                    else tradingColors.onLossContainer
                  Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, curveColor.copy(alpha = 0.35f)),
                    modifier =
                      Modifier.padding(bottom = 2.dp)
                        .clip(CircleShape)
                        .background(
                          bentoPillGradient(
                            container = badgeBg,
                            accent = curveColor,
                            startAlpha = 0.24f,
                            endAlpha = 0.06f,
                          ),
                        ),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                      Icon(
                        imageVector =
                          if (isUp) Icons.AutoMirrored.Rounded.TrendingUp
                          else Icons.AutoMirrored.Rounded.TrendingDown,
                        contentDescription = null,
                        tint = curveColor,
                        modifier = Modifier.size(12.dp),
                      )
                      Text(
                        text =
                          "${TradeCalculator.formatCurrencySigned(periodDelta, isUp, currencySymbol)} (${String.format(Locale.US, "%+.2f%%", pct)})",
                        style = MonoNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
              if (isRefreshing && activeAccount == null) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              } else if (hasCredentials && activeAccount != null) {
                Text(
                  text = "Saldo ${TradeCalculator.formatBalance(activeAccount.balance, activeAccount.currency)}",
                  style = MonoNumericStyle.copy(fontSize = 10.sp),
                  color = onSurfaceVariant,
                  maxLines = 1,
                )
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
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = tradingColors.onProfitContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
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
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = tradingColors.onLossContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                      )
                    }
                  }
                }
              }
            }
          }

          // Compact embedded live sparkline
          if (hasCredentials && displayPoints.isNotEmpty()) {
            val profitColor = tradingColors.profit
            val lossColor = tradingColors.loss

            Canvas(
              modifier = Modifier.fillMaxWidth().height(52.dp).padding(vertical = 2.dp)
            ) {
              val chartW = size.width
              val chartH = size.height
              val values = displayPoints.map { it.totalCapital }
              val minVal = values.min()
              val maxVal = values.max()
              val rawSpan = maxVal - minVal
              val minDisplaySpan = max(abs(endCapital) * 0.0025, 1.0)
              val effectiveSpan = max(rawSpan, minDisplaySpan)
              val center = (maxVal + minVal) / 2.0
              val paddedMin =
                if (rawSpan < minDisplaySpan) center - effectiveSpan * 0.55
                else minVal - effectiveSpan * 0.16
              val paddedMax =
                if (rawSpan < minDisplaySpan) center + effectiveSpan * 0.55
                else maxVal + effectiveSpan * 0.16
              val totalSpan = (paddedMax - paddedMin).coerceAtLeast(1e-6)

              fun valToY(v: Double): Float {
                val norm = ((v - paddedMin) / totalSpan).toFloat().coerceIn(0f, 1f)
                return chartH - norm * chartH
              }

              val coords =
                if (displayPoints.size == 1) {
                  val y = valToY(displayPoints.first().totalCapital)
                  listOf(Offset(0f, y), Offset(chartW - 6.dp.toPx(), y))
                } else {
                  val usableW = (chartW - 6.dp.toPx()).coerceAtLeast(12f)
                  val stepX = usableW / (displayPoints.size - 1).coerceAtLeast(1)
                  displayPoints.mapIndexed { idx, pt ->
                    Offset(x = idx * stepX, y = valToY(pt.totalCapital))
                  }
                }

              val baseY = valToY(startCapital)
              drawLine(
                color = onSurfaceVariant.copy(alpha = 0.25f),
                start = Offset(0f, baseY),
                end = Offset(chartW, baseY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
              )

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

              val revealRight = chartW * sweepProgress.value
              clipRect(right = revealRight) {
                drawPath(
                  path = fillPath,
                  brush =
                    Brush.verticalGradient(
                      colors = listOf(curveColor.copy(alpha = 0.36f), curveColor.copy(alpha = 0.04f), Color.Transparent),
                      startY = 0f,
                      endY = chartH,
                    ),
                )
                // Wide ambient neon glow under-stroke
                drawPath(
                  path = linePath,
                  color = curveColor.copy(alpha = 0.32f),
                  style =
                    Stroke(
                      width = 6.5.dp.toPx(),
                      cap = StrokeCap.Round,
                      join = StrokeJoin.Round,
                    ),
                )
                // Crisp luminous core stroke
                drawPath(
                  path = linePath,
                  color = curveColor,
                  style =
                    Stroke(
                      width = 2.3.dp.toPx(),
                      cap = StrokeCap.Round,
                      join = StrokeJoin.Round,
                    ),
                )

                if (displayPoints.size > 1) {
                  displayPoints.forEachIndexed { idx, pt ->
                    if (
                      pt.eventType == EquityEventType.DEPOSIT ||
                        pt.eventType == EquityEventType.WITHDRAWAL
                    ) {
                      val c = coords[idx]
                      val mColor =
                        if (pt.eventType == EquityEventType.DEPOSIT) profitColor else lossColor
                      drawCircle(color = mColor.copy(alpha = 0.34f), radius = 6.5.dp.toPx(), center = c)
                      drawCircle(color = mColor, radius = 3.2.dp.toPx(), center = c)
                    }
                  }
                }

                val tip = coords.last()
                drawCircle(color = curveColor.copy(alpha = 0.24f), radius = 9.5.dp.toPx(), center = tip)
                drawCircle(color = curveColor.copy(alpha = 0.45f), radius = 5.5.dp.toPx(), center = tip)
                drawCircle(color = curveColor, radius = 3.3.dp.toPx(), center = tip)
                drawCircle(color = Color.White, radius = 1.4.dp.toPx(), center = tip)
              }
            }
          } else {
            Text(
              text = "Conecta tu cuenta en Ajustes para seguir tu capital en vivo",
              style = MaterialTheme.typography.labelSmall,
              color = onSurfaceVariant,
            )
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
fun CompactInstrumentQuoteCard(
  selectedInstrument: Instrument?,
  isFavorite: Boolean,
  isLoading: Boolean,
  errorMessage: String?,
  quote: QuoteTick?,
  streamStatus: QuoteStreamStatus,
  onOpenPicker: () -> Unit,
  onToggleFavorite: () -> Unit,
  onUsePrice: (Double) -> Unit,
  onRetryLoad: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current

  val priceText =
    if (selectedInstrument != null && quote != null) selectedInstrument.formatPrice(quote.bid)
    else "—"
  val direction = quote?.bidDirection ?: TickDirection.NEUTRAL
  val directionColor =
    when (direction) {
      TickDirection.UP -> tradingColors.profit
      TickDirection.DOWN -> tradingColors.loss
      TickDirection.NEUTRAL -> MaterialTheme.colorScheme.onSurface
    }
  val flashTint =
    when (direction) {
      TickDirection.UP -> tradingColors.profit
      TickDirection.DOWN -> tradingColors.loss
      TickDirection.NEUTRAL -> MaterialTheme.colorScheme.primary
    }

  val flashAlpha = remember { Animatable(0f) }
  LaunchedEffect(priceText) {
    if (priceText != "—" && direction != TickDirection.NEUTRAL) {
      flashAlpha.snapTo(0.20f)
      flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 280))
    }
  }

  val catColor =
    when (selectedInstrument?.category) {
      InstrumentCategory.CRYPTO -> MaterialTheme.colorScheme.primary
      InstrumentCategory.FOREX -> MaterialTheme.colorScheme.secondary
      InstrumentCategory.INDICES -> tradingColors.profit
      InstrumentCategory.COMMODITIES -> MaterialTheme.colorScheme.tertiary
      InstrumentCategory.EQUITIES -> MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  val isLightInst = isCurrentThemeLight()
  val cardAccent = if (direction != TickDirection.NEUTRAL) flashTint else catColor
  Surface(
    shape = RoundedCornerShape(28.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        width = 1.dp,
        brush =
          bentoBorderGradient(
            baseBorder = tradingColors.subtleBorder,
            accent = cardAccent,
            accentAlpha =
              if (direction != TickDirection.NEUTRAL) {
                (0.45f + flashAlpha.value * 2f).coerceAtMost(0.90f)
              } else {
                0.45f
              },
            isLight = isLightInst,
          ),
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .liquidPulseHalo(
          color = tradingColors.profit,
          cornerRadius = 28.dp,
          enabled = streamStatus == QuoteStreamStatus.LIVE,
          durationMillis = 2600,
          maxSpreadDp = 3.5.dp,
          maxAlpha = 0.26f,
        )
        .testTag("instrument_selector_button"),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .liquidGlassCard(
            shape = RoundedCornerShape(28.dp),
            surface = MaterialTheme.colorScheme.surface,
            accent = cardAccent,
            isLight = isLightInst,
            topAlpha = 0.18f + flashAlpha.value * 0.45f,
            midAlpha = 0.06f + flashAlpha.value * 0.20f,
          )
          .padding(start = 4.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      if (isLoading && selectedInstrument == null) {
        Row(
          modifier = Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          Text(
            text = "Cargando instrumentos…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else if (selectedInstrument == null) {
        Row(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(20.dp))
              .clickable { if (errorMessage != null) onRetryLoad() else onOpenPicker() }
              .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = errorMessage ?: stringResource(R.string.select_instrument),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Icon(
            imageVector = if (errorMessage != null) Icons.Rounded.Refresh else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      } else {
        // Left side: Favorite star + Instrument picker tap target
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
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
              modifier = Modifier.size(20.dp),
            )
          }

          val monogram =
            selectedInstrument.symbol.filter { it.isLetterOrDigit() }.take(2).uppercase(Locale.US)
          Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border =
              BorderStroke(
                width = 1.dp,
                brush = bentoBorderGradient(tradingColors.subtleBorder, catColor, accentAlpha = 0.50f, isLight = isLightInst),
              ),
            modifier =
              Modifier.size(36.dp)
                .clip(CircleShape)
                .background(
                  bentoPillGradient(
                    container = MaterialTheme.colorScheme.surfaceVariant,
                    accent = catColor,
                    startAlpha = 0.28f,
                    endAlpha = 0.08f,
                    glassOpacity = if (isLightInst) 0.90f else 0.80f,
                  ),
                )
                .liquidGlassSheen(isLightInst),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = monogram,
                style = MonoNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                color = catColor,
                maxLines = 1,
              )
            }
          }
          Spacer(modifier = Modifier.width(6.dp))

          Column(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenPicker)
                .padding(vertical = 6.dp, horizontal = 4.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = selectedInstrument.symbol,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.select_instrument),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              LivePulseDot(
                color =
                  if (streamStatus == QuoteStreamStatus.LIVE) tradingColors.profit
                  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                dotSize = 6.dp,
                active = streamStatus == QuoteStreamStatus.LIVE,
              )
              Text(
                text = selectedInstrument.category.label,
                style = MaterialTheme.typography.labelSmall,
                color = catColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // Right side: Live price tap target to fill Entry in 1 tap
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color.Transparent,
          border =
            if (quote != null) {
              BorderStroke(
                width = 1.dp,
                brush = bentoBorderGradient(tradingColors.subtleBorder, directionColor, accentAlpha = 0.42f),
              )
            } else null,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(20.dp))
              .background(
                brush =
                  if (quote != null) {
                    bentoPillGradient(
                      container = MaterialTheme.colorScheme.surface,
                      accent = directionColor,
                      startAlpha = 0.22f,
                      endAlpha = 0.08f,
                    )
                  } else {
                    Brush.linearGradient(
                      colors =
                        listOf(
                          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                        ),
                    )
                  },
              )
              .clickable(enabled = quote != null) {
                quote?.let {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onUsePrice(it.bid)
                }
              }
              .testTag("live_price_card"),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.End,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              if (direction != TickDirection.NEUTRAL) {
                Icon(
                  imageVector =
                    if (direction == TickDirection.UP) Icons.AutoMirrored.Rounded.TrendingUp
                    else Icons.AutoMirrored.Rounded.TrendingDown,
                  contentDescription = null,
                  tint = directionColor,
                  modifier = Modifier.size(14.dp),
                )
              }
              Text(
                text = priceText,
                style = MonoNumericStyle.copy(fontSize = 19.sp, fontWeight = FontWeight.ExtraBold),
                color = directionColor,
                maxLines = 1,
              )
            }
            Text(
              text = if (quote != null) "TOCAR • FIJAR" else "SIN PRECIO",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.5.sp),
              color =
                if (quote != null) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
fun FavoritesQuickRow(
  favorites: List<Instrument>,
  selectedSymbol: String?,
  onSelectInstrument: (Instrument) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (favorites.isEmpty()) return
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current

  Row(
    modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    favorites.take(8).forEach { inst ->
      val selected = inst.symbol == selectedSymbol
      Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border =
          BorderStroke(
            width = 1.dp,
            brush =
              if (selected) {
                bentoBorderGradient(tradingColors.subtleBorder, MaterialTheme.colorScheme.primary, accentAlpha = 0.65f)
              } else {
                Brush.linearGradient(
                  listOf(tradingColors.subtleBorder.copy(alpha = 0.55f), tradingColors.subtleBorder.copy(alpha = 0.30f)),
                )
              },
          ),
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(
              brush =
                if (selected) {
                  bentoPillGradient(
                    container = MaterialTheme.colorScheme.surface,
                    accent = MaterialTheme.colorScheme.primary,
                    startAlpha = 0.28f,
                    endAlpha = 0.12f,
                  )
                } else {
                  Brush.linearGradient(
                    listOf(
                      MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    ),
                  )
                },
            )
            .clickable {
              if (!selected) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectInstrument(inst)
              }
            }
            .testTag("fav_quick_${inst.symbol}"),
      ) {
        Text(
          text = inst.symbol,
          style = MonoNumericStyle.copy(fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
          color =
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
      }
    }
  }
}

@Composable
fun CompactPnlStrip(
  calculation: LimitCalculation,
  currencySymbol: String = "$",
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val lossText =
    if (calculation.isValid) {
      TradeCalculator.formatCurrencySigned(calculation.lossAtSl, isPositive = false, symbol = currencySymbol)
    } else {
      "-${currencySymbol}0.00"
    }
  val profitText =
    if (calculation.isValid) {
      TradeCalculator.formatCurrencySigned(calculation.profitAtTp, isPositive = true, symbol = currencySymbol)
    } else {
      "+${currencySymbol}0.00"
    }

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    val isLightPnl = isCurrentThemeLight()
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = Color.Transparent,
      border =
        BorderStroke(
          width = 1.1.dp,
          brush = bentoBorderGradient(tradingColors.subtleBorder, tradingColors.loss, accentAlpha = 0.66f, isLight = isLightPnl),
        ),
      modifier =
        Modifier.weight(1f)
          .clip(RoundedCornerShape(24.dp))
          .background(
            brush =
              bentoPillGradient(
                container = tradingColors.lossContainer.copy(alpha = 0.72f),
                accent = tradingColors.loss,
                startAlpha = 0.34f,
                endAlpha = 0.08f,
                glassOpacity = if (isLightPnl) 0.80f else 0.64f,
              ),
          )
          .liquidGlassSheen(isLightPnl)
          .testTag("loss_preview_card"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier =
              Modifier.width(3.5.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(tradingColors.loss)
          )
          Text(
            text = "RIESGO",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
            fontWeight = FontWeight.ExtraBold,
            color = tradingColors.onLossContainer.copy(alpha = 0.85f),
          )
        }
        AnimatedContent(
          targetState = lossText,
          transitionSpec = { fadeIn(tween(130)) togetherWith fadeOut(tween(130)) },
          label = "compact_loss_anim",
        ) { txt ->
          Text(
            text = txt,
            style = MonoNumericStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
            color = tradingColors.loss,
            maxLines = 1,
          )
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(24.dp),
      color = Color.Transparent,
      border =
        BorderStroke(
          width = 1.1.dp,
          brush = bentoBorderGradient(tradingColors.subtleBorder, tradingColors.profit, accentAlpha = 0.66f, isLight = isLightPnl),
        ),
      modifier =
        Modifier.weight(1f)
          .clip(RoundedCornerShape(24.dp))
          .background(
            brush =
              bentoPillGradient(
                container = tradingColors.profitContainer.copy(alpha = 0.72f),
                accent = tradingColors.profit,
                startAlpha = 0.34f,
                endAlpha = 0.08f,
                glassOpacity = if (isLightPnl) 0.80f else 0.64f,
              ),
          )
          .liquidGlassSheen(isLightPnl)
          .testTag("profit_preview_card"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier =
              Modifier.width(3.5.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(tradingColors.profit)
          )
          Text(
            text = "META TP",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.6.sp),
            fontWeight = FontWeight.ExtraBold,
            color = tradingColors.onProfitContainer.copy(alpha = 0.85f),
          )
        }
        AnimatedContent(
          targetState = profitText,
          transitionSpec = { fadeIn(tween(130)) togetherWith fadeOut(tween(130)) },
          label = "compact_profit_anim",
        ) { txt ->
          Text(
            text = txt,
            style = MonoNumericStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
            color = tradingColors.profit,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickParamsBottomSheet(
  currentLotSize: Double,
  currentRatio: Double,
  onSave: (lotSize: Double, ratio: Double) -> Unit,
  onDismiss: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var lotText by
    remember(currentLotSize) {
      mutableStateOf(String.format(Locale.US, "%.2f", currentLotSize))
    }
  var ratioText by
    remember(currentRatio) {
      mutableStateOf(
        String.format(Locale.US, "%.2f", currentRatio).trimEnd('0').trimEnd('.')
      )
    }

  val fieldColors =
    OutlinedTextFieldDefaults.colors(
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      unfocusedBorderColor = tradingColors.subtleBorder.copy(alpha = 0.65f),
      focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
      unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f),
      focusedTextColor = MaterialTheme.colorScheme.onSurface,
      unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
      focusedLabelColor = MaterialTheme.colorScheme.primary,
      unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
      cursorColor = MaterialTheme.colorScheme.primary,
    )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.quick_params_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(imageVector = Icons.Rounded.Close, contentDescription = "Cerrar")
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Lote rápido",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(0.01, 0.02, 0.05, 0.10).forEach { preset ->
            val currentParsed = lotText.toDoubleOrNull()
            val selected = currentParsed != null && abs(currentParsed - preset) < 1e-4
            FilterChip(
              selected = selected,
              onClick = { lotText = String.format(Locale.US, "%.2f", preset) },
              label = { Text(String.format(Locale.US, "%.2f", preset)) },
              shape = CircleShape,
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                  selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                  selectedLabelColor = MaterialTheme.colorScheme.primary,
                ),
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Ratio R:R rápido",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(1.0 to "1:1", 1.5 to "1:1.5", 2.0 to "1:2", 3.0 to "1:3").forEach { (preset, label) ->
            val currentParsed = ratioText.toDoubleOrNull()
            val selected = currentParsed != null && abs(currentParsed - preset) < 1e-3
            FilterChip(
              selected = selected,
              onClick = {
                ratioText = String.format(Locale.US, "%.2f", preset).trimEnd('0').trimEnd('.')
              },
              label = { Text(label) },
              shape = CircleShape,
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                  selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                  selectedLabelColor = MaterialTheme.colorScheme.primary,
                ),
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = lotText,
          onValueChange = { lotText = it.replace(',', '.') },
          label = { Text(stringResource(R.string.lot_size_label)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(22.dp),
          colors = fieldColors,
          textStyle = MonoNumericStyle,
          modifier = Modifier.weight(1f),
        )

        OutlinedTextField(
          value = ratioText,
          onValueChange = { ratioText = it.replace(',', '.') },
          label = { Text(stringResource(R.string.ratio_label)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(22.dp),
          colors = fieldColors,
          textStyle = MonoNumericStyle,
          modifier = Modifier.weight(1f),
        )
      }

      Button(
        onClick = {
          val parsedLot = lotText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: currentLotSize
          val parsedRatio = ratioText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: currentRatio
          onSave(parsedLot, parsedRatio)
          onDismiss()
        },
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("quick_params_save_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "Aplicar", fontWeight = FontWeight.Bold)
      }
    }
  }
}
