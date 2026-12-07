package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.OrderSide
import com.example.ui.TradingUiState
import com.example.ui.TradingViewModel
import com.example.ui.theme.LocalTradingColors
import com.example.ui.components.EntryAndLevelsCard
import com.example.ui.components.InstrumentPickerBottomSheet
import com.example.ui.components.InstrumentSelectorPill
import com.example.ui.components.LiveEquityCurveCard
import com.example.ui.components.LiveQuoteDisplay
import com.example.ui.components.OrderConfirmationDialog
import com.example.ui.components.ProfitLossPreviewRow
import com.example.ui.components.SideTogglePill
import com.example.ui.components.TradingHeader

@Composable
fun TradeScreen(
  uiState: TradingUiState,
  viewModel: TradingViewModel,
  contentPadding: PaddingValues,
  onNavigateToSettings: () -> Unit,
) {
  var showInstrumentSheet by remember { mutableStateOf(false) }
  val tradingColors = LocalTradingColors.current
  val haptics = LocalHapticFeedback.current

  val atmosphereColor by
    animateColorAsState(
      targetValue =
        if (uiState.side == OrderSide.BUY) tradingColors.profit.copy(alpha = 0.09f)
        else tradingColors.loss.copy(alpha = 0.09f),
      animationSpec = spring(stiffness = Spring.StiffnessLow),
      label = "atmosphere_glow",
    )

  val currencySymbol =
    when (uiState.activeAccount?.currency?.uppercase()) {
      "EUR" -> "€"
      "GBP" -> "£"
      "JPY" -> "¥"
      else -> "$"
    }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .drawBehind {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(atmosphereColor, Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.12f),
                radius = size.maxDimension * 0.68f,
              ),
            radius = size.maxDimension * 0.68f,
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
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        TradingHeader(
          activeAccount = uiState.activeAccount,
          accounts = uiState.accounts,
          hasCredentials = uiState.settings.hasCredentials,
          isRefreshing = uiState.isBalanceRefreshing,
          accountError = uiState.accountError,
          onSelectAccount = viewModel::selectAccount,
          onRefreshBalance = viewModel::refreshAccountOnce,
          onOpenSettings = onNavigateToSettings,
        )

        LiveEquityCurveCard(
          equityHistory = uiState.equityHistory,
          capitalSummary = uiState.liveCapitalSummary,
          hasCredentials = uiState.settings.hasCredentials,
        )

        val selectedSymbol = uiState.selectedInstrument?.symbol
        val isFavorite = selectedSymbol != null && selectedSymbol in uiState.settings.favoriteSymbols

        InstrumentSelectorPill(
          selectedInstrument = uiState.selectedInstrument,
          isFavorite = isFavorite,
          isLoading = uiState.isLoadingInstruments,
          errorMessage = uiState.instrumentsError,
          onOpenPicker = { showInstrumentSheet = true },
          onToggleFavorite = { selectedSymbol?.let(viewModel::toggleFavorite) },
          onRetryLoad = viewModel::loadInstruments,
        )

        LiveQuoteDisplay(
          instrument = uiState.selectedInstrument,
          quote = uiState.activeQuote,
          streamStatus = uiState.quoteStreamStatus,
          onUsePrice = viewModel::fillEntryWithPrice,
        )

        SideTogglePill(
          selectedSide = uiState.side,
          onSideSelected = viewModel::onSideChanged,
        )

        EntryAndLevelsCard(
          instrument = uiState.selectedInstrument,
          activeQuote = uiState.activeQuote,
          autoStopLossPrice = uiState.autoStopLossPrice,
          entryPriceText = uiState.entryPriceText,
          stopLossText = uiState.stopLossText,
          ratioPercent = uiState.settings.defaultRatio,
          lotSize = uiState.settings.defaultLotSize,
          tpExecutionMode = uiState.tpExecutionMode,
          calculation = uiState.calculation,
          onEntryPriceChange = viewModel::onEntryPriceChanged,
          onStopLossChange = viewModel::onStopLossChanged,
          onResetStopLossToAuto = viewModel::resetStopLossToAuto,
          onTpExecutionModeChange = viewModel::setTpExecutionMode,
        )

        ProfitLossPreviewRow(
          calculation = uiState.calculation,
          currencySymbol = currencySymbol,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.openConfirmDialog()
          },
          enabled = uiState.calculation.isValid && uiState.selectedInstrument != null,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 56.dp)
              .testTag("execute_limit_button"),
        ) {
          Text(
            text = stringResource(R.string.execute_limit_button),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }

  if (showInstrumentSheet) {
    InstrumentPickerBottomSheet(
      instruments = uiState.filteredInstruments,
      selectedSymbol = uiState.selectedInstrument?.symbol,
      favoriteSymbols = uiState.settings.favoriteSymbols,
      searchQuery = uiState.searchQuery,
      selectedCategory = uiState.selectedCategory,
      onSearchQueryChanged = viewModel::onSearchQueryChanged,
      onCategorySelected = viewModel::onCategorySelected,
      onToggleFavorite = viewModel::toggleFavorite,
      onSelectInstrument = viewModel::selectInstrument,
      onDismiss = { showInstrumentSheet = false },
    )
  }

  if (uiState.showConfirmDialog && uiState.selectedInstrument != null) {
    OrderConfirmationDialog(
      instrument = uiState.selectedInstrument,
      activeQuote = uiState.activeQuote,
      calculation = uiState.calculation,
      tpExecutionMode = uiState.tpExecutionMode,
      executionState = uiState.orderExecutionState,
      onConfirm = viewModel::executeLimitOrder,
      onDismiss = viewModel::dismissConfirmDialog,
    )
  }
}
