package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppThemeId
import com.example.domain.model.EquityEventType
import com.example.domain.model.EquityPoint
import com.example.domain.model.OrderSide
import com.example.domain.model.UserSettings
import com.example.domain.model.WatchedTpTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "simplefx_prefs")

class SettingsPreferences(private val context: Context) {

  private object Keys {
    val API_KEY_ID = stringPreferencesKey("api_key_id")
    val API_SECRET = stringPreferencesKey("api_secret")
    val DEFAULT_LOT_SIZE = doublePreferencesKey("default_lot_size")
    val DEFAULT_RATIO = doublePreferencesKey("default_ratio")
    val SELECTED_THEME = stringPreferencesKey("selected_theme")
    val SELECTED_SYMBOL = stringPreferencesKey("selected_symbol")
    val SELECTED_ACCOUNT_LOGIN = stringPreferencesKey("selected_account_login")
    val FAVORITE_SYMBOLS = stringSetPreferencesKey("favorite_symbols")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val WATCHED_TP_TARGETS_JSON = stringPreferencesKey("watched_tp_targets_json")
    val EQUITY_HISTORY_JSON = stringPreferencesKey("equity_history_json")
    val INSTANT_ORDER_MODE = booleanPreferencesKey("instant_order_mode")
    val LAST_UPDATE_CHECK_MILLIS = longPreferencesKey("last_update_check_millis")
  }

  val settingsFlow: Flow<UserSettings> =
    context.dataStore.data.map { prefs ->
      UserSettings(
        apiKeyId = prefs[Keys.API_KEY_ID] ?: "",
        apiSecret = prefs[Keys.API_SECRET] ?: "",
        defaultLotSize = prefs[Keys.DEFAULT_LOT_SIZE] ?: UserSettings.DEFAULT_LOT_SIZE,
        defaultRatio = prefs[Keys.DEFAULT_RATIO] ?: UserSettings.DEFAULT_RATIO,
        selectedTheme = AppThemeId.fromKey(prefs[Keys.SELECTED_THEME]),
        selectedSymbol = prefs[Keys.SELECTED_SYMBOL] ?: "BTCUSD",
        selectedAccountLogin = prefs[Keys.SELECTED_ACCOUNT_LOGIN] ?: "",
        favoriteSymbols = prefs[Keys.FAVORITE_SYMBOLS] ?: emptySet(),
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        instantOrderMode = prefs[Keys.INSTANT_ORDER_MODE] ?: false,
      )
    }

  val watchedTpTargetsFlow: Flow<List<WatchedTpTarget>> =
    context.dataStore.data.map { prefs ->
      parseWatchedTargets(prefs[Keys.WATCHED_TP_TARGETS_JSON].orEmpty())
    }

  val equityHistoryFlow: Flow<List<EquityPoint>> =
    context.dataStore.data.map { prefs ->
      parseEquityHistory(prefs[Keys.EQUITY_HISTORY_JSON].orEmpty())
    }

  suspend fun saveSettings(
    apiKeyId: String,
    apiSecret: String,
    defaultLotSize: Double,
    defaultRatio: Double,
    selectedTheme: AppThemeId,
    notificationsEnabled: Boolean,
    instantOrderMode: Boolean,
  ) {
    context.dataStore.edit { prefs ->
      prefs[Keys.API_KEY_ID] = apiKeyId.trim()
      prefs[Keys.API_SECRET] = apiSecret.trim()
      prefs[Keys.DEFAULT_LOT_SIZE] = defaultLotSize.coerceAtLeast(0.0001)
      prefs[Keys.DEFAULT_RATIO] = defaultRatio.coerceAtLeast(0.01)
      prefs[Keys.SELECTED_THEME] = selectedTheme.key
      prefs[Keys.NOTIFICATIONS_ENABLED] = notificationsEnabled
      prefs[Keys.INSTANT_ORDER_MODE] = instantOrderMode
    }
  }

  suspend fun updateQuickLotAndRatio(defaultLotSize: Double, defaultRatio: Double) {
    context.dataStore.edit { prefs ->
      prefs[Keys.DEFAULT_LOT_SIZE] = defaultLotSize.coerceAtLeast(0.0001)
      prefs[Keys.DEFAULT_RATIO] = defaultRatio.coerceAtLeast(0.01)
    }
  }

