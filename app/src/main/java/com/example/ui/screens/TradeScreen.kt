package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.domain.model.OrderExecutionState
import com.example.ui.TradingUiState
import com.example.ui.TradingViewModel
import com.example.ui.components.BentoPairedSideSwitch
import com.example.ui.components.CompactCapitalEquityCard
import com.example.ui.components.CompactInstrumentQuoteCard
import com.example.ui.components.CompactPnlStrip
import com.example.ui.components.EntryAndLevelsCard
import com.example.ui.components.FavoritesQuickRow
import com.example.ui.components.InstrumentPickerBottomSheet
import com.example.ui.components.OrderConfirmationDialog
import com.example.ui.components.QuickParamsBottomSheet
import com.example.ui.components.ambientGlassBackdrop
import com.example.ui.components.isCurrentThemeLight
import com.example.ui.components.liquidGlassSheen
import com.example.ui.components.liquidPulseHalo
import com.example.ui.components.specularSweep
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalTradingColors
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.sp

@Composable
fun TradeScreen(
  uiState: TradingUiState,
  viewModel: TradingViewModel,
  contentPadding: PaddingValues,
  onNavigateToSettings: () -> Unit,
) {
  var showInstrumentSheet by remember { mutableStateOf(false) }
  var showQuickParamsSheet by remember { mutableStateOf(false) }
  val haptics = LocalHapticFeedback.current

  val atmosphereColor by
    animateColorAsState(
      targetValue = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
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

  val isInstant = uiState.settings.instantOrderMode
  val isSubmittingOrder = uiState.orderExecutionState is OrderExecutionState.Submitting
  val isLight = isCurrentThemeLight()
  val tradingColors = LocalTradingColors.current
  val executeInteraction = remember { MutableInteractionSource() }
  val canExecute = uiState.calculation.isValid && uiState.selectedInstrument != null && !isSubmittingOrder
  val sideOrb =
    if (uiState.side == com.example.domain.model.OrderSide.BUY) tradingColors.profit
    else tradingColors.loss

  Box(
    modifier =
      Modifier.fillMaxSize()
        .ambientGlassBackdrop(
          primaryOrb = MaterialTheme.colorScheme.primary,
          secondaryOrb = sideOrb,
          isLight = isLight,
        ),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 600.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(contentPadding)
          .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // 1. Header + Total Capital & Live Equity Curve (original position)
      CompactCapitalEquityCard(
        activeAccount = uiState.activeAccount,
        accounts = uiState.accounts,
        equityHistory = uiState.equityHistory,
        capitalSummary = uiState.liveCapitalSummary,
        hasCredentials = uiState.settings.hasCredentials,
        isRefreshing = uiState.isBalanceRefreshing,
        lotSize = uiState.settings.defaultLotSize,
        ratio = uiState.settings.defaultRatio,
        onSelectAccount = viewModel::selectAccount,
        onRefreshBalance = viewModel::refreshAccountOnce,
        onOpenQuickParams = { showQuickParamsSheet = true },
        onOpenSettings = onNavigateToSettings,
      )

      // 2. Instrument selector + live price card (original position)
      val selectedSymbol = uiState.selectedInstrument?.symbol
      val isFavorite = selectedSymbol != null && selectedSymbol in uiState.settings.favoriteSymbols

      CompactInstrumentQuoteCard(
        selectedInstrument = uiState.selectedInstrument,
        isFavorite = isFavorite,
        isLoading = uiState.isLoadingInstruments,
        errorMessage = uiState.instrumentsError,
        quote = uiState.activeQuote,
        streamStatus = uiState.quoteStreamStatus,
        onOpenPicker = { showInstrumentSheet = true },
        onToggleFavorite = { selectedSymbol?.let(viewModel::toggleFavorite) },
        onUsePrice = viewModel::fillEntryWithPrice,
        onRetryLoad = viewModel::loadInstruments,
      )

      // 3. Favorites quick row
      FavoritesQuickRow(
        favorites = uiState.favoriteInstruments,
        selectedSymbol = selectedSymbol,
        onSelectInstrument = viewModel::selectInstrument,
      )

      // 4. BUY / SELL paired pill toggle (reference-inspired stark pill contrast)
      BentoPairedSideSwitch(
        selectedSide = uiState.side,
        onSideSelected = viewModel::onSideChanged,
      )

      // 5. Full Entry, Stop Loss, TP execution mode (>0.02L), Take Profit 1:1 & R:R bar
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

      // 6. SL / TP P&L preview strip
      CompactPnlStrip(
        calculation = uiState.calculation,
        currencySymbol = currencySymbol,
      )

      // 7. Primary Execute Order CTA — luminous futuristic plasma capsule
      val btnGradient =
        Brush.linearGradient(
          colors =
            listOf(
              androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, Color.White, 0.14f),
              MaterialTheme.colorScheme.primary,
              androidx.compose.ui.graphics.lerp(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.secondary,
                0.38f,
              ),
            ),
        )
      Button(
        onClick = {
          if (isInstant) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.executeLimitOrder()
          } else {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.openConfirmDialog()
          }
        },
        enabled = canExecute,
        interactionSource = executeInteraction,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = if (canExecute) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f),
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f),
          ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 15.dp),
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 58.dp)
            .springPressScale(executeInteraction, pressedScale = 0.96f)
            .liquidPulseHalo(
              color = MaterialTheme.colorScheme.primary,
              cornerRadius = 29.dp,
              enabled = isInstant && canExecute,
              durationMillis = 1950,
              maxSpreadDp = 5.5.dp,
              maxAlpha = 0.50f,
            )
            .then(
              if (canExecute) {
                Modifier.shadow(
                  elevation = if (isLight) 10.dp else 18.dp,
                  shape = CircleShape,
                  ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                  spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                )
                  .drawBehind {
                    drawRoundRect(
                      brush = btnGradient,
                      cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f),
                    )
                  }
                  .clip(CircleShape)
                  .specularSweep(enabled = true, isLight = isLight, durationMillis = 3600)
                  .liquidGlassSheen(isLight = isLight)
              } else Modifier
            )
            .testTag("execute_limit_button"),
      ) {
        if (isSubmittingOrder) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            if (isInstant) {
              Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
              text =
                if (isInstant) "Ejecutar ${uiState.side.label} ya"
                else stringResource(R.string.execute_limit_button),
              style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 0.3.sp),
              fontWeight = FontWeight.ExtraBold,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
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

  if (showQuickParamsSheet) {
    QuickParamsBottomSheet(
      currentLotSize = uiState.settings.defaultLotSize,
      currentRatio = uiState.settings.defaultRatio,
      onSave = viewModel::updateQuickLotAndRatio,
      onDismiss = { showQuickParamsSheet = false },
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
