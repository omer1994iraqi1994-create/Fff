package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AdhanVoice
import com.example.domain.CalculationMethod
import com.example.domain.CityCatalog
import com.example.domain.WakeTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fajr_settings")

enum class LocationMode(val id: String, val arabicLabel: String) {
  MANUAL("manual", "تحديد يدوي للمدينة"),
  AUTO_GPS("auto", "تحديد تلقائي (GPS)"),
}

enum class AppThemeMode(val id: String, val arabicLabel: String) {
  NIGHT("night", "الوضع الليلي (هادئ)"),
  DAY("day", "الوضع النهاري"),
  SYSTEM("system", "تلقائي حسب النظام"),
}

data class UserSettings(
  val locationMode: LocationMode = LocationMode.MANUAL,
  val cityId: String = CityCatalog.baghdad.id,
  val locationName: String = CityCatalog.baghdad.fullDisplayName,
  val latitude: Double = CityCatalog.baghdad.latitude,
  val longitude: Double = CityCatalog.baghdad.longitude,
  val timezoneId: String = CityCatalog.baghdad.timezoneId,
  val calculationMethod: CalculationMethod = CalculationMethod.IRAQI_SUNNI,
  val customFajrAngle: Double = 18.0,
  val fajrMinuteOffset: Int = 0,
  val alert30MinEnabled: Boolean = true,
  val alert10MinEnabled: Boolean = true,
  val adhanEnabled: Boolean = true,
  val adhanVoice: AdhanVoice = AdhanVoice.IRAQI,
  val adhanCustomUri: String = "",
  val wakeAlarmEnabled: Boolean = true,
  val wakeAlarmOffsetBeforeFajrMinutes: Int = 15, // 0..60 min before Fajr
  val wakeAlarmRepeatDaily: Boolean = true,
  val wakeAlarmSnoozeMinutes: Int = 5,
  val wakeTone: WakeTone = WakeTone.DAWN_CHIME,
  val wakeCustomUri: String = "",
  val vibrateEnabled: Boolean = true,
  val themeMode: AppThemeMode = AppThemeMode.NIGHT,
  val adhkarFontScale: Float = 1.0f,
) {
  val effectiveFajrAngle: Double
    get() =
      if (calculationMethod == CalculationMethod.CUSTOM) customFajrAngle
      else calculationMethod.fajrAngle
}

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val LOCATION_MODE = stringPreferencesKey("location_mode")
    val CITY_ID = stringPreferencesKey("city_id")
    val LOCATION_NAME = stringPreferencesKey("location_name")
    val LATITUDE = doublePreferencesKey("latitude")
    val LONGITUDE = doublePreferencesKey("longitude")
    val TIMEZONE_ID = stringPreferencesKey("timezone_id")
    val CALC_METHOD = stringPreferencesKey("calc_method")
    val CUSTOM_FAJR_ANGLE = doublePreferencesKey("custom_fajr_angle")
    val FAJR_MINUTE_OFFSET = intPreferencesKey("fajr_minute_offset")
    val ALERT_30_MIN = booleanPreferencesKey("alert_30_min")
    val ALERT_10_MIN = booleanPreferencesKey("alert_10_min")
    val ADHAN_ENABLED = booleanPreferencesKey("adhan_enabled")
    val ADHAN_VOICE = stringPreferencesKey("adhan_voice")
    val ADHAN_CUSTOM_URI = stringPreferencesKey("adhan_custom_uri")
    val WAKE_ALARM_ENABLED = booleanPreferencesKey("wake_alarm_enabled")
    val WAKE_ALARM_OFFSET = intPreferencesKey("wake_alarm_offset")
    val WAKE_ALARM_REPEAT = booleanPreferencesKey("wake_alarm_repeat")
    val WAKE_ALARM_SNOOZE = intPreferencesKey("wake_alarm_snooze")
    val WAKE_TONE = stringPreferencesKey("wake_tone")
    val WAKE_CUSTOM_URI = stringPreferencesKey("wake_custom_uri")
    val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ADHKAR_FONT_SCALE = floatPreferencesKey("adhkar_font_scale")
  }

  val settingsFlow: Flow<UserSettings> =
    context.dataStore.data.map { prefs ->
      UserSettings(
        locationMode =
          if (prefs[Keys.LOCATION_MODE] == LocationMode.AUTO_GPS.id) LocationMode.AUTO_GPS
          else LocationMode.MANUAL,
        cityId = prefs[Keys.CITY_ID] ?: CityCatalog.baghdad.id,
        locationName = prefs[Keys.LOCATION_NAME] ?: CityCatalog.baghdad.fullDisplayName,
        latitude = prefs[Keys.LATITUDE] ?: CityCatalog.baghdad.latitude,
        longitude = prefs[Keys.LONGITUDE] ?: CityCatalog.baghdad.longitude,
        timezoneId = prefs[Keys.TIMEZONE_ID] ?: CityCatalog.baghdad.timezoneId,
        calculationMethod = CalculationMethod.fromId(prefs[Keys.CALC_METHOD]),
        customFajrAngle = prefs[Keys.CUSTOM_FAJR_ANGLE] ?: 18.0,
        fajrMinuteOffset = prefs[Keys.FAJR_MINUTE_OFFSET] ?: 0,
        alert30MinEnabled = prefs[Keys.ALERT_30_MIN] ?: true,
        alert10MinEnabled = prefs[Keys.ALERT_10_MIN] ?: true,
        adhanEnabled = prefs[Keys.ADHAN_ENABLED] ?: true,
        adhanVoice = AdhanVoice.fromId(prefs[Keys.ADHAN_VOICE]),
        adhanCustomUri = prefs[Keys.ADHAN_CUSTOM_URI] ?: "",
        wakeAlarmEnabled = prefs[Keys.WAKE_ALARM_ENABLED] ?: true,
        wakeAlarmOffsetBeforeFajrMinutes = prefs[Keys.WAKE_ALARM_OFFSET] ?: 15,
        wakeAlarmRepeatDaily = prefs[Keys.WAKE_ALARM_REPEAT] ?: true,
        wakeAlarmSnoozeMinutes = prefs[Keys.WAKE_ALARM_SNOOZE] ?: 5,
        wakeTone = WakeTone.fromId(prefs[Keys.WAKE_TONE]),
        wakeCustomUri = prefs[Keys.WAKE_CUSTOM_URI] ?: "",
        vibrateEnabled = prefs[Keys.VIBRATE_ENABLED] ?: true,
        themeMode =
          when (prefs[Keys.THEME_MODE]) {
            AppThemeMode.DAY.id -> AppThemeMode.DAY
            AppThemeMode.SYSTEM.id -> AppThemeMode.SYSTEM
            else -> AppThemeMode.NIGHT
          },
        adhkarFontScale = prefs[Keys.ADHKAR_FONT_SCALE] ?: 1.0f,
      )
    }

  suspend fun getCurrentSettings(): UserSettings = settingsFlow.first()

  suspend fun updateLocationManualCity(
    cityId: String,
    name: String,
    lat: Double,
    lon: Double,
    timezoneId: String,
  ) {
    context.dataStore.edit {
      it[Keys.LOCATION_MODE] = LocationMode.MANUAL.id
      it[Keys.CITY_ID] = cityId
      it[Keys.LOCATION_NAME] = name
      it[Keys.LATITUDE] = lat
      it[Keys.LONGITUDE] = lon
      it[Keys.TIMEZONE_ID] = timezoneId
    }
  }

  suspend fun updateLocationAutoGps(
    name: String,
    lat: Double,
    lon: Double,
    timezoneId: String,
  ) {
    context.dataStore.edit {
      it[Keys.LOCATION_MODE] = LocationMode.AUTO_GPS.id
      it[Keys.CITY_ID] = "gps"
      it[Keys.LOCATION_NAME] = name
      it[Keys.LATITUDE] = lat
      it[Keys.LONGITUDE] = lon
      it[Keys.TIMEZONE_ID] = timezoneId
    }
  }

  suspend fun updateCalculationMethod(method: CalculationMethod) {
    context.dataStore.edit { it[Keys.CALC_METHOD] = method.id }
  }

  suspend fun updateCustomFajrAngle(angle: Double) {
    context.dataStore.edit {
      it[Keys.CALC_METHOD] = CalculationMethod.CUSTOM.id
      it[Keys.CUSTOM_FAJR_ANGLE] = angle.coerceIn(12.0, 22.0)
    }
  }

  suspend fun updateFajrMinuteOffset(offset: Int) {
    context.dataStore.edit { it[Keys.FAJR_MINUTE_OFFSET] = offset.coerceIn(-20, 20) }
  }

  suspend fun setAlert30Min(enabled: Boolean) {
    context.dataStore.edit { it[Keys.ALERT_30_MIN] = enabled }
  }

  suspend fun setAlert10Min(enabled: Boolean) {
    context.dataStore.edit { it[Keys.ALERT_10_MIN] = enabled }
  }

  suspend fun setAdhanEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.ADHAN_ENABLED] = enabled }
  }

  suspend fun setAdhanVoice(voice: AdhanVoice, customUri: String? = null) {
    context.dataStore.edit {
      it[Keys.ADHAN_VOICE] = voice.id
      if (customUri != null) it[Keys.ADHAN_CUSTOM_URI] = customUri
    }
  }

  suspend fun setWakeAlarmEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.WAKE_ALARM_ENABLED] = enabled }
  }

  suspend fun setWakeAlarmOffset(minutesBeforeFajr: Int) {
    context.dataStore.edit { it[Keys.WAKE_ALARM_OFFSET] = minutesBeforeFajr.coerceIn(0, 60) }
  }

  suspend fun setWakeAlarmRepeatDaily(repeat: Boolean) {
    context.dataStore.edit { it[Keys.WAKE_ALARM_REPEAT] = repeat }
  }

  suspend fun setWakeAlarmSnoozeMinutes(minutes: Int) {
    context.dataStore.edit { it[Keys.WAKE_ALARM_SNOOZE] = minutes.coerceIn(1, 30) }
  }

  suspend fun setWakeTone(tone: WakeTone, customUri: String? = null) {
    context.dataStore.edit {
      it[Keys.WAKE_TONE] = tone.id
      if (customUri != null) it[Keys.WAKE_CUSTOM_URI] = customUri
    }
  }

  suspend fun setVibrateEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.VIBRATE_ENABLED] = enabled }
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.id }
  }

  suspend fun setAdhkarFontScale(scale: Float) {
    context.dataStore.edit { it[Keys.ADHKAR_FONT_SCALE] = scale.coerceIn(0.85f, 1.5f) }
  }
}