  suspend fun updateInstantOrderMode(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.INSTANT_ORDER_MODE] = enabled }
  }

  suspend fun updateTheme(themeId: AppThemeId) {
    context.dataStore.edit { prefs -> prefs[Keys.SELECTED_THEME] = themeId.key }
  }

  suspend fun updateNotificationsEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun updateSelectedSymbol(symbol: String) {
    context.dataStore.edit { prefs -> prefs[Keys.SELECTED_SYMBOL] = symbol }
  }

  suspend fun updateSelectedAccount(login: String) {
    context.dataStore.edit { prefs -> prefs[Keys.SELECTED_ACCOUNT_LOGIN] = login }
  }

  suspend fun toggleFavoriteSymbol(symbol: String) {
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITE_SYMBOLS] ?: emptySet()
      prefs[Keys.FAVORITE_SYMBOLS] =
        if (symbol in current) current - symbol else current + symbol
    }
  }

  suspend fun addWatchedTarget(target: WatchedTpTarget) {
    context.dataStore.edit { prefs ->
      val current = parseWatchedTargets(prefs[Keys.WATCHED_TP_TARGETS_JSON].orEmpty())
      val updated = (current.filterNot { it.id == target.id } + target).takeLast(30)
      prefs[Keys.WATCHED_TP_TARGETS_JSON] = serializeWatchedTargets(updated)
    }
  }

  suspend fun removeWatchedTarget(targetId: String) {
    context.dataStore.edit { prefs ->
      val current = parseWatchedTargets(prefs[Keys.WATCHED_TP_TARGETS_JSON].orEmpty())
      val updated = current.filterNot { it.id == targetId }
      prefs[Keys.WATCHED_TP_TARGETS_JSON] = serializeWatchedTargets(updated)
    }
  }

  suspend fun saveEquityHistory(points: List<EquityPoint>) {
    val trimmed = points.takeLast(90)
    context.dataStore.edit { prefs ->
      prefs[Keys.EQUITY_HISTORY_JSON] = serializeEquityHistory(trimmed)
    }
  }

  suspend fun getLastUpdateCheckMillis(): Long =
    context.dataStore.data.first()[Keys.LAST_UPDATE_CHECK_MILLIS] ?: 0L

  suspend fun setLastUpdateCheckMillis(timestampMillis: Long) {
    context.dataStore.edit { prefs ->
      prefs[Keys.LAST_UPDATE_CHECK_MILLIS] = timestampMillis
    }
  }

  private fun parseWatchedTargets(raw: String): List<WatchedTpTarget> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val sideStr = obj.optString("side", "BUY")
          add(
            WatchedTpTarget(
              id = obj.optString("id"),
              orderId = obj.optString("orderId").takeIf { it.isNotBlank() },
              symbol = obj.optString("symbol"),
              side = if (sideStr == "SELL") OrderSide.SELL else OrderSide.BUY,
              entryPrice = obj.optDouble("entryPrice", 0.0),
              stopLoss = obj.optDouble("stopLoss", 0.0),
              targetTpPrice = obj.optDouble("targetTpPrice", 0.0),
              volume = obj.optDouble("volume", 0.0),
              alertOnly = obj.optBoolean("alertOnly", false),
              createdAtMillis = obj.optLong("createdAtMillis", 0L),
            )
          )
        }
      }.filter { it.id.isNotBlank() && it.symbol.isNotBlank() }
    }.getOrDefault(emptyList())
  }

  private fun serializeWatchedTargets(list: List<WatchedTpTarget>): String {
    val arr = JSONArray()
    list.forEach { t ->
      arr.put(
        JSONObject().apply {
          put("id", t.id)
          put("orderId", t.orderId.orEmpty())
          put("symbol", t.symbol)
          put("side", t.side.apiValue)
          put("entryPrice", t.entryPrice)
          put("stopLoss", t.stopLoss)
          put("targetTpPrice", t.targetTpPrice)
          put("volume", t.volume)
          put("alertOnly", t.alertOnly)
          put("createdAtMillis", t.createdAtMillis)
        }
      )
    }
    return arr.toString()
  }

  private fun parseEquityHistory(raw: String): List<EquityPoint> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val typeName = obj.optString("eventType", "TICK")
          val eventType =
            runCatching { EquityEventType.valueOf(typeName) }.getOrDefault(EquityEventType.TICK)
          val capital = obj.optDouble("totalCapital", Double.NaN)
          val balance = obj.optDouble("balance", Double.NaN)
          if (capital.isFinite() && balance.isFinite()) {
            add(
              EquityPoint(
                timestampMillis = obj.optLong("timestampMillis", 0L),
                totalCapital = capital,
                balance = balance,
                eventType = eventType,
              )
            )
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun serializeEquityHistory(list: List<EquityPoint>): String {
    val arr = JSONArray()
    list.forEach { p ->
      arr.put(
        JSONObject().apply {
          put("timestampMillis", p.timestampMillis)
          put("totalCapital", p.totalCapital)
          put("balance", p.balance)
          put("eventType", p.eventType.name)
        }
      )
    }
    return arr.toString()
  }
}
