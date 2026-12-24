package com.example.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AccountInfo
import com.example.domain.model.CandleBar
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.Instrument
import com.example.domain.model.LiveCapitalSummary
import com.example.domain.model.LivePositionMetrics
import com.example.domain.model.OrderSide
import com.example.domain.model.PositionActionState
import com.example.domain.model.QuoteTick
import com.example.domain.model.StopProtectionStatus
import com.example.domain.model.TradeCalculator
import com.example.ui.theme.LocalTradingColors
import com.example.ui.theme.MonoNumericStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun LiveCapitalHeaderCard(
  activeAccount: AccountInfo?,
  accounts: List<AccountInfo>,
  capitalSummary: LiveCapitalSummary,
  hasCredentials: Boolean,
  isRefreshing: Boolean,
  onSelectAccount: (String) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  var showAccountMenu by remember { mutableStateOf(false) }

  val currencySymbol =
    when (capitalSummary.currency.uppercase(Locale.US)) {
      "EUR" -> "€"
      "GBP" -> "£"
      "JPY" -> "¥"
      else -> "$"
    }
  val totalLiveDelta =
    capitalSummary.totalFloatingProfit + capitalSummary.totalSwap + capitalSummary.totalCommission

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
        val headerIsLight = isCurrentThemeLight()
        Surface(
          shape = CircleShape,
          color = Color.Transparent,
          border =
            BorderStroke(
              1.dp,
              bentoBorderGradient(tradingColors.subtleBorder, MaterialTheme.colorScheme.primary, accentAlpha = 0.70f, isLight = headerIsLight),
            ),
          modifier =
            Modifier.size(42.dp)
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
              .liquidGlassSheen(headerIsLight),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.CandlestickChart,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
          }
        }
        Column {
          Text(
            text = stringResource(R.string.tab_positions),
            style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = (-0.5).sp),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = activeAccount?.let { "${it.reality} • ${it.login}" } ?: "Dashboard en vivo",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      val isLightHeader = isCurrentThemeLight()
      val headerHaptics = LocalHapticFeedback.current
      val posSettingsInteraction = remember { MutableInteractionSource() }

      Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border =
          BorderStroke(
            1.dp,
            bentoBorderGradient(tradingColors.subtleBorder, MaterialTheme.colorScheme.primary, accentAlpha = 0.30f, isLight = isLightHeader),
          ),
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .size(48.dp)
            .springPressScale(posSettingsInteraction, pressedScale = 0.92f)
            .clip(CircleShape)
            .background(
              bentoPillGradient(
                container = MaterialTheme.colorScheme.surface,
                accent = MaterialTheme.colorScheme.primary,
                startAlpha = 0.14f,
                endAlpha = 0.03f,
                glassOpacity = if (isLightHeader) 0.92f else 0.78f,
              ),
            )
            .liquidGlassSheen(isLightHeader)
            .clickable(interactionSource = posSettingsInteraction, indication = null) {
              headerHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onOpenSettings()
            }
            .testTag("positions_settings_button"),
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

    Spacer(modifier = Modifier.height(14.dp))

    val isLightCapital = isCurrentThemeLight()
    val capitalAccent =
      if (!hasCredentials) MaterialTheme.colorScheme.primary
      else if (totalLiveDelta >= 0.0) tradingColors.profit
      else tradingColors.loss

    Box(modifier = Modifier.fillMaxWidth()) {
      Surface(
        shape = RoundedCornerShape(30.dp),
        color = Color.Transparent,
        border =
          BorderStroke(
            width = 1.2.dp,
            brush = bentoBorderGradient(tradingColors.subtleBorder, capitalAccent, accentAlpha = 0.68f, isLight = isLightCapital),
          ),
        modifier =
          Modifier.fillMaxWidth()
            .liquidPulseHalo(
              color = capitalAccent,
              cornerRadius = 30.dp,
              enabled = hasCredentials,
              durationMillis = 2700,
              maxSpreadDp = 5.dp,
              maxAlpha = 0.36f,
            )
            .liquidGlassCard(
              shape = RoundedCornerShape(30.dp),
              surface = MaterialTheme.colorScheme.surface,
              accent = capitalAccent,
              isLight = isLightCapital,
              topAlpha = 0.26f,
              midAlpha = 0.10f,
            )
            .specularSweep(enabled = hasCredentials, isLight = isLightCapital, durationMillis = 4800)
            .clickable(enabled = hasCredentials && accounts.size > 1) { showAccountMenu = true }
            .testTag("live_capital_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                LivePulseDot(
                  color =
                    if (!hasCredentials) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    else if (totalLiveDelta >= 0.0) tradingColors.profit
                    else tradingColors.loss,
                  dotSize = 7.dp,
                  active = hasCredentials,
                )
                Text(
                  text = stringResource(R.string.total_capital_label),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text =
                  if (activeAccount != null) {
                    TradeCalculator.formatBalance(
                      capitalSummary.totalCapital,
                      capitalSummary.currency,
                    )
                  } else {
                    "$0.00"
                  },
                style =
                  MonoNumericStyle.copy(
                    fontSize = 31.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.9).sp,
                  ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            if (isRefreshing && activeAccount == null) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (hasCredentials && activeAccount != null && abs(totalLiveDelta) > 0.004) {
                  val isDeltaUp = totalLiveDelta >= 0.0
                  val deltaColor = if (isDeltaUp) tradingColors.profit else tradingColors.loss
                  val deltaContainer =
                    if (isDeltaUp) tradingColors.profitContainer else tradingColors.lossContainer
                  val deltaFg =
                    if (isDeltaUp) tradingColors.onProfitContainer else tradingColors.onLossContainer
                  Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, deltaColor.copy(alpha = 0.4f)),
                    modifier =
                      Modifier.clip(CircleShape)
                        .background(
                          bentoPillGradient(
                            container = deltaContainer.copy(alpha = 0.85f),
                            accent = deltaColor,
                            startAlpha = 0.24f,
                            endAlpha = 0.06f,
                          ),
                        ),
                  ) {
                    Text(
                      text =
                        TradeCalculator.formatCurrencySigned(
                          amount = totalLiveDelta,
                          isPositive = isDeltaUp,
                          symbol = currencySymbol,
                        ),
                      style = MonoNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                      color = deltaFg,
                      maxLines = 1,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                  }
                }
                if (accounts.size > 1) {
                  Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CapitalMetricPill(
              label = stringResource(R.string.balance_label),
              value =
                if (activeAccount != null) {
                  TradeCalculator.formatBalance(capitalSummary.balance, capitalSummary.currency)
                } else {
                  "$0.00"
                },
              valueColor = MaterialTheme.colorScheme.onSurface,
              accentColor = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            CapitalMetricPill(
              label = stringResource(R.string.floating_label),
              value =
                TradeCalculator.formatCurrencySigned(
                  amount = capitalSummary.totalFloatingProfit,
                  isPositive = capitalSummary.totalFloatingProfit >= 0.0,
                  symbol = currencySymbol,
                ),
              valueColor =
                if (capitalSummary.totalFloatingProfit >= 0.0) tradingColors.profit
                else tradingColors.loss,
              accentColor =
                if (capitalSummary.totalFloatingProfit >= 0.0) tradingColors.profit
                else tradingColors.loss,
              modifier = Modifier.weight(1f),
            )
            CapitalMetricPill(
              label = stringResource(R.string.swap_label),
              value =
                TradeCalculator.formatCurrencySigned(
                  amount = capitalSummary.totalSwap,
                  isPositive = capitalSummary.totalSwap >= 0.0,
                  symbol = currencySymbol,
                ),
              valueColor =
                if (capitalSummary.totalSwap >= 0.0) tradingColors.profit else tradingColors.loss,
              accentColor =
                if (capitalSummary.totalSwap >= 0.0) tradingColors.profit else tradingColors.loss,
              modifier = Modifier.weight(1f),
            )
          }

          if (capitalSummary.protectedPositionsCount > 0) {
            Surface(
              shape = CircleShape,
              color = Color.Transparent,
              border =
                BorderStroke(
                  width = 1.dp,
                  brush = bentoBorderGradient(tradingColors.subtleBorder, tradingColors.profit, accentAlpha = 0.58f, isLight = isLightCapital),
                ),
              modifier =
                Modifier.fillMaxWidth()
                  .liquidPulseHalo(
                    color = tradingColors.profit,
                    cornerRadius = 24.dp,
                    enabled = true,
                  )
                  .clip(CircleShape)
                  .background(
                    brush =
                      bentoPillGradient(
                        container = tradingColors.profitContainer.copy(alpha = 0.88f),
                        accent = tradingColors.profit,
                        startAlpha = 0.28f,
                        endAlpha = 0.06f,
                        glassOpacity = if (isLightCapital) 0.90f else 0.84f,
                      ),
                  )
                  .liquidGlassSheen(isLightCapital)
                  .testTag("protected_floor_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = tradingColors.profit,
                    modifier = Modifier.size(15.dp),
                  )
                  Text(
                    text =
                      "${stringResource(R.string.protected_floor_label)} (${capitalSummary.protectedPositionsCount})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tradingColors.onProfitContainer,
                  )
                }
                Text(
                  text =
                    TradeCalculator.formatCurrencySigned(
                      amount = capitalSummary.totalLockedProfit,
                      isPositive = true,
                      symbol = currencySymbol,
                    ),
                  style = MonoNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                  color = tradingColors.profit,
                )
              }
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
private fun CapitalMetricPill(
  label: String,
  value: String,
  valueColor: Color,
  accentColor: Color = valueColor,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val isLightMetric = isCurrentThemeLight()
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        width = 1.dp,
        brush = bentoBorderGradient(tradingColors.subtleBorder, accentColor, accentAlpha = 0.44f, isLight = isLightMetric),
      ),
    modifier =
      modifier
        .clip(RoundedCornerShape(22.dp))
        .background(
          brush =
            bentoPillGradient(
              container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.44f),
              accent = accentColor,
              startAlpha = 0.28f,
              endAlpha = 0.06f,
              glassOpacity = if (isLightMetric) 0.78f else 0.58f,
            ),
        )
        .liquidGlassSheen(isLightMetric),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(
          modifier =
            Modifier.size(5.dp)
              .clip(CircleShape)
              .background(accentColor.copy(alpha = 0.85f))
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style = MonoNumericStyle.copy(fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold),
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun OpenPositionsChartCard(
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
  onSelectSymbol: (String) -> Unit,
  onSelectTimeframe: (ChartTimeframe) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current

  Surface(
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, tradingColors.subtleBorder.copy(alpha = 0.65f)),
    modifier = modifier.fillMaxWidth().testTag("open_positions_chart_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
          val livePrice =
            liveQuote?.bid
              ?: chartPositions.firstOrNull()?.livePrice
          val priceLabel =
            if (livePrice != null) {
              instrument?.formatPrice(livePrice) ?: String.format(Locale.US, "%.4f", livePrice)
            } else {
              "—"
            }
          Text(
            text = "Precio actual: $priceLabel",
            style = MonoNumericStyle.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                Modifier.heightIn(min = 36.dp)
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
      }

      if (openSymbols.size > 1) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          openSymbols.forEach { sym ->
            val symPositions = allMetrics.filter { it.position.symbol == sym }
            val symNet = symPositions.sumOf { it.netPnl }
            val selected = sym == activeSymbol
            val dotColor = if (symNet >= 0.0) tradingColors.profit else tradingColors.loss

            FilterChip(
              selected = selected,
              onClick = { onSelectSymbol(sym) },
              leadingIcon = {
                Box(modifier = Modifier.size(8.dp).background(dotColor, CircleShape))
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

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center,
      ) {
        when {
          isLoadingChart && candles.isEmpty() -> {
            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
          }
          candles.isEmpty() && chartPositions.isEmpty() -> {
            Text(
              text = chartError ?: "Sin datos de gráfico",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          else -> {
            ThemedPositionsChartCanvas(
              candles = candles,
              positions = chartPositions,
              instrument = instrument,
              liveQuote = liveQuote,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }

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
                    "${if (isBuy) "BUY" else "SELL"} ${String.format(Locale.US, "%.2f", pos.volume)} @ ${instrument?.formatPrice(pos.openPrice) ?: pos.openPrice}",
                  style = MonoNumericStyle.copy(fontSize = 11.sp),
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text =
                    TradeCalculator.formatCurrencySigned(
                      metrics.netPnl,
                      isPositive = metrics.netPnl >= 0.0,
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
private fun ThemedPositionsChartCanvas(
  candles: List<CandleBar>,
  positions: List<LivePositionMetrics>,
  instrument: Instrument?,
  liveQuote: QuoteTick?,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val surfaceColor = MaterialTheme.colorScheme.surface
  val onSurfaceColor = MaterialTheme.colorScheme.onSurface
  val mutedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
  val gridColor = tradingColors.subtleBorder.copy(alpha = 0.28f)
  val profitColor = tradingColors.profit
  val lossColor = tradingColors.loss
  val textMeasurer = rememberTextMeasurer()

  val displayCandles =
    remember(candles, liveQuote?.bid) {
      val base = candles.takeLast(46).toMutableList()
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

  val labelStyle = MonoNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold)

  Canvas(modifier = modifier.padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)) {
    val axisWidth = 66.dp.toPx()
    val chartWidth = (size.width - axisWidth).coerceAtLeast(40f)
    val chartHeight = size.height.coerceAtLeast(40f)

    // Subtle theme-matched background gradient inside plot
    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(primaryColor.copy(alpha = 0.05f), Color.Transparent)
        ),
      size = Size(chartWidth, chartHeight),
    )

    // Compute visible price bounds using candles, entry prices, live price, and reasonably close SL/TP
    val anchorPrices = mutableListOf<Double>()
    displayCandles.forEach {
      anchorPrices.add(it.high)
      anchorPrices.add(it.low)
    }
    liveQuote?.bid?.takeIf { it > 0.0 }?.let { anchorPrices.add(it) }
    positions.forEach { m ->
      if (m.position.openPrice > 0.0) anchorPrices.add(m.position.openPrice)
      if (m.livePrice > 0.0) anchorPrices.add(m.livePrice)
    }

    if (anchorPrices.isEmpty()) return@Canvas

    var minPrice = anchorPrices.min()
    var maxPrice = anchorPrices.max()
    val baseSpan = (maxPrice - minPrice).coerceAtLeast(maxPrice * 0.0008)

    // Include SL / TP within 2.5x baseSpan so close brackets are clearly visible without squashing candles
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

    // Draw candlesticks
    if (displayCandles.isNotEmpty()) {
      val slotCount = max(displayCandles.size, 18)
      val slotWidth = chartWidth / slotCount.toFloat()
      val candleBodyWidth = (slotWidth * 0.62f).coerceIn(3f, 14.dp.toPx())
      val startSlot = slotCount - displayCandles.size

      displayCandles.forEachIndexed { idx, bar ->
        val centerX = (startSlot + idx + 0.5f) * slotWidth
        val isBullish = bar.close >= bar.open
        val candleColor = if (isBullish) profitColor else lossColor

        val yHigh = priceToY(bar.high)
        val yLow = priceToY(bar.low)
        val yOpen = priceToY(bar.open)
        val yClose = priceToY(bar.close)

        drawLine(
          color = candleColor.copy(alpha = 0.85f),
          start = Offset(centerX, yHigh),
          end = Offset(centerX, yLow),
          strokeWidth = 1.4.dp.toPx(),
        )

        val bodyTop = min(yOpen, yClose)
        val bodyHeight = max(abs(yClose - yOpen), 2.dp.toPx())
        drawRoundRect(
          color = candleColor,
          topLeft = Offset(centerX - candleBodyWidth / 2f, bodyTop),
          size = Size(candleBodyWidth, bodyHeight),
          cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )
      }
    }

    // Helper for right-axis badge
    fun drawRightBadge(y: Float, label: String, bgColor: Color, textColor: Color) {
      val measured = textMeasurer.measure(label, style = labelStyle.copy(color = textColor))
      val padH = 5.dp.toPx()
      val padV = 2.dp.toPx()
      val boxW = measured.size.width + padH * 2
      val boxH = measured.size.height + padV * 2
      val clampedY = (y - boxH / 2f).coerceIn(0f, (chartHeight - boxH).coerceAtLeast(0f))
      drawRoundRect(
        color = bgColor,
        topLeft = Offset(chartWidth + 3.dp.toPx(), clampedY),
        size = Size(min(boxW, axisWidth - 2.dp.toPx()), boxH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
      )
      drawText(
        textLayoutResult = measured,
        topLeft = Offset(chartWidth + 3.dp.toPx() + padH, clampedY + padV),
      )
    }

    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

    // Overlay open position Entry / SL / TP levels
    positions.forEach { metrics ->
      val pos = metrics.position
      val entryColor = if (pos.side == OrderSide.BUY) primaryColor else secondaryColor

      if (pos.stopLoss > 0.0 && pos.stopLoss in paddedMin..paddedMax) {
        val slY = priceToY(pos.stopLoss)
        drawLine(
          color = lossColor.copy(alpha = 0.8f),
          start = Offset(0f, slY),
          end = Offset(chartWidth, slY),
          strokeWidth = 1.2.dp.toPx(),
          pathEffect = dashEffect,
        )
        drawRightBadge(slY, "SL", lossColor, surfaceColor)
      }

      if (pos.takeProfit > 0.0 && pos.takeProfit in paddedMin..paddedMax) {
        val tpY = priceToY(pos.takeProfit)
        drawLine(
          color = profitColor.copy(alpha = 0.8f),
          start = Offset(0f, tpY),
          end = Offset(chartWidth, tpY),
          strokeWidth = 1.2.dp.toPx(),
          pathEffect = dashEffect,
        )
        drawRightBadge(tpY, "TP", profitColor, surfaceColor)
      }

      if (pos.openPrice > 0.0) {
        val entryY = priceToY(pos.openPrice)
        drawLine(
          color = entryColor,
          start = Offset(0f, entryY),
          end = Offset(chartWidth, entryY),
          strokeWidth = 1.8.dp.toPx(),
          pathEffect = dashEffect,
        )
        val tag = "${if (pos.side == OrderSide.BUY) "B" else "S"} ${String.format(Locale.US, "%.2f", pos.volume)}"
        val tagMeasured = textMeasurer.measure(tag, style = labelStyle.copy(color = surfaceColor))
        val padH = 6.dp.toPx()
        val padV = 2.dp.toPx()
        val pillY = (entryY - (tagMeasured.size.height + padV * 2) / 2f).coerceIn(0f, chartHeight - 16f)
        drawRoundRect(
          color = entryColor,
          topLeft = Offset(4.dp.toPx(), pillY),
          size = Size(tagMeasured.size.width + padH * 2, tagMeasured.size.height + padV * 2),
          cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        )
        drawText(
          textLayoutResult = tagMeasured,
          topLeft = Offset(4.dp.toPx() + padH, pillY + padV),
        )
      }
    }

    // Live market price indicator line
    val currentPrice = liveQuote?.bid ?: positions.firstOrNull()?.livePrice
    if (currentPrice != null && currentPrice > 0.0) {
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
  }
}

@Composable
fun PositionDashboardCard(
  metrics: LivePositionMetrics,
  instrument: Instrument?,
  currencySymbol: String,
  isBusy: Boolean,
  onFullCloseClick: () -> Unit,
  onPartialCloseClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tradingColors = LocalTradingColors.current
  val pos = metrics.position
  val isBuy = pos.side == OrderSide.BUY
  val sideColor = if (isBuy) tradingColors.profit else tradingColors.loss
  val sideBg = if (isBuy) tradingColors.profitContainer else tradingColors.lossContainer
  val sideFg = if (isBuy) tradingColors.onProfitContainer else tradingColors.onLossContainer
  val netColor = if (metrics.netPnl >= 0.0) tradingColors.profit else tradingColors.loss

  fun fmtPrice(price: Double): String =
    if (price > 0.0) instrument?.formatPrice(price) ?: String.format(Locale.US, "%.4f", price)
    else "—"

  val isLightPos = isCurrentThemeLight()
  Surface(
    shape = RoundedCornerShape(30.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        width = 1.2.dp,
        brush = bentoBorderGradient(tradingColors.subtleBorder, netColor, accentAlpha = 0.64f, isLight = isLightPos),
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .liquidPulseHalo(
          color = tradingColors.profit,
          cornerRadius = 30.dp,
          enabled = metrics.stopProtection.isProtected,
          durationMillis = 2400,
          maxSpreadDp = 4.5.dp,
          maxAlpha = 0.42f,
        )
        .liquidGlassCard(
          shape = RoundedCornerShape(30.dp),
          surface = MaterialTheme.colorScheme.surface,
          accent = netColor,
          isLight = isLightPos,
          topAlpha = 0.22f,
          midAlpha = 0.08f,
        )
        .testTag("position_card_${pos.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier =
              Modifier.width(4.dp)
                .height(24.dp)
                .clip(CircleShape)
                .background(
                  Brush.verticalGradient(
                    colors = listOf(sideColor, sideColor.copy(alpha = 0.35f)),
                  ),
                )
          )
          Text(
            text = pos.symbol,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Surface(shape = CircleShape, color = sideBg) {
            Text(
              text = if (isBuy) "BUY" else "SELL",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = sideFg,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            )
          }
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          ) {
            Text(
              text = "${String.format(Locale.US, "%.2f", pos.volume)} L",
              style = MonoNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            )
          }
          if (metrics.stopProtection.isProtected) {
            val isSp = metrics.stopProtection.status == StopProtectionStatus.STOP_PROFIT
            Surface(
              shape = CircleShape,
              color = Color.Transparent,
              border =
                BorderStroke(
                  width = 1.dp,
                  brush = bentoBorderGradient(tradingColors.subtleBorder, tradingColors.profit, accentAlpha = 0.55f, isLight = isLightPos),
                ),
              modifier =
                Modifier.liquidPulseHalo(
                    color = tradingColors.profit,
                    cornerRadius = 14.dp,
                    enabled = true,
                  )
                  .clip(CircleShape)
                  .background(
                    brush =
                      bentoPillGradient(
                        container = tradingColors.profitContainer.copy(alpha = 0.9f),
                        accent = tradingColors.profit,
                        startAlpha = 0.28f,
                        endAlpha = 0.08f,
                      ),
                  )
                  .testTag("stop_protection_badge_${pos.id}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Shield,
                  contentDescription = if (isSp) "Stop Profit activo" else "Break-Even activo",
                  tint = tradingColors.profit,
                  modifier = Modifier.size(11.dp),
                )
                Text(
                  text =
                    if (isSp) {
                      "SP ${TradeCalculator.formatCurrencySigned(metrics.stopProtection.lockedPnl, true, currencySymbol)}"
                    } else {
                      "BE"
                    },
                  style = MonoNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                  color = tradingColors.onProfitContainer,
                  maxLines = 1,
                )
              }
            }
          }
        }

        Text(
          text =
            TradeCalculator.formatCurrencySigned(
              amount = metrics.netPnl,
              isPositive = metrics.netPnl >= 0.0,
              symbol = currencySymbol,
            ),
          style = MonoNumericStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold),
          color = netColor,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Entrada → Actual",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${fmtPrice(pos.openPrice)} → ${fmtPrice(metrics.livePrice)}",
            style = MonoNumericStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        val slLabelText =
          when (metrics.stopProtection.status) {
            StopProtectionStatus.STOP_PROFIT -> "SP / TP"
            StopProtectionStatus.BREAK_EVEN -> "BE / TP"
            StopProtectionStatus.NONE -> "SL / TP"
          }
        val slValueColor =
          if (metrics.stopProtection.isProtected) tradingColors.profit
          else MaterialTheme.colorScheme.onSurfaceVariant

        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = slLabelText,
            style = MaterialTheme.typography.labelSmall,
            color =
              if (metrics.stopProtection.isProtected) tradingColors.profit
              else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight =
              if (metrics.stopProtection.isProtected) FontWeight.Bold else FontWeight.Normal,
          )
          Text(
            text = "${fmtPrice(pos.stopLoss)} / ${fmtPrice(pos.takeProfit)}",
            style =
              MonoNumericStyle.copy(
                fontSize = 12.sp,
                fontWeight =
                  if (metrics.stopProtection.isProtected) FontWeight.SemiBold else FontWeight.Normal,
              ),
            color = slValueColor,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val floatAccent = if (metrics.liveProfit >= 0.0) tradingColors.profit else tradingColors.loss
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color.Transparent,
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(16.dp))
              .background(
                brush =
                  bentoPillGradient(
                    container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                    accent = floatAccent,
                    startAlpha = 0.20f,
                    endAlpha = 0.04f,
                  ),
              ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.floating_label),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                TradeCalculator.formatCurrencySigned(
                  metrics.liveProfit,
                  metrics.liveProfit >= 0.0,
                  currencySymbol,
                ),
              style = MonoNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
              color = floatAccent,
            )
          }
        }

        val swapAccent = if (metrics.swap >= 0.0) tradingColors.profit else tradingColors.loss
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color.Transparent,
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(16.dp))
              .background(
                brush =
                  bentoPillGradient(
                    container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                    accent = swapAccent,
                    startAlpha = 0.20f,
                    endAlpha = 0.04f,
                  ),
              ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.swap_label),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                TradeCalculator.formatCurrencySigned(
                  metrics.swap,
                  metrics.swap >= 0.0,
                  currencySymbol,
                ),
              style = MonoNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
              color = if (metrics.swap >= 0.0) tradingColors.profit else tradingColors.loss,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (pos.supportsPartialClose) {
          OutlinedButton(
            onClick = onPartialCloseClick,
            enabled = !isBusy,
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
            modifier =
              Modifier.weight(1f).heightIn(min = 48.dp).testTag("partial_close_btn_${pos.id}"),
          ) {
            Text(
              text = stringResource(R.string.close_partial_cta),
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        Button(
          onClick = onFullCloseClick,
          enabled = !isBusy,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = sideColor.copy(alpha = 0.18f),
              contentColor = sideColor,
            ),
          modifier =
            Modifier.weight(1f).heightIn(min = 48.dp).testTag("full_close_btn_${pos.id}"),
        ) {
          Text(
            text = stringResource(R.string.close_full_cta),
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClosePositionBottomSheet(
  metrics: LivePositionMetrics,
  instrument: Instrument?,
  currencySymbol: String,
  initialPartialMode: Boolean,
  actionState: PositionActionState,
  onConfirmClose: (volumeToClose: Double) -> Unit,
  onDismiss: () -> Unit,
) {
  val pos = metrics.position
  val step = instrument?.step?.takeIf { it > 0.0 } ?: 0.01
  val canPartial = pos.supportsPartialClose && pos.volume - step >= step
  val isPartial = initialPartialMode && canPartial
  val maxPartial = (pos.volume - step).coerceAtLeast(step)

  val defaultPartial =
    remember(pos.id, pos.volume, step) {
      val halfSteps = ((pos.volume * 0.5) / step).roundToInt().coerceAtLeast(1)
      (halfSteps * step).coerceIn(step, maxPartial)
    }

  var closeVolume by
    remember(pos.id, isPartial) {
      mutableDoubleStateOf(if (isPartial) defaultPartial else pos.volume)
    }

  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current
  val isSubmitting = actionState is PositionActionState.Submitting
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val ratioClosing = (closeVolume / pos.volume).coerceIn(0.0, 1.0)
  val estimatedRealized = metrics.netPnl * ratioClosing
  val remainingVolume = (pos.volume - closeVolume).coerceAtLeast(0.0)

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
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = if (isPartial) "Cierre parcial" else "Confirmar cierre completo",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${pos.symbol} • ${pos.side.apiValue} • ${String.format(Locale.US, "%.2f", pos.volume)} lotes",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDismiss,
          enabled = !isSubmitting,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(imageVector = Icons.Rounded.Close, contentDescription = "Cerrar diálogo")
        }
      }

      if (isPartial) {
        val totalSteps = (((maxPartial - step) / step).roundToInt()).coerceAtLeast(0)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(0.25 to "25%", 0.50 to "50%", 0.75 to "75%").forEach { (pct, label) ->
            val targetSteps = ((pos.volume * pct) / step).roundToInt().coerceAtLeast(1)
            val targetVol = (targetSteps * step).coerceIn(step, maxPartial)
            val selected = abs(closeVolume - targetVol) < step * 0.4
            FilterChip(
              selected = selected,
              onClick = { closeVolume = targetVol },
              label = { Text(label, fontWeight = FontWeight.SemiBold) },
              shape = CircleShape,
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                  labelColor = MaterialTheme.colorScheme.onSurface,
                  selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                  selectedLabelColor = MaterialTheme.colorScheme.primary,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = tradingColors.subtleBorder.copy(alpha = 0.45f),
                  selectedBorderColor = MaterialTheme.colorScheme.primary,
                ),
              modifier = Modifier.weight(1f),
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FilledTonalIconButton(
                onClick = { closeVolume = (closeVolume - step).coerceIn(step, maxPartial) },
                enabled = closeVolume > step + step * 0.4,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(imageVector = Icons.Rounded.Remove, contentDescription = "Reducir lote")
              }

              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "Cerrar ${String.format(Locale.US, "%.2f", closeVolume)} L",
                  style = MonoNumericStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "Quedará abierto: ${String.format(Locale.US, "%.2f", remainingVolume)} L",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              FilledTonalIconButton(
                onClick = { closeVolume = (closeVolume + step).coerceIn(step, maxPartial) },
                enabled = closeVolume < maxPartial - step * 0.4,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Aumentar lote")
              }
            }

            if (totalSteps > 0) {
              Slider(
                value = closeVolume.toFloat(),
                onValueChange = { raw ->
                  val snappedSteps = ((raw.toDouble() / step).roundToInt()).coerceAtLeast(1)
                  closeVolume = (snappedSteps * step).coerceIn(step, maxPartial)
                },
                valueRange = step.toFloat()..maxPartial.toFloat(),
                steps = (totalSteps - 1).coerceAtLeast(0),
                colors =
                  SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                  ),
              )
            }
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, tradingColors.subtleBorder.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SummaryRow(
            label = "Volumen a cerrar",
            value = "${String.format(Locale.US, "%.2f", closeVolume)} L",
            mono = true,
          )
          SummaryRow(
            label = "Precio actual",
            value = instrument?.formatPrice(metrics.livePrice) ?: metrics.livePrice.toString(),
            mono = true,
          )
          HorizontalDivider(color = tradingColors.subtleBorder.copy(alpha = 0.45f))
          SummaryRow(
            label = "Resultado estimado (c/ Swap)",
            value =
              TradeCalculator.formatCurrencySigned(
                amount = estimatedRealized,
                isPositive = estimatedRealized >= 0.0,
                symbol = currencySymbol,
              ),
            valueColor =
              if (estimatedRealized >= 0.0) tradingColors.profit else tradingColors.loss,
            mono = true,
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
          modifier = Modifier.weight(1f).heightIn(min = 52.dp),
        ) {
          Text(stringResource(R.string.cancel_cta))
        }

        Button(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onConfirmClose(closeVolume)
          },
          enabled = !isSubmitting,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.weight(1.4f).heightIn(min = 52.dp).testTag("confirm_close_button"),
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
              text = if (isPartial) "Confirmar parcial" else "Confirmar cierre",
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
