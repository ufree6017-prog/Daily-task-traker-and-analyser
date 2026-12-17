package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cadenceDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "cadence_preferences")

enum class ThemeMode(val code: Int, val label: String) {
  SYSTEM(0, "System"),
  LIGHT(1, "Light"),
  DARK(2, "Dark");

  companion object {
    fun fromCode(code: Int): ThemeMode = entries.firstOrNull { it.code == code } ?: SYSTEM
  }
}

data class UserPreferences(
  val dailyTargetMinutes: Int = 480,
  val restDayEpochDays: Set<Long> = emptySet(),
  val themeMode: ThemeMode = ThemeMode.LIGHT,
)

class PreferencesManager(private val context: Context) {
  private object Keys {
    val DAILY_TARGET_MINUTES = intPreferencesKey("daily_target_minutes")
    val REST_DAY_EPOCH_DAYS = stringSetPreferencesKey("rest_day_epoch_days")
    val THEME_MODE = intPreferencesKey("theme_mode")
  }

  val preferencesFlow: Flow<UserPreferences> =
    context.cadenceDataStore.data.map { prefs ->
      val target = (prefs[Keys.DAILY_TARGET_MINUTES] ?: 480).coerceIn(60, 960)
      val restDays =
        (prefs[Keys.REST_DAY_EPOCH_DAYS] ?: emptySet())
          .mapNotNull { it.toLongOrNull() }
          .toSet()
      val theme = ThemeMode.fromCode(prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.code)
      UserPreferences(
        dailyTargetMinutes = target,
        restDayEpochDays = restDays,
        themeMode = theme,
      )
    }

  suspend fun setDailyTargetMinutes(minutes: Int) {
    context.cadenceDataStore.edit { prefs ->
      prefs[Keys.DAILY_TARGET_MINUTES] = minutes.coerceIn(60, 960)
    }
  }

  suspend fun toggleRestDay(epochDay: Long) {
    context.cadenceDataStore.edit { prefs ->
      val current = (prefs[Keys.REST_DAY_EPOCH_DAYS] ?: emptySet()).toMutableSet()
      val key = epochDay.toString()
      if (current.contains(key)) current.remove(key) else current.add(key)
      prefs[Keys.REST_DAY_EPOCH_DAYS] = current
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.cadenceDataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.code }
  }
}
