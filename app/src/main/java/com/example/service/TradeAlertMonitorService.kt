package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.data.local.SettingsPreferences
import com.example.data.repository.TradingRepository
import com.example.domain.model.Instrument
import com.example.domain.model.OpenPosition
import com.example.domain.model.TradeAlertEvaluator
import com.example.domain.model.TradeAlertEvent
import com.example.domain.model.TradeCalculator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object TradingAppContainer {
  @Volatile private var repositoryInstance: TradingRepository? = null
  @Volatile private var notificationHelperInstance: TradeNotificationHelper? = null
  val manuallyClosedPositionIds: MutableSet<String> = ConcurrentHashMap.newKeySet()

  fun repository(context: Context): TradingRepository =
    repositoryInstance
      ?: synchronized(this) {
        repositoryInstance
          ?: TradingRepository(SettingsPreferences(context.applicationContext)).also {
            repositoryInstance = it
          }
      }

  fun notifications(context: Context): TradeNotificationHelper =
    notificationHelperInstance
      ?: synchronized(this) {
        notificationHelperInstance
          ?: TradeNotificationHelper(context.applicationContext).also {
            notificationHelperInstance = it
          }
      }
}

class TradeAlertMonitorService : Service() {

  companion object {
    fun syncServiceState(
      context: Context,
      shouldRun: Boolean,
    ) {
      val appCtx = context.applicationContext
      val intent = Intent(appCtx, TradeAlertMonitorService::class.java)
      if (shouldRun) {
        runCatching { ContextCompat.startForegroundService(appCtx, intent) }
      } else {
        runCatching { appCtx.stopService(intent) }
      }
    }
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var monitorJob: Job? = null
  private val previousPositions = mutableMapOf<String, OpenPosition>()
  private var instrumentsCache: Map<String, Instrument> = emptyMap()

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val notificationHelper = TradingAppContainer.notifications(this)
    val initialNotif = notificationHelper.buildOngoingMonitorNotification(0, 0)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        TradeNotificationHelper.MONITOR_NOTIFICATION_ID,
        initialNotif,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
      )
    } else {
      startForeground(TradeNotificationHelper.MONITOR_NOTIFICATION_ID, initialNotif)
    }

    if (monitorJob?.isActive != true) {
      startMonitorLoop()
    }
    return START_STICKY
  }

  private fun startMonitorLoop() {
    val repository = TradingAppContainer.repository(this)
    val notifications = TradingAppContainer.notifications(this)

    monitorJob =
      serviceScope.launch {
        while (isActive) {
          val settings = repository.settingsFlow.first()
          val watched = repository.watchedTpTargetsFlow.first()

          if (!settings.hasCredentials || !settings.notificationsEnabled) {
            stopSelf()
            break
          }

          if (instrumentsCache.isEmpty()) {
            runCatching { repository.fetchInstruments(settings) }
              .onSuccess { list -> instrumentsCache = list.associateBy { it.symbol } }
          }

          val accounts = runCatching { repository.fetchAccounts(settings) }.getOrNull().orEmpty()
          val activeAccount =
            accounts.firstOrNull { it.login == settings.selectedAccountLogin }
              ?: accounts.firstOrNull()
          val loginNum = activeAccount?.login?.toLongOrNull()

          if (activeAccount != null && loginNum != null) {
            val openPositions =
              runCatching {
                repository.fetchActivePositions(settings, activeAccount.reality, loginNum)
              }
                .getOrNull()

            if (openPositions != null) {
              val symbolsToWatch =
                (openPositions.map { it.symbol } + watched.map { it.symbol }).toSet()
              if (symbolsToWatch.isNotEmpty()) {
                repository.subscribeToSymbols(symbolsToWatch)
              }

              val events =
                TradeAlertEvaluator.evaluateOpenPositions(
                  previousPositions = previousPositions,
                  currentPositions = openPositions,
                  liveQuotes = repository.liveQuotes.value,
                  watchedTargets = watched,
                  manuallyClosedIds = TradingAppContainer.manuallyClosedPositionIds,
                )

              val currencySym =
                when (activeAccount.currency.uppercase(Locale.US)) {
                  "EUR" -> "€"
                  "GBP" -> "£"
                  "JPY" -> "¥"
                  else -> "$"
                }

              events.forEach { event ->
                when (event) {
                  is TradeAlertEvent.StopLossHit -> {
                    val inst = instrumentsCache[event.symbol]
                    val priceText =
                      inst?.formatPrice(event.triggerPrice) ?: event.triggerPrice.toString()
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
                    val inst = instrumentsCache[event.symbol]
                    val priceText =
                      inst?.formatPrice(event.triggerPrice) ?: event.triggerPrice.toString()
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

              previousPositions.clear()
              openPositions.forEach { previousPositions[it.id] = it }

              if (openPositions.isEmpty() && watched.isEmpty()) {
                stopSelf()
                break
              }

              val updatedNotif =
                notifications.buildOngoingMonitorNotification(
                  activeCount = openPositions.size,
                  watchedCount = watched.size,
                )
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                  TradeNotificationHelper.MONITOR_NOTIFICATION_ID,
                  updatedNotif,
                  ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
              } else {
                startForeground(TradeNotificationHelper.MONITOR_NOTIFICATION_ID, updatedNotif)
              }
            }
          }

          delay(5_000L)
        }
      }
  }

  override fun onDestroy() {
    super.onDestroy()
    serviceScope.cancel()
  }
}
