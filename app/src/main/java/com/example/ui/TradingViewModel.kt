package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.QuoteStreamStatus
import com.example.domain.model.AccountInfo
import com.example.domain.model.AppThemeId
import com.example.domain.model.CandleBar
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.EquityEventType
import com.example.domain.model.EquityPoint
import com.example.domain.model.Instrument
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.LimitCalculation
import com.example.domain.model.LiveCapitalSummary
import com.example.domain.model.LivePositionMetrics
import com.example.domain.model.OpenPosition
import com.example.domain.model.OrbBoxState
import com.example.domain.model.OrbChartSnapshot
import com.example.domain.model.OrbChartState
import com.example.domain.model.OrbSessionPreference
import com.example.domain.model.OrbSessionResolver
import com.example.domain.model.OrderExecutionState
import com.example.domain.model.OrderSide
import com.example.domain.model.PositionActionState
import com.example.domain.model.QuoteTick
import com.example.domain.model.TpExecutionMode
import com.example.domain.model.TradeAlertEvaluator
import com.example.domain.model.TradeAlertEvent
import com.example.domain.model.TradeCalculator
import com.example.domain.model.UserSettings
import com.example.domain.model.WatchedTpTarget
import com.example.service.TradeAlertMonitorService
import com.example.service.TradingAppContainer
import com.example.update.AppUpdateController
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TradingUiState(
  val settings: UserSettings = UserSettings(),
  val accounts: List<AccountInfo> = emptyList(),
  val activeAccount: AccountInfo? = null,
  val isBalanceRefreshing: Boolean = false,
  val accountError: String? = null,
  val instruments: List<Instrument> = emptyList(),
  val isLoadingInstruments: Boolean = true,
  val instrumentsError: String? = null,
  val selectedInstrument: Instrument? = null,
  val activeQuote: QuoteTick? = null,
  val quoteStreamStatus: QuoteStreamStatus = QuoteStreamStatus.DISCONNECTED,
  val orbSessionPreference: OrbSessionPreference = OrbSessionPreference.AUTO,
  val orbBoxState: OrbBoxState = OrbBoxState.Idle,
  val orbChartTimeframe: ChartTimeframe = ChartTimeframe.M5,
  val orbChartState: OrbChartState = OrbChartState.Hidden,
  val side: OrderSide = OrderSide.BUY,
  val entryPriceText: String = "",
  val stopLossText: String = "",
  val isCustomStopLoss: Boolean = false,
  val tpExecutionMode: TpExecutionMode = TpExecutionMode.AUTO_CLOSE,
  val calculation: LimitCalculation = LimitCalculation(),
  val showConfirmDialog: Boolean = false,
  val orderExecutionState: OrderExecutionState = OrderExecutionState.Idle,
  val searchQuery: String = "",
  val selectedCategory: InstrumentCategory = InstrumentCategory.ALL,
  val liveQuotes: Map<String, QuoteTick> = emptyMap(),
  val openPositions: List<OpenPosition> = emptyList(),
  val openPositionMetrics: List<LivePositionMetrics> = emptyList(),
  val liveCapitalSummary: LiveCapitalSummary = LiveCapitalSummary(),
  val isLoadingPositions: Boolean = false,
  val positionsError: String? = null,
  val selectedChartSymbol: String? = null,
  val selectedChartTimeframe: ChartTimeframe = ChartTimeframe.M5,
  val chartCandles: List<CandleBar> = emptyList(),
  val isLoadingChart: Boolean = false,
  val chartError: String? = null,
  val positionActionState: PositionActionState = PositionActionState.Idle,
  val watchedTargets: List<WatchedTpTarget> = emptyList(),
  val equityHistory: List<EquityPoint> = emptyList(),
  val latestEquityEvent: EquityEventType = EquityEventType.TICK,
) {
  val openPositionSymbols: List<String>
    get() = openPositions.map { it.symbol }.distinct()

  val activeChartSymbol: String?
    get() {
      val symbols = openPositionSymbols
      return selectedChartSymbol?.takeIf { it in symbols } ?: symbols.firstOrNull()
    }

  val chartPositions: List<LivePositionMetrics>
    get() {
      val sym = activeChartSymbol ?: return emptyList()
      return openPositionMetrics.filter { it.position.symbol == sym }
    }

  val supportsPartialForConfiguredLot: Boolean
    get() = settings.defaultLotSize > 0.02 + 1e-9

  val autoStopLossPrice: Double?
    get() {
      val box = (orbBoxState as? OrbBoxState.Ready)?.box ?: return null
      val level = if (side == OrderSide.BUY) box.low else box.high
      return level.takeIf { it > 0.0 }
    }

  val favoriteInstruments: List<Instrument>
    get() {
      val favs = settings.favoriteSymbols
      if (favs.isEmpty()) return emptyList()
      return instruments.filter { it.symbol in favs }.sortedBy { it.symbol }
    }

  val filteredInstruments: List<Instrument>
    get() {
      val query = searchQuery.trim().lowercase(Locale.US)
      val favorites = settings.favoriteSymbols
      return instruments
        .filter { instrument ->
          val categoryMatch =
            when (selectedCategory) {
              InstrumentCategory.ALL -> true
              InstrumentCategory.FAVORITES -> instrument.symbol in favorites
              else -> instrument.category == selectedCategory
            }
          val queryMatch =
            query.isEmpty() ||
              instrument.symbol.lowercase(Locale.US).contains(query) ||
              instrument.name.lowercase(Locale.US).contains(query)
          categoryMatch && queryMatch
        }
        .sortedWith(
          compareByDescending<Instrument> { it.symbol in favorites }.thenBy { it.symbol }
        )
    }
}

class TradingViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = TradingAppContainer.repository(application)
  private val notifications = TradingAppContainer.notifications(application)
  val updateController =
    AppUpdateController(
      application = application,
      repository = repository,
      scope = viewModelScope,
    )

  private val _accounts = MutableStateFlow<List<AccountInfo>>(emptyList())
  private val _isBalanceRefreshing = MutableStateFlow(false)
  private val _accountError = MutableStateFlow<String?>(null)

  private val _instruments = MutableStateFlow<List<Instrument>>(emptyList())
  private val _isLoadingInstruments = MutableStateFlow(true)
  private val _instrumentsError = MutableStateFlow<String?>(null)

  private val _side = MutableStateFlow(OrderSide.BUY)
  private val _entryPriceText = MutableStateFlow("")
  private val _stopLossText = MutableStateFlow("")
  private val _isCustomStopLoss = MutableStateFlow(false)
  private val _tpExecutionMode = MutableStateFlow(TpExecutionMode.AUTO_CLOSE)

  private val _showConfirmDialog = MutableStateFlow(false)
  private val _orderExecutionState =
    MutableStateFlow<OrderExecutionState>(OrderExecutionState.Idle)

  private val _searchQuery = MutableStateFlow("")
  private val _selectedCategory = MutableStateFlow(InstrumentCategory.ALL)

  private val _orbSessionPreference = MutableStateFlow(OrbSessionPreference.AUTO)
  private val _orbBoxState = MutableStateFlow<OrbBoxState>(OrbBoxState.Idle)
  private val _orbChartTimeframe = MutableStateFlow(ChartTimeframe.M5)
  private val _orbChartState = MutableStateFlow<OrbChartState>(OrbChartState.Hidden)

  private val _openPositions = MutableStateFlow<List<OpenPosition>>(emptyList())
  private val _isLoadingPositions = MutableStateFlow(false)
  private val _positionsError = MutableStateFlow<String?>(null)
  private val _selectedChartSymbol = MutableStateFlow<String?>(null)
  private val _selectedChartTimeframe = MutableStateFlow(ChartTimeframe.M5)
  private val _chartCandles = MutableStateFlow<List<CandleBar>>(emptyList())
  private val _isLoadingChart = MutableStateFlow(false)
  private val _chartError = MutableStateFlow<String?>(null)
  private val _positionActionState =
    MutableStateFlow<PositionActionState>(PositionActionState.Idle)
  private val _activeTab = MutableStateFlow(0)
  private val _latestEquityEvent = MutableStateFlow(EquityEventType.TICK)

  private val previousPositionsCache = mutableMapOf<String, OpenPosition>()
  private var lastRecordedBalance: Double? = null
  private var lastRecordedCapital: Double? = null
  private var lastTickAppendMs: Long = 0L
  private var lastHistoryPersistMs: Long = 0L

  private var accountPollingJob: Job? = null
  private var orbPollingJob: Job? = null
  private var orbChartPollingJob: Job? = null
  private var positionsPollingJob: Job? = null
  private var chartPollingJob: Job? = null

  private val settingsFlow =
    repository.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UserSettings(),
    )

  private val watchedTargetsFlow =
    repository.watchedTpTargetsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = emptyList(),
    )

  private val equityHistoryFlow =
    repository.equityHistoryFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = emptyList(),
    )

  private data class AccountSlice(
    val accounts: List<AccountInfo>,
    val isRefreshing: Boolean,
    val error: String?,
  )

  private data class InstrumentSlice(
    val instruments: List<Instrument>,
    val isLoading: Boolean,
    val error: String?,
    val searchQuery: String,
    val category: InstrumentCategory,
  )

  private data class FormSlice(
    val side: OrderSide,
    val entryPriceText: String,
    val stopLossText: String,
    val isCustomStopLoss: Boolean,
    val tpExecutionMode: TpExecutionMode,
    val showConfirmDialog: Boolean,
    val orderExecutionState: OrderExecutionState,
  )

  private data class MarketSlice(
    val quotes: Map<String, QuoteTick>,
    val streamStatus: QuoteStreamStatus,
    val orbPref: OrbSessionPreference,
    val orbBoxState: OrbBoxState,
    val orbChartTimeframe: ChartTimeframe,
    val orbChartState: OrbChartState,
  )

  private data class PositionsSlice(
    val positions: List<OpenPosition>,
    val isLoading: Boolean,
    val error: String?,
    val chartSymbol: String?,
    val chartTimeframe: ChartTimeframe,
    val chartCandles: List<CandleBar>,
    val isLoadingChart: Boolean,
    val chartError: String?,
    val actionState: PositionActionState,
  )

  private data class AlertsAndEquitySlice(
    val watchedTargets: List<WatchedTpTarget>,
    val equityHistory: List<EquityPoint>,
    val latestEquityEvent: EquityEventType,
  )

  private val accountSliceFlow =
    combine(_accounts, _isBalanceRefreshing, _accountError) { accounts, refreshing, error ->
      AccountSlice(accounts, refreshing, error)
    }

  private val instrumentSliceFlow =
    combine(
      _instruments,
      _isLoadingInstruments,
      _instrumentsError,
      _searchQuery,
      _selectedCategory,
    ) { instruments, loading, error, query, category ->
      InstrumentSlice(instruments, loading, error, query, category)
    }

  private data class PriceInputsSlice(
    val side: OrderSide,
    val entryPriceText: String,
    val stopLossText: String,
    val isCustomStopLoss: Boolean,
  )

  private val priceInputsFlow =
    combine(_side, _entryPriceText, _stopLossText, _isCustomStopLoss) {
      side,
      entryText,
      slText,
      isCustomSl ->
      PriceInputsSlice(side, entryText, slText, isCustomSl)
    }

  private val formSliceFlow =
    combine(
      priceInputsFlow,
      _tpExecutionMode,
      _showConfirmDialog,
      _orderExecutionState,
    ) { priceInputs, tpMode, confirm, execState ->
      FormSlice(
        side = priceInputs.side,
        entryPriceText = priceInputs.entryPriceText,
        stopLossText = priceInputs.stopLossText,
        isCustomStopLoss = priceInputs.isCustomStopLoss,
        tpExecutionMode = tpMode,
        showConfirmDialog = confirm,
        orderExecutionState = execState,
      )
    }

  private val orbChartSliceFlow =
    combine(_orbChartTimeframe, _orbChartState) { tf, state -> tf to state }

  private val marketSliceFlow =
    combine(
      repository.liveQuotes,
      repository.quoteStreamStatus,
      _orbSessionPreference,
      _orbBoxState,
      orbChartSliceFlow,
    ) { quotes, status, orbPref, orbBoxState, (orbTf, orbChartState) ->
      MarketSlice(quotes, status, orbPref, orbBoxState, orbTf, orbChartState)
    }

  private val positionsCoreFlow =
    combine(_openPositions, _isLoadingPositions, _positionsError, _selectedChartSymbol) {
      positions,
      loading,
      error,
      chartSym ->
      listOf(positions, loading, error, chartSym)
    }

  private val chartSliceFlow =
    combine(
      _selectedChartTimeframe,
      _chartCandles,
      _isLoadingChart,
      _chartError,
      _positionActionState,
    ) { tf, candles, loadingChart, chartErr, actionState ->
      listOf(tf, candles, loadingChart, chartErr, actionState)
    }

  @Suppress("UNCHECKED_CAST")
  private val positionsSliceFlow =
    combine(positionsCoreFlow, chartSliceFlow) { core, chart ->
      PositionsSlice(
        positions = core[0] as List<OpenPosition>,
        isLoading = core[1] as Boolean,
        error = core[2] as String?,
        chartSymbol = core[3] as String?,
        chartTimeframe = chart[0] as ChartTimeframe,
        chartCandles = chart[1] as List<CandleBar>,
        isLoadingChart = chart[2] as Boolean,
        chartError = chart[3] as String?,
        actionState = chart[4] as PositionActionState,
      )
    }

  private val alertsAndEquitySliceFlow =
    combine(watchedTargetsFlow, equityHistoryFlow, _latestEquityEvent) {
      watched,
      history,
      latestEvent ->
      AlertsAndEquitySlice(watched, history, latestEvent)
    }

  private val liveBundleFlow =
    combine(marketSliceFlow, positionsSliceFlow, alertsAndEquitySliceFlow) {
      market,
      positions,
      alertsEquity ->
      Triple(market, positions, alertsEquity)
    }

  val uiState: StateFlow<TradingUiState> =
    combine(
        settingsFlow,
        accountSliceFlow,
        instrumentSliceFlow,
        formSliceFlow,
        liveBundleFlow,
      ) { settings, accountSlice, instSlice, formSlice, (marketSlice, posSlice, alertsEquity) ->
        val selectedInstrument =
          instSlice.instruments.firstOrNull { it.symbol == settings.selectedSymbol }
            ?: instSlice.instruments.firstOrNull { it.symbol == "BTCUSD" }
            ?: instSlice.instruments.firstOrNull { it.symbol == "EURUSD" }
            ?: instSlice.instruments.firstOrNull()

        val activeQuote = selectedInstrument?.let { marketSlice.quotes[it.symbol] }
        val activeAccount =
          accountSlice.accounts.firstOrNull { it.login == settings.selectedAccountLogin }
            ?: accountSlice.accounts.firstOrNull()

        val effectiveRatio = settings.defaultRatio
        val pointValue = selectedInstrument?.effectivePointValue() ?: 1.0
        val readyBox = (marketSlice.orbBoxState as? OrbBoxState.Ready)?.box
        val effectiveStopLoss =
          formSlice.stopLossText.toDoubleOrNull()
            ?: if (!formSlice.isCustomStopLoss && readyBox != null) {
              if (formSlice.side == OrderSide.BUY) readyBox.low else readyBox.high
            } else {
              null
            }

        val calculation =
          TradeCalculator.calculateFromLevels(
            entryPrice = formSlice.entryPriceText.toDoubleOrNull(),
            stopLoss = effectiveStopLoss,
            side = formSlice.side,
            rewardRatio = effectiveRatio,
            lotSize = settings.defaultLotSize,
            pointValue = pointValue,
          )

        val instrumentsBySymbol = instSlice.instruments.associateBy { it.symbol }
        val positionMetrics =
          posSlice.positions.map { pos ->
            TradeCalculator.estimateLivePositionMetrics(
              position = pos,
              quote = marketSlice.quotes[pos.symbol],
              instrument = instrumentsBySymbol[pos.symbol],
            )
          }
        val liveCapital = TradeCalculator.computeLiveCapital(activeAccount, positionMetrics)

        val effectiveTpMode =
          if (settings.defaultLotSize > 0.02 + 1e-9) formSlice.tpExecutionMode
          else TpExecutionMode.AUTO_CLOSE

        TradingUiState(
          settings = settings,
          accounts = accountSlice.accounts,
          activeAccount = activeAccount,
          isBalanceRefreshing = accountSlice.isRefreshing,
          accountError = accountSlice.error,
          instruments = instSlice.instruments,
          isLoadingInstruments = instSlice.isLoading,
          instrumentsError = instSlice.error,
          selectedInstrument = selectedInstrument,
          activeQuote = activeQuote,
          quoteStreamStatus = marketSlice.streamStatus,
          orbSessionPreference = marketSlice.orbPref,
          orbBoxState = marketSlice.orbBoxState,
          orbChartTimeframe = marketSlice.orbChartTimeframe,
          orbChartState = marketSlice.orbChartState,
          side = formSlice.side,
          entryPriceText = formSlice.entryPriceText,
          stopLossText = formSlice.stopLossText,
          isCustomStopLoss = formSlice.isCustomStopLoss,
          tpExecutionMode = effectiveTpMode,
          calculation = calculation,
          showConfirmDialog = formSlice.showConfirmDialog,
          orderExecutionState = formSlice.orderExecutionState,
          searchQuery = instSlice.searchQuery,
          selectedCategory = instSlice.category,
          liveQuotes = marketSlice.quotes,
          openPositions = posSlice.positions,
          openPositionMetrics = positionMetrics,
          liveCapitalSummary = liveCapital,
          isLoadingPositions = posSlice.isLoading,
          positionsError = posSlice.error,
          selectedChartSymbol = posSlice.chartSymbol,
          selectedChartTimeframe = posSlice.chartTimeframe,
          chartCandles = posSlice.chartCandles,
          isLoadingChart = posSlice.isLoadingChart,
          chartError = posSlice.chartError,
          positionActionState = posSlice.actionState,
          watchedTargets = alertsEquity.watchedTargets,
          equityHistory = alertsEquity.equityHistory,
          latestEquityEvent = alertsEquity.latestEquityEvent,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TradingUiState(),
      )

  init {
    observeCredentialsForAccountPolling()
    observeSelectedSymbolForQuotes()
    observeInstrumentForOrbBox()
    observeOrbChart()
    observeAccountForPositionsPolling()
    observeChartSymbolAndTimeframe()
    observeLiveAlertsAndService()
    observeLiveEquityHistory()
    observeLotSizeResetForTpMode()
    observeAutoStopLossPrefill()
    loadInstruments()
    updateController.checkAutomaticallyIfDue()
  }

  private fun observeAutoStopLossPrefill() {
    viewModelScope.launch {
      combine(
        settingsFlow.map { it.selectedSymbol }.distinctUntilChanged(),
        _instruments,
        _orbBoxState,
        _side,
        _isCustomStopLoss,
      ) { symbol, instruments, boxState, side, isCustom ->
        val inst =
          instruments.firstOrNull { it.symbol == symbol }
            ?: instruments.firstOrNull { it.symbol == "BTCUSD" }
            ?: instruments.firstOrNull { it.symbol == "EURUSD" }
            ?: instruments.firstOrNull()
        val readyBox = (boxState as? OrbBoxState.Ready)?.box
        Triple(inst, readyBox, side) to isCustom
      }
        .collect { (triple, isCustom) ->
          if (!isCustom) {
            val (inst, readyBox, side) = triple
            if (inst != null && readyBox != null) {
              val autoSl = if (side == OrderSide.BUY) readyBox.low else readyBox.high
              if (autoSl > 0.0) {
                _stopLossText.value = inst.formatPrice(autoSl)
              }
            }
          }
        }
    }
  }

  private fun observeLotSizeResetForTpMode() {
    viewModelScope.launch {
      settingsFlow
        .map { it.defaultLotSize }
        .distinctUntilChanged()
        .collect { lot ->
          if (lot <= 0.02 + 1e-9 && _tpExecutionMode.value != TpExecutionMode.AUTO_CLOSE) {
            _tpExecutionMode.value = TpExecutionMode.AUTO_CLOSE
          }
        }
    }
  }

  private fun observeCredentialsForAccountPolling() {
    viewModelScope.launch {
      settingsFlow
        .map { it.apiKeyId to it.apiSecret }
        .distinctUntilChanged()
        .collect { (keyId, secret) ->
          accountPollingJob?.cancel()
          lastRecordedBalance = null
          lastRecordedCapital = null
          if (keyId.isNotBlank() && secret.isNotBlank()) {
            startAccountPolling()
          } else {
            _accounts.value = emptyList()
            _accountError.value = null
            _isBalanceRefreshing.value = false
          }
        }
    }
  }

  private fun observeSelectedSymbolForQuotes() {
    viewModelScope.launch {
      combine(
        uiState.map { it.selectedInstrument?.symbol }.distinctUntilChanged(),
        _openPositions.map { list -> list.map { it.symbol }.toSet() }.distinctUntilChanged(),
        watchedTargetsFlow.map { list -> list.map { it.symbol }.toSet() }.distinctUntilChanged(),
      ) { selectedSymbol, openSymbols, watchedSymbols ->
        buildSet {
          if (!selectedSymbol.isNullOrBlank()) add(selectedSymbol)
          addAll(openSymbols)
          addAll(watchedSymbols)
        }
      }
        .distinctUntilChanged()
        .collect { symbols ->
          if (symbols.isNotEmpty()) {
            repository.subscribeToSymbols(symbols)
          }
        }
    }
  }

  private fun observeAccountForPositionsPolling() {
    viewModelScope.launch {
      combine(
        settingsFlow.map { it.hasCredentials to it.selectedAccountLogin }.distinctUntilChanged(),
        _accounts.map { it.firstOrNull()?.login },
        _activeTab,
      ) { (hasCreds, _), _, activeTab ->
        hasCreds to activeTab
      }
        .collect { (hasCreds, activeTab) ->
          positionsPollingJob?.cancel()
          if (!hasCreds) {
            _openPositions.value = emptyList()
            _positionsError.value = null
            _isLoadingPositions.value = false
            previousPositionsCache.clear()
          } else {
            val intervalMs = if (activeTab == 1) 4_000L else 10_000L
            startPositionsPolling(intervalMs)
          }
        }
    }
  }

  private fun startPositionsPolling(intervalMs: Long) {
    positionsPollingJob?.cancel()
    positionsPollingJob =
      viewModelScope.launch {
        while (isActive) {
          refreshPositionsOnce()
          delay(intervalMs)
        }
      }
  }

  private fun observeLiveAlertsAndService() {
    // Sync foreground service lifecycle cleanly
    viewModelScope.launch {
      combine(
        settingsFlow.map { it.hasCredentials to it.notificationsEnabled }.distinctUntilChanged(),
        _openPositions.map { it.isNotEmpty() }.distinctUntilChanged(),
        watchedTargetsFlow.map { it.isNotEmpty() }.distinctUntilChanged(),
      ) { (hasCreds, enabled), hasOpen, hasWatched ->
        hasCreds && enabled && (hasOpen || hasWatched)
      }
        .distinctUntilChanged()
        .collect { shouldRun ->
          TradeAlertMonitorService.syncServiceState(getApplication(), shouldRun = shouldRun)
        }
    }

    // Immediate live WebSocket quote evaluation so SL/TP notifications fire without waiting for next REST poll
    viewModelScope.launch {
      repository.liveQuotes.collect { quotes ->
        val settings = settingsFlow.value
        if (!settings.hasCredentials || !settings.notificationsEnabled) return@collect
        val current = _openPositions.value
        if (current.isEmpty()) return@collect

        val events =
          TradeAlertEvaluator.evaluateOpenPositions(
            previousPositions = previousPositionsCache,
            currentPositions = current,
            liveQuotes = quotes,
            watchedTargets = watchedTargetsFlow.value,
            manuallyClosedIds = TradingAppContainer.manuallyClosedPositionIds,
          )
        dispatchAlertEvents(events)
      }
    }
  }

  private suspend fun dispatchAlertEvents(events: List<TradeAlertEvent>) {
    if (events.isEmpty()) return
    val settings = settingsFlow.value
    if (!settings.notificationsEnabled) return
    val instrumentsBySymbol = _instruments.value.associateBy { it.symbol }
    val currency = uiState.value.liveCapitalSummary.currency
    val currencySym =
      when (currency.uppercase(Locale.US)) {
        "EUR" -> "€"
        "GBP" -> "£"
        "JPY" -> "¥"
        else -> "$"
      }

    events.forEach { event ->
      when (event) {
        is TradeAlertEvent.StopLossHit -> {
          val inst = instrumentsBySymbol[event.symbol]
          val priceText = inst?.formatPrice(event.triggerPrice) ?: event.triggerPrice.toString()
          val pnlText =
            event.estimatedPnl?.let {
              TradeCalculator.formatCurrencySigned(it, it >= 0.0, currencySym)
            }
          notifications.notifyStopLossHit(
            dedupeKey = event.dedupeKey,
            symbol = event.symbol,
            side = event.side,
            volume = event.volume,
            priceText = priceText,
            pnlText = pnlText,
          )
          event.consumedTargetId?.let { repository.removeWatchedTarget(it) }
        }
        is TradeAlertEvent.TakeProfitHit -> {
          val inst = instrumentsBySymbol[event.symbol]
          val priceText = inst?.formatPrice(event.triggerPrice) ?: event.triggerPrice.toString()
          val pnlText =
            event.estimatedPnl?.let {
              TradeCalculator.formatCurrencySigned(it, it >= 0.0, currencySym)
            }
          notifications.notifyTakeProfitHit(
            dedupeKey = event.dedupeKey,
            symbol = event.symbol,
            side = event.side,
            volume = event.volume,
            priceText = priceText,
            isAlertOnlyManagePrompt = event.isAlertOnlyManagePrompt,
            pnlText = pnlText,
          )
          event.consumedTargetId?.let { repository.removeWatchedTarget(it) }
        }
      }
    }
  }

  private fun observeLiveEquityHistory() {
    viewModelScope.launch {
      uiState
        .map { state ->
          Triple(
            state.settings.hasCredentials,
            state.activeAccount?.login,
            state.liveCapitalSummary,
          )
        }
        .collect { (hasCreds, login, capital) ->
          if (!hasCreds || login.isNullOrBlank()) return@collect
          if (capital.balance <= 0.0 && capital.totalCapital <= 0.0) return@collect

          val now = System.currentTimeMillis()
          val currentHistory = equityHistoryFlow.value
          val refBalance = lastRecordedBalance ?: currentHistory.lastOrNull()?.balance
          val refCapital = lastRecordedCapital ?: currentHistory.lastOrNull()?.totalCapital

          val balanceChanged = refBalance != null && abs(capital.balance - refBalance) > 0.01
          if (balanceChanged) {
            val eventType =
              TradeAlertEvaluator.classifyEquityEvent(
                prevBalance = refBalance,
                prevCapital = refCapital,
                newBalance = capital.balance,
                newCapital = capital.totalCapital,
              )
            _latestEquityEvent.value = eventType
            val next =
              (currentHistory +
                  EquityPoint(
                    timestampMillis = now,
                    totalCapital = capital.totalCapital,
                    balance = capital.balance,
                    eventType = eventType,
                  ))
                .takeLast(90)
            lastRecordedBalance = capital.balance
            lastRecordedCapital = capital.totalCapital
            lastTickAppendMs = now
            lastHistoryPersistMs = now
            repository.saveEquityHistory(next)
            return@collect
          }

          if (currentHistory.isEmpty()) {
            val seed =
              listOf(
                EquityPoint(
                  timestampMillis = now,
                  totalCapital = capital.totalCapital,
                  balance = capital.balance,
                  eventType = EquityEventType.TICK,
                )
              )
            lastRecordedBalance = capital.balance
            lastRecordedCapital = capital.totalCapital
            lastTickAppendMs = now
            lastHistoryPersistMs = now
            repository.saveEquityHistory(seed)
            return@collect
          }

          lastRecordedBalance = capital.balance
          val prevCap = lastRecordedCapital ?: currentHistory.last().totalCapital
          val deltaCap = abs(capital.totalCapital - prevCap)

          if (deltaCap >= 0.01 || now - lastTickAppendMs >= 4_000L) {
            lastRecordedCapital = capital.totalCapital
            val updated =
              if (now - lastTickAppendMs >= 1_500L) {
                lastTickAppendMs = now
                (currentHistory +
                    EquityPoint(
                      timestampMillis = now,
                      totalCapital = capital.totalCapital,
                      balance = capital.balance,
                      eventType = EquityEventType.TICK,
                    ))
                  .takeLast(90)
              } else {
                val last = currentHistory.last()
                currentHistory.dropLast(1) +
                  last.copy(
                    timestampMillis = now,
                    totalCapital = capital.totalCapital,
                    balance = capital.balance,
                  )
              }

            if (now - lastHistoryPersistMs >= 1_500L || deltaCap >= 0.05) {
              lastHistoryPersistMs = now
              repository.saveEquityHistory(updated)
            }
          }
        }
    }
  }

  private fun observeChartSymbolAndTimeframe() {
    viewModelScope.launch {
      combine(
        uiState.map { it.activeChartSymbol }.distinctUntilChanged(),
        _selectedChartTimeframe,
        _activeTab,
      ) { symbol, timeframe, activeTab ->
        Triple(symbol, timeframe, activeTab)
      }
        .collect { (symbol, timeframe, activeTab) ->
          chartPollingJob?.cancel()
          if (symbol.isNullOrBlank()) {
            _chartCandles.value = emptyList()
            _chartError.value = null
            _isLoadingChart.value = false
          } else {
            startChartPolling(symbol, timeframe, activeTab == 1)
          }
        }
    }
  }

  private fun startChartPolling(
    symbol: String,
    timeframe: ChartTimeframe,
    isDashboardVisible: Boolean,
  ) {
    chartPollingJob?.cancel()
    chartPollingJob =
      viewModelScope.launch {
        while (isActive) {
          fetchChartCandlesOnce(symbol, timeframe)
          if (!isDashboardVisible) break
          delay(15_000L)
        }
      }
  }

  private suspend fun fetchChartCandlesOnce(symbol: String, timeframe: ChartTimeframe) {
    if (_chartCandles.value.isEmpty()) {
      _isLoadingChart.value = true
    }
    runCatching { repository.fetchRecentCandles(symbol, timeframe, settingsFlow.value) }
      .onSuccess { candles ->
        _chartCandles.value = candles
        _chartError.value = null
      }
      .onFailure { err ->
        if (_chartCandles.value.isEmpty()) {
          _chartError.value = err.localizedMessage ?: "No se pudieron cargar las velas"
        }
      }
    _isLoadingChart.value = false
  }

  private fun observeInstrumentForOrbBox() {
    viewModelScope.launch {
      combine(
        uiState.map { it.selectedInstrument }.distinctUntilChanged(),
        _orbSessionPreference,
      ) { instrument, pref ->
        instrument to pref
      }
        .collect { (instrument, pref) ->
          orbPollingJob?.cancel()
          if (instrument == null) {
            _orbBoxState.value = OrbBoxState.Idle
          } else {
            startOrbPolling(instrument, pref)
          }
        }
    }
  }

  private fun startOrbPolling(instrument: Instrument, preference: OrbSessionPreference) {
    orbPollingJob?.cancel()
    orbPollingJob =
      viewModelScope.launch {
        while (isActive) {
          val session = OrbSessionResolver.resolveSession(instrument, preference)
          val windowPreview = OrbSessionResolver.computeLatestWindow(session)
          if (_orbBoxState.value !is OrbBoxState.Ready) {
            _orbBoxState.value = OrbBoxState.Loading(windowPreview)
          }
          runCatching {
            repository.fetchOrbBox(instrument, preference, settingsFlow.value)
          }
            .onSuccess { box ->
              _orbBoxState.value = OrbBoxState.Ready(box)
            }
            .onFailure { err ->
              _orbBoxState.value =
                OrbBoxState.Error(
                  message = err.localizedMessage ?: "No se pudo leer la caja ORB",
                  window = windowPreview,
                )
            }

          val current = _orbBoxState.value
          if (current is OrbBoxState.Ready && current.box.isForming) {
            delay(30_000L)
          } else {
            break
          }
        }
      }
  }

  fun refreshOrbBox() {
    val instrument = uiState.value.selectedInstrument ?: return
    _orbBoxState.value = OrbBoxState.Idle
    startOrbPolling(instrument, _orbSessionPreference.value)
  }

  fun cycleOrbSessionPreference() {
    _orbBoxState.value = OrbBoxState.Idle
    _orbSessionPreference.value = _orbSessionPreference.value.next()
  }

  private fun observeOrbChart() {
    viewModelScope.launch {
      combine(
        uiState.map { it.selectedInstrument }.distinctUntilChanged(),
        _orbChartTimeframe,
      ) { instrument, timeframe ->
        instrument to timeframe
      }
        .collect { (instrument, timeframe) ->
          orbChartPollingJob?.cancel()
          if (instrument == null || !OrbSessionResolver.isAllowedOrbIndex(instrument)) {
            _orbChartState.value = OrbChartState.Hidden
          } else {
            startOrbChartPolling(instrument, timeframe)
          }
        }
    }
  }

  private fun startOrbChartPolling(instrument: Instrument, timeframe: ChartTimeframe) {
    orbChartPollingJob?.cancel()
    val indexSpec = OrbSessionResolver.resolveIndexSpec(instrument)
    if (indexSpec == null) {
      _orbChartState.value = OrbChartState.Hidden
      return
    }

    orbChartPollingJob =
      viewModelScope.launch {
        while (isActive) {
          val nowMillis = System.currentTimeMillis()
          val activeWindow =
            OrbSessionResolver.computeActiveWindow(
              session = indexSpec.session,
              nowMillis = nowMillis,
            )

          if (activeWindow == null) {
            _orbChartState.value = OrbChartState.Hidden
            // Re-check periodically so the chart appears automatically when the window opens
            delay(45_000L)
            continue
          }

          val current = _orbChartState.value
          val hasMatchingReady =
            current is OrbChartState.Ready &&
              current.snapshot.instrument.symbol == instrument.symbol &&
              current.snapshot.timeframe == timeframe

          if (!hasMatchingReady) {
            _orbChartState.value = OrbChartState.Loading(indexSpec, activeWindow)
          }

          runCatching {
            repository.fetchOrbChartSnapshot(
              instrument = instrument,
              timeframe = timeframe,
              settings = settingsFlow.value,
              nowMillis = nowMillis,
            )
          }
            .onSuccess { snapshot ->
              if (snapshot == null) {
                _orbChartState.value = OrbChartState.Hidden
              } else {
                _orbChartState.value = OrbChartState.Ready(snapshot)
              }
            }
            .onFailure { err ->
              if (!hasMatchingReady) {
                _orbChartState.value =
                  OrbChartState.Error(
                    indexSpec = indexSpec,
                    window = activeWindow,
                    message = err.localizedMessage ?: "No se pudo cargar el gráfico ORB",
                  )
              }
            }

          delay(20_000L)
        }
      }
  }

  fun selectOrbChartTimeframe(timeframe: ChartTimeframe) {
    if (_orbChartTimeframe.value == timeframe) return
    _orbChartTimeframe.value = timeframe
  }

  fun refreshOrbChart() {
    val instrument = uiState.value.selectedInstrument ?: return
    _orbChartState.value = OrbChartState.Hidden
    startOrbChartPolling(instrument, _orbChartTimeframe.value)
  }

  /**
   * Copies confirmed ORB breakout levels (direction, Entry Point, Stop Loss) into the manual
   * order form so the user can review and tap Ejecutar LIMIT manually. Never auto-submits.
   */
  fun applyOrbBreakoutLevels(snapshot: OrbChartSnapshot) {
    val bo = snapshot.breakout
    val entry = bo.entryPrice ?: return
    val sl = bo.stopLoss ?: return
    if (bo.direction == 0) return

    val targetSide = if (bo.direction == 1) OrderSide.BUY else OrderSide.SELL
    _side.value = targetSide
    _entryPriceText.value = snapshot.instrument.formatPrice(entry)
    _isCustomStopLoss.value = true
    _stopLossText.value = snapshot.instrument.formatPrice(sl)
  }

  private fun startAccountPolling() {
    accountPollingJob?.cancel()
    accountPollingJob =
      viewModelScope.launch {
        while (isActive) {
          refreshAccountOnce()
          delay(7_000L)
        }
      }
  }

  fun refreshAccountOnce() {
    val currentSettings = settingsFlow.value
    if (!currentSettings.hasCredentials) return
    viewModelScope.launch {
      _isBalanceRefreshing.value = true
      runCatching { repository.fetchAccounts(currentSettings) }
        .onSuccess { fetched ->
          _accounts.value = fetched
          _accountError.value = null
        }
        .onFailure { err ->
          _accountError.value = err.localizedMessage ?: "Error al actualizar saldo"
        }
      _isBalanceRefreshing.value = false
    }
  }

  fun loadInstruments() {
    viewModelScope.launch {
      _isLoadingInstruments.value = true
      _instrumentsError.value = null
      runCatching { repository.fetchInstruments(settingsFlow.value) }
        .onSuccess { list ->
          _instruments.value = list
        }
        .onFailure { err ->
          _instrumentsError.value = err.localizedMessage ?: "No se pudieron cargar los instrumentos"
        }
      _isLoadingInstruments.value = false
    }
  }

  fun selectInstrument(instrument: Instrument) {
    viewModelScope.launch {
      _orbSessionPreference.value = OrbSessionPreference.AUTO
      _orbBoxState.value = OrbBoxState.Idle
      _orbChartState.value = OrbChartState.Hidden
      _entryPriceText.value = ""
      _stopLossText.value = ""
      _isCustomStopLoss.value = false
      repository.updateSelectedSymbol(instrument.symbol)
    }
  }

  fun toggleFavorite(symbol: String) {
    viewModelScope.launch { repository.toggleFavorite(symbol) }
  }

  fun selectAccount(login: String) {
    viewModelScope.launch { repository.updateSelectedAccount(login) }
  }

  fun onSearchQueryChanged(query: String) {
    _searchQuery.value = query
  }

  fun onCategorySelected(category: InstrumentCategory) {
    _selectedCategory.value = category
  }

  fun onSideChanged(side: OrderSide) {
    _side.value = side
  }

  fun onEntryPriceChanged(input: String) {
    _entryPriceText.value = sanitizeDecimalInput(input)
  }

  fun onStopLossChanged(input: String) {
    _isCustomStopLoss.value = true
    _stopLossText.value = sanitizeDecimalInput(input)
  }

  fun resetStopLossToAuto() {
    _isCustomStopLoss.value = false
    val state = uiState.value
    val inst = state.selectedInstrument ?: return
    val autoSl = state.autoStopLossPrice ?: return
    _stopLossText.value = inst.formatPrice(autoSl)
  }

  fun setTpExecutionMode(mode: TpExecutionMode) {
    _tpExecutionMode.value = mode
  }

  fun fillEntryWithPrice(price: Double) {
    val instrument = uiState.value.selectedInstrument
    _entryPriceText.value = instrument?.formatPrice(price) ?: price.toString()
  }

  fun openConfirmDialog() {
    if (uiState.value.calculation.isValid && uiState.value.selectedInstrument != null) {
      _orderExecutionState.value = OrderExecutionState.Idle
      _showConfirmDialog.value = true
    }
  }

  fun dismissConfirmDialog() {
    _showConfirmDialog.value = false
  }

  fun executeLimitOrder() {
    val state = uiState.value
    val instrument = state.selectedInstrument ?: return
    val calc = state.calculation
    if (!calc.isValid) return

    if (!state.settings.hasCredentials) {
      _showConfirmDialog.value = false
      _orderExecutionState.value =
        OrderExecutionState.Error("Completa tus credenciales en Ajustes para enviar órdenes.")
      return
    }

    val useAlertOnlyTp =
      state.settings.defaultLotSize > 0.02 + 1e-9 &&
        state.tpExecutionMode == TpExecutionMode.ALERT_ONLY

    viewModelScope.launch {
      _orderExecutionState.value = OrderExecutionState.Submitting
      runCatching {
        val account =
          state.activeAccount
            ?: repository.fetchAccounts(state.settings).firstOrNull()
            ?: throw IllegalStateException("No se encontró una cuenta activa para operar.")
        val loginNum =
          account.login.toLongOrNull()
            ?: throw IllegalStateException("ID de cuenta inválido: ${account.login}")

        val roundedLimit = instrument.roundPrice(calc.entryPrice)
        val roundedSl = instrument.roundPrice(calc.stopLoss)
        val roundedTp = instrument.roundPrice(calc.takeProfit)
        val roundedVolume = instrument.roundVolume(calc.lotSize)

        val validDirection =
          when (calc.side) {
            OrderSide.BUY -> roundedSl < roundedLimit && roundedTp > roundedLimit
            OrderSide.SELL -> roundedSl > roundedLimit && roundedTp < roundedLimit
          }
        if (!validDirection) {
          throw IllegalStateException(
            "El SL o TP redondeado a ${instrument.digits} decimales coincide con el Entry. Ajusta el Ratio."
          )
        }

        val orderId =
          repository.placeLimitOrder(
            settings = state.settings,
            reality = account.reality,
            login = loginNum,
            symbol = instrument.symbol,
            side = calc.side,
            quantity = roundedVolume,
            limitPrice = roundedLimit,
            stopLoss = roundedSl,
            takeProfit = if (useAlertOnlyTp) null else roundedTp,
          )
        Triple(orderId, roundedLimit to roundedSl, roundedTp to roundedVolume)
      }
        .onSuccess { (orderId, limitSl, tpVol) ->
          _showConfirmDialog.value = false
          val (roundedLimit, roundedSl) = limitSl
          val (roundedTp, roundedVolume) = tpVol

          if (state.settings.notificationsEnabled || useAlertOnlyTp) {
            repository.addWatchedTarget(
              WatchedTpTarget(
                id = orderId ?: "wt_${System.currentTimeMillis()}",
                orderId = orderId,
                symbol = instrument.symbol,
                side = calc.side,
                entryPrice = roundedLimit,
                stopLoss = roundedSl,
                targetTpPrice = roundedTp,
                volume = roundedVolume,
                alertOnly = useAlertOnlyTp,
              )
            )
            if (state.settings.notificationsEnabled) {
              TradeAlertMonitorService.syncServiceState(getApplication(), shouldRun = true)
            }
          }

          val idText = if (!orderId.isNullOrBlank()) " (#$orderId)" else ""
          val modeNote = if (useAlertOnlyTp) " • Solo alerta en TP" else ""
          _orderExecutionState.value =
            OrderExecutionState.Success(
              message = "Orden ${calc.side.label} en ${instrument.symbol} enviada$idText$modeNote",
              orderId = orderId,
            )
          refreshAccountOnce()
          refreshPositionsOnce()
        }
        .onFailure { err ->
          _showConfirmDialog.value = false
          _orderExecutionState.value =
            OrderExecutionState.Error(
              err.localizedMessage ?: "No se pudo ejecutar la orden LIMIT"
            )
        }
    }
  }

  fun clearOrderExecutionState() {
    _orderExecutionState.value = OrderExecutionState.Idle
  }

  fun setActiveTab(tabIndex: Int) {
    _activeTab.value = tabIndex
  }

  fun selectChartSymbol(symbol: String) {
    if (_selectedChartSymbol.value != symbol) {
      _chartCandles.value = emptyList()
      _chartError.value = null
      _selectedChartSymbol.value = symbol
    }
  }

  fun selectChartTimeframe(timeframe: ChartTimeframe) {
    if (_selectedChartTimeframe.value != timeframe) {
      _chartCandles.value = emptyList()
      _chartError.value = null
      _selectedChartTimeframe.value = timeframe
    }
  }

  fun refreshPositionsAndChart() {
    viewModelScope.launch {
      refreshPositionsOnce()
      val sym = uiState.value.activeChartSymbol
      if (!sym.isNullOrBlank()) {
        fetchChartCandlesOnce(sym, _selectedChartTimeframe.value)
      }
    }
  }

  suspend fun refreshPositionsOnce() {
    val currentSettings = settingsFlow.value
    if (!currentSettings.hasCredentials) return
    val account =
      uiState.value.activeAccount
        ?: runCatching { repository.fetchAccounts(currentSettings).firstOrNull() }.getOrNull()
        ?: return
    val loginNum = account.login.toLongOrNull() ?: return

    if (_openPositions.value.isEmpty()) {
      _isLoadingPositions.value = true
    }
    runCatching {
      repository.fetchActivePositions(
        settings = currentSettings,
        reality = account.reality,
        login = loginNum,
      )
    }
      .onSuccess { list ->
        val events =
          TradeAlertEvaluator.evaluateOpenPositions(
            previousPositions = previousPositionsCache,
            currentPositions = list,
            liveQuotes = repository.liveQuotes.value,
            watchedTargets = watchedTargetsFlow.value,
            manuallyClosedIds = TradingAppContainer.manuallyClosedPositionIds,
          )
        dispatchAlertEvents(events)

        previousPositionsCache.clear()
        list.forEach { previousPositionsCache[it.id] = it }

        _openPositions.value = list
        _positionsError.value = null
      }
      .onFailure { err ->
        _positionsError.value = err.localizedMessage ?: "No se pudieron leer las operaciones abiertas"
      }
    _isLoadingPositions.value = false
  }

  fun closePosition(position: OpenPosition, requestedVolume: Double) {
    val state = uiState.value
    val currentSettings = state.settings
    if (!currentSettings.hasCredentials) {
      _positionActionState.value =
        PositionActionState.Error("Configura tus credenciales API en Ajustes.")
      return
    }

    viewModelScope.launch {
      _positionActionState.value = PositionActionState.Submitting
      runCatching {
        val account =
          state.activeAccount
            ?: repository.fetchAccounts(currentSettings).firstOrNull()
            ?: throw IllegalStateException("No se encontró una cuenta activa.")
        val loginNum =
          account.login.toLongOrNull()
            ?: throw IllegalStateException("ID de cuenta inválido: ${account.login}")

        val instrument = state.instruments.firstOrNull { it.symbol == position.symbol }
        val step = instrument?.step?.takeIf { it > 0.0 } ?: 0.01
        val isFullClose = requestedVolume >= position.volume - (step * 0.5)
        val volumeToClose =
          if (isFullClose) {
            position.volume
          } else {
            if (!position.supportsPartialClose) {
              throw IllegalStateException("El cierre parcial requiere más de 0.02 de lotaje.")
            }
            val rounded = instrument?.roundVolume(requestedVolume) ?: requestedVolume
            rounded.coerceIn(step, (position.volume - step).coerceAtLeast(step))
          }

        if (isFullClose) {
          TradingAppContainer.manuallyClosedPositionIds.add(position.id)
        }

        repository.closePosition(
          settings = currentSettings,
          reality = account.reality,
          login = loginNum,
          position = position,
          volumeToClose = volumeToClose,
        )
        volumeToClose to isFullClose
      }
        .onSuccess { (closedVol, isFull) ->
          if (isFull) {
            val matchedTarget =
              TradeAlertEvaluator.findMatchingWatchedTarget(position, watchedTargetsFlow.value)
            matchedTarget?.let { repository.removeWatchedTarget(it.id) }
          }
          val actionLabel = if (isFull) "Cierre completo" else "Cierre parcial"
          _positionActionState.value =
            PositionActionState.Success(
              "$actionLabel en ${position.symbol} (${String.format(Locale.US, "%.2f", closedVol)} L) ejecutado"
            )
          refreshPositionsOnce()
          refreshAccountOnce()
        }
        .onFailure { err ->
          TradingAppContainer.manuallyClosedPositionIds.remove(position.id)
          _positionActionState.value =
            PositionActionState.Error(
              err.localizedMessage ?: "No se pudo cerrar la operación"
            )
        }
    }
  }

  fun clearPositionActionState() {
    _positionActionState.value = PositionActionState.Idle
  }

  fun saveSettings(
    apiKeyId: String,
    apiSecret: String,
    defaultLotSize: Double,
    defaultRatio: Double,
    selectedTheme: AppThemeId,
    notificationsEnabled: Boolean,
    instantOrderMode: Boolean,
  ) {
    viewModelScope.launch {
      repository.saveSettings(
        apiKeyId = apiKeyId,
        apiSecret = apiSecret,
        defaultLotSize = defaultLotSize,
        defaultRatio = defaultRatio,
        selectedTheme = selectedTheme,
        notificationsEnabled = notificationsEnabled,
        instantOrderMode = instantOrderMode,
      )
    }
  }

  fun updateQuickLotAndRatio(defaultLotSize: Double, defaultRatio: Double) {
    viewModelScope.launch {
      repository.updateQuickLotAndRatio(defaultLotSize, defaultRatio)
    }
  }

  fun updateInstantOrderMode(enabled: Boolean) {
    viewModelScope.launch { repository.updateInstantOrderMode(enabled) }
  }

  fun updateNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.updateNotificationsEnabled(enabled) }
  }

  fun updateThemePreview(themeId: AppThemeId) {
    viewModelScope.launch { repository.updateTheme(themeId) }
  }

  override fun onCleared() {
    super.onCleared()
    // Keep WebSocket active if TradeAlertMonitorService is monitoring live positions; otherwise safe to disconnect.
    val state = uiState.value
    if (!state.settings.notificationsEnabled || (state.openPositions.isEmpty() && state.watchedTargets.isEmpty())) {
      repository.disconnectQuotes()
    }
  }

  private fun sanitizeDecimalInput(input: String): String {
    val normalized = input.replace(',', '.')
    val sb = StringBuilder()
    var hasDot = false
    for (ch in normalized) {
      if (ch.isDigit()) {
        sb.append(ch)
      } else if (ch == '.' && !hasDot) {
        hasDot = true
        if (sb.isEmpty()) sb.append('0')
        sb.append('.')
      }
    }
    return sb.toString()
  }
}
