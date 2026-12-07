package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.OrderSide
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class TradeNotificationHelper(private val context: Context) {

  companion object {
    const val CHANNEL_TRADE_ALERTS = "trade_alerts_channel"
    const val CHANNEL_MONITOR_STATUS = "trade_monitor_channel"
    const val MONITOR_NOTIFICATION_ID = 7001
    const val EXTRA_OPEN_TAB = "extra_open_tab"
  }

  private val sentAlertKeys = ConcurrentHashMap.newKeySet<String>()

  init {
    ensureChannels()
  }

  fun ensureChannels() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      val alertsChannel =
        NotificationChannel(
          CHANNEL_TRADE_ALERTS,
          "Alertas de SL y TP",
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description =
            "Notificaciones inmediatas cuando una operación toca Stop Loss, Take Profit o requiere gestión parcial/total."
          enableVibration(true)
        }
      val statusChannel =
        NotificationChannel(
          CHANNEL_MONITOR_STATUS,
          "Monitor en vivo",
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = "Mantiene activas las alertas de SL/TP en segundo plano."
          setShowBadge(false)
        }
      manager.createNotificationChannel(alertsChannel)
      manager.createNotificationChannel(statusChannel)
    }
  }

  fun canPostNotifications(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun buildOngoingMonitorNotification(activeCount: Int, watchedCount: Int): Notification {
    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_TAB, 1)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        100,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val summary =
      when {
        activeCount > 0 && watchedCount > 0 ->
          "$activeCount operación(es) abierta(s) • $watchedCount alerta(s) TP activa(s)"
        activeCount > 0 ->
          "Vigilando SL/TP en vivo para $activeCount operación(es) abierta(s)"
        else ->
          "Vigilando $watchedCount alerta(s) de orden pendiente"
      }

    return NotificationCompat.Builder(context, CHANNEL_MONITOR_STATUS)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("SimpleFX Monitor en vivo")
      .setContentText(summary)
      .setOngoing(true)
      .setSilent(true)
      .setContentIntent(pendingIntent)
      .build()
  }

  fun notifyStopLossHit(
    dedupeKey: String,
    symbol: String,
    side: OrderSide,
    volume: Double,
    priceText: String,
    pnlText: String? = null,
  ) {
    if (!canPostNotifications() || !sentAlertKeys.add("sl:$dedupeKey")) return
    val sideLabel = if (side == OrderSide.BUY) "BUY" else "SELL"
    val volText = String.format(Locale.US, "%.2f", volume)
    val pnlPart = if (!pnlText.isNullOrBlank()) " ($pnlText)" else ""
    dispatchAlert(
      notificationId = ("sl:$dedupeKey").hashCode(),
      title = "Stop Loss alcanzado • $symbol",
      body = "$sideLabel $volText L tocó SL en $priceText$pnlPart.",
    )
  }

  fun notifyTakeProfitHit(
    dedupeKey: String,
    symbol: String,
    side: OrderSide,
    volume: Double,
    priceText: String,
    isAlertOnlyManagePrompt: Boolean,
    pnlText: String? = null,
  ) {
    if (!canPostNotifications() || !sentAlertKeys.add("tp:$dedupeKey")) return
    val sideLabel = if (side == OrderSide.BUY) "BUY" else "SELL"
    val volText = String.format(Locale.US, "%.2f", volume)
    val pnlPart = if (!pnlText.isNullOrBlank()) " ($pnlText)" else ""
    val title =
      if (isAlertOnlyManagePrompt) {
        "TP 1:1 alcanzado • Gestionar $symbol"
      } else {
        "Take Profit alcanzado • $symbol"
      }
    val body =
      if (isAlertOnlyManagePrompt) {
        "$sideLabel $volText L llegó a $priceText$pnlPart. Toca para cerrar completo o sacar parcial."
      } else {
        "$sideLabel $volText L tocó TP en $priceText$pnlPart."
      }
    dispatchAlert(
      notificationId = ("tp:$dedupeKey").hashCode(),
      title = title,
      body = body,
    )
  }

  private fun dispatchAlert(notificationId: Int, title: String, body: String) {
    ensureChannels()
    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_TAB, 1)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_TRADE_ALERTS)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_STATUS)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(notificationId, notification)
  }
}
