package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.LivePositionMetrics
import com.example.domain.model.PositionActionState
import com.example.ui.TradingUiState
import com.example.ui.TradingViewModel
import com.example.ui.components.ClosePositionBottomSheet
import com.example.ui.components.EnhancedOpenPositionsChartCard
import com.example.ui.components.LiveCapitalHeaderCard
import com.example.ui.components.PositionDashboardCard
import com.example.ui.components.bentoBorderGradient
import com.example.ui.components.bentoCardGradient
import com.example.ui.theme.LocalTradingColors
import java.util.Locale

private data class CloseDialogTarget(
  val metrics: LivePositionMetrics,
  val partialMode: Boolean,
)

@Composable
fun PositionsScreen(
  uiState: TradingUiState,
  viewModel: TradingViewModel,
  contentPadding: PaddingValues,
  onNavigateToSettings: () -> Unit,
) {
  val tradingColors = LocalTradingColors.current
  var closeTarget by remember { mutableStateOf<CloseDialogTarget?>(null) }

  val netCapitalDelta =
    uiState.liveCapitalSummary.totalFloatingProfit +
      uiState.liveCapitalSummary.totalSwap +
      uiState.liveCapitalSummary.totalCommission

  val atmosphereColor =
    if (netCapitalDelta >= 0.0) tradingColors.profit.copy(alpha = 0.07f)
    else tradingColors.loss.copy(alpha = 0.07f)

  val currencySymbol =
    when (uiState.liveCapitalSummary.currency.uppercase(Locale.US)) {
      "EUR" -> "€"
      "GBP" -> "£"
      "JPY" -> "¥"
      else -> "$"
    }

  val instrumentsBySymbol =
    remember(uiState.instruments) { uiState.instruments.associateBy { it.symbol } }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .drawBehind {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(atmosphereColor, Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.12f),
                radius = size.maxDimension * 0.65f,
              ),
            radius = size.maxDimension * 0.65f,
            center = Offset(size.width * 0.5f, size.height * 0.12f),
          )
        }
        .padding(contentPadding),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 600.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      LiveCapitalHeaderCard(
        activeAccount = uiState.activeAccount,
        accounts = uiState.accounts,
        capitalSummary = uiState.liveCapitalSummary,
        hasCredentials = uiState.settings.hasCredentials,
        isRefreshing = uiState.isBalanceRefreshing,
        onSelectAccount = viewModel::selectAccount,
        onOpenSettings = onNavigateToSettings,
      )

      if (!uiState.settings.hasCredentials) {
        EmptyDashboardCard(
          title = "Conecta tu cuenta SimpleFX",
          subtitle = "Configura tu API Key ID y Secret en Ajustes para ver tu capital total y cerrar operaciones en vivo.",
          ctaLabel = "Ir a Ajustes",
          onCtaClick = onNavigateToSettings,
        )
      } else if (uiState.isLoadingPositions && uiState.openPositionMetrics.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().height(180.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      } else if (uiState.openPositionMetrics.isEmpty()) {
        EmptyDashboardCard(
          title = "Sin operaciones abiertas",
          subtitle =
            uiState.positionsError
              ?: "Cuando tengas operaciones activas verás aquí el gráfico, ganancias con swap en vivo y cierres completos o parciales.",
          ctaLabel = null,
          onCtaClick = null,
        )
      } else {
        val activeChartSym = uiState.activeChartSymbol
        EnhancedOpenPositionsChartCard(
          activeSymbol = activeChartSym,
          openSymbols = uiState.openPositionSymbols,
          allMetrics = uiState.openPositionMetrics,
          chartPositions = uiState.chartPositions,
          instrument = activeChartSym?.let { instrumentsBySymbol[it] },
          liveQuote = activeChartSym?.let { uiState.liveQuotes[it] },
          candles = uiState.chartCandles,
          selectedTimeframe = uiState.selectedChartTimeframe,
          isLoadingChart = uiState.isLoadingChart,
          chartError = uiState.chartError,
          currencySymbol = currencySymbol,
          onSelectSymbol = viewModel::selectChartSymbol,
          onSelectTimeframe = viewModel::selectChartTimeframe,
        )

        Text(
          text = "Operaciones abiertas (${uiState.openPositionMetrics.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 4.dp),
        )

        val isSubmitting = uiState.positionActionState is PositionActionState.Submitting
        uiState.openPositionMetrics.forEach { metrics ->
          PositionDashboardCard(
            metrics = metrics,
            instrument = instrumentsBySymbol[metrics.position.symbol],
            currencySymbol = currencySymbol,
            isBusy = isSubmitting,
            onFullCloseClick = {
              closeTarget = CloseDialogTarget(metrics = metrics, partialMode = false)
            },
            onPartialCloseClick = {
              closeTarget = CloseDialogTarget(metrics = metrics, partialMode = true)
            },
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }

  closeTarget?.let { target ->
    val liveMetrics =
      uiState.openPositionMetrics.firstOrNull { it.position.id == target.metrics.position.id }
    if (liveMetrics != null) {
      ClosePositionBottomSheet(
        metrics = liveMetrics,
        instrument = instrumentsBySymbol[liveMetrics.position.symbol],
        currencySymbol = currencySymbol,
        initialPartialMode = target.partialMode,
        actionState = uiState.positionActionState,
        onConfirmClose = { volume ->
          viewModel.closePosition(liveMetrics.position, volume)
          closeTarget = null
        },
        onDismiss = { closeTarget = null },
      )
    } else {
      closeTarget = null
    }
  }
}

@Composable
private fun EmptyDashboardCard(
  title: String,
  subtitle: String,
  ctaLabel: String?,
  onCtaClick: (() -> Unit)?,
) {
  val tradingColors = LocalTradingColors.current
  Surface(
    shape = RoundedCornerShape(28.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        width = 1.dp,
        brush = bentoBorderGradient(tradingColors.subtleBorder, MaterialTheme.colorScheme.primary, accentAlpha = 0.42f),
      ),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(28.dp))
        .background(
          brush =
            bentoCardGradient(
              surface = MaterialTheme.colorScheme.surface,
              accent = MaterialTheme.colorScheme.primary,
              topAlpha = 0.14f,
              midAlpha = 0.04f,
            ),
        ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        modifier = Modifier.size(52.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.CandlestickChart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(26.dp),
          )
        }
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (ctaLabel != null && onCtaClick != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = onCtaClick,
          shape = CircleShape,
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(text = ctaLabel, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}
