package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.alarm.AlarmScheduler
import com.example.alarm.AudioPlaybackState
import com.example.alarm.FajrAudioService
import com.example.alarm.LocationHelper
import com.example.data.FajrTrackerRepository
import com.example.data.TrackerStats
import com.example.data.db.FajrDatabase
import com.example.data.db.FajrLogEntity
import com.example.data.db.FajrStatus
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.prefs.UserSettings
import com.example.domain.AdhanVoice
import com.example.domain.CalculationMethod
import com.example.domain.CityLocation
import com.example.domain.DualDateInfo
import com.example.domain.FajrCalculator
import com.example.domain.FajrTimeResult
import com.example.domain.HijriDateFormatter
import com.example.domain.WakeTone
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FajrUiState(
  val settings: UserSettings = UserSettings(),
  val todayFajr: FajrTimeResult? = null,
  val nextFajr: FajrTimeResult? = null,
  val isCountdownForTomorrow: Boolean = false,
  val remainingMillis: Long = 0L,
  val countdownFormatted: String = "00:00:00",
  val nightProgress: Float = 0.5f,
  val dateInfo: DualDateInfo = HijriDateFormatter.formatForMillis(System.currentTimeMillis(), "Asia/Baghdad"),
  val todayDateKey: String = HijriDateFormatter.dateKeyForMillis(System.currentTimeMillis(), "Asia/Baghdad"),
  val todayLog: FajrLogEntity? = null,
  val trackerStats: TrackerStats? = null,
  val activeAudioLabel: String? = null,
  val isDetectingLocation: Boolean = false,
  val statusMessage: String? = null,
  val adhkarCounts: Map<String, Int> = emptyMap(),
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FajrViewModel(application: Application) : AndroidViewModel(application) {

  private val context = application.applicationContext
  private val prefsRepo = UserPreferencesRepository(context)
  private val trackerRepo = FajrTrackerRepository(FajrDatabase.getInstance(context).fajrLogDao())

  private val tickerFlow = flow {
    while (true) {
      emit(System.currentTimeMillis())
      delay(1_000L)
    }
  }

  private val isDetectingLocation = MutableStateFlow(false)
  private val statusMessage = MutableStateFlow<String?>(null)
  private val adhkarCounts = MutableStateFlow<Map<String, Int>>(emptyMap())

  private val statsFlow =
    prefsRepo.settingsFlow.flatMapLatest { settings ->
      trackerRepo.observeStats(settings.timezoneId)
    }

  val uiState: StateFlow<FajrUiState> =
    combine(
        prefsRepo.settingsFlow,
        tickerFlow,
        statsFlow,
        AudioPlaybackState.activeAudioLabel,
        combine(isDetectingLocation, statusMessage, adhkarCounts) { a, b, c -> Triple(a, b, c) },
      ) { settings, nowMillis, stats, playingLabel, aux ->
        val tz = TimeZone.getTimeZone(settings.timezoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val todayFajr =
          FajrCalculator.calculateFajrForDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            latitude = settings.latitude,
            longitude = settings.longitude,
            timezoneId = settings.timezoneId,
            fajrAngle = settings.effectiveFajrAngle,
            minuteOffset = settings.fajrMinuteOffset,
          )
        val nextFajr =
          FajrCalculator.calculateNextFajr(
            nowMillis = nowMillis,
            latitude = settings.latitude,
            longitude = settings.longitude,
            timezoneId = settings.timezoneId,
            fajrAngle = settings.effectiveFajrAngle,
            minuteOffset = settings.fajrMinuteOffset,
          )
        val isTomorrow = nextFajr.fajrTimeMillis > todayFajr.fajrTimeMillis
        val remaining = (nextFajr.fajrTimeMillis - nowMillis).coerceAtLeast(0L)

        // Progress across 24h cycle toward next Fajr
        val progress = (1f - (remaining.toFloat() / 86_400_000f)).coerceIn(0.05f, 1f)

        val totalSec = remaining / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        val countdownStr = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)

        val dateInfo = HijriDateFormatter.formatForMillis(nowMillis, settings.timezoneId)
        val todayKey = HijriDateFormatter.dateKeyForMillis(nowMillis, settings.timezoneId)
        val todayLog = stats.logsByDate[todayKey]

        FajrUiState(
          settings = settings,
          todayFajr = todayFajr,
          nextFajr = nextFajr,
          isCountdownForTomorrow = isTomorrow,
          remainingMillis = remaining,
          countdownFormatted = countdownStr,
          nightProgress = progress,
          dateInfo = dateInfo,
          todayDateKey = todayKey,
          todayLog = todayLog,
          trackerStats = stats,
          activeAudioLabel = playingLabel,
          isDetectingLocation = aux.first,
          statusMessage = aux.second,
          adhkarCounts = aux.third,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FajrUiState(),
      )

  init {
    viewModelScope.launch {
      prefsRepo.settingsFlow.collect { settings ->
        AlarmScheduler.scheduleAllAlarms(context, settings)
      }
    }
  }

  fun clearStatusMessage() {
    statusMessage.value = null
  }

  fun selectCity(city: CityLocation) {
    viewModelScope.launch {
      prefsRepo.updateLocationManualCity(
        cityId = city.id,
        name = city.fullDisplayName,
        lat = city.latitude,
        lon = city.longitude,
        timezoneId = city.timezoneId,
      )
      statusMessage.value = "تم تحديث الموقع إلى ${city.fullDisplayName}"
    }
  }

  fun saveManualCoordinates(name: String, lat: Double, lon: Double) {
    viewModelScope.launch {
      val cleanName = name.ifBlank { String.format(Locale.US, "موقع مخصص (%.2f, %.2f)", lat, lon) }
      prefsRepo.updateLocationManualCity(
        cityId = "custom_coords",
        name = cleanName,
        lat = lat.coerceIn(-89.9, 89.9),
        lon = lon.coerceIn(-180.0, 180.0),
        timezoneId = TimeZone.getDefault().id,
      )
      statusMessage.value = "تم حفظ الإحداثيات بنجاح"
    }
  }

  fun detectLocationAutomatically() {
    if (isDetectingLocation.value) return
    viewModelScope.launch {
      isDetectingLocation.value = true
      val res = LocationHelper.detectCurrentLocation(context)
      res
        .onSuccess { loc ->
          prefsRepo.updateLocationAutoGps(
            name = loc.displayName,
            lat = loc.latitude,
            lon = loc.longitude,
            timezoneId = loc.timezoneId,
          )
          statusMessage.value = "تم تحديد موقعك: ${loc.displayName}"
        }
        .onFailure { err ->
          statusMessage.value = err.message ?: "تعذّر تحديد الموقع تلقائياً"
        }
      isDetectingLocation.value = false
    }
  }

  fun setCalculationMethod(method: CalculationMethod) {
    viewModelScope.launch { prefsRepo.updateCalculationMethod(method) }
  }

  fun setCustomFajrAngle(angle: Double) {
    viewModelScope.launch { prefsRepo.updateCustomFajrAngle(angle) }
  }

  fun setFajrMinuteOffset(offset: Int) {
    viewModelScope.launch { prefsRepo.updateFajrMinuteOffset(offset) }
  }

  fun setAlert30Min(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAlert30Min(enabled) }
  }

  fun setAlert10Min(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAlert10Min(enabled) }
  }

  fun setAdhanEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setAdhanEnabled(enabled) }
  }

  fun setAdhanVoice(voice: AdhanVoice, customUri: String? = null) {
    viewModelScope.launch { prefsRepo.setAdhanVoice(voice, customUri) }
  }

  fun setWakeAlarmEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setWakeAlarmEnabled(enabled) }
  }

  fun setWakeAlarmOffset(minutesBeforeFajr: Int) {
    viewModelScope.launch { prefsRepo.setWakeAlarmOffset(minutesBeforeFajr) }
  }

  fun setWakeAlarmRepeatDaily(repeat: Boolean) {
    viewModelScope.launch { prefsRepo.setWakeAlarmRepeatDaily(repeat) }
  }

  fun setWakeAlarmSnoozeMinutes(minutes: Int) {
    viewModelScope.launch { prefsRepo.setWakeAlarmSnoozeMinutes(minutes) }
  }

  fun setWakeTone(tone: WakeTone, customUri: String? = null) {
    viewModelScope.launch { prefsRepo.setWakeTone(tone, customUri) }
  }

  fun setVibrateEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setVibrateEnabled(enabled) }
  }

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { prefsRepo.setThemeMode(mode) }
  }

  fun setAdhkarFontScale(scale: Float) {
    viewModelScope.launch { prefsRepo.setAdhkarFontScale(scale) }
  }

  fun confirmTodayFajr(status: FajrStatus, prayedInMosque: Boolean) {
    viewModelScope.launch {
      val state = uiState.value
      val fajrText = state.todayFajr?.formattedArabic12Hour() ?: ""
      trackerRepo.logPrayer(
        dateKey = state.todayDateKey,
        status = status,
        prayedInMosque = prayedInMosque,
        fajrTimeText = fajrText,
        hijriDateText = state.dateInfo.hijriDateArabic,
      )
      statusMessage.value =
        if (status == FajrStatus.ON_TIME) "بارك الله فيك! تم تسجيل صلاة الفجر في وقتها."
        else "تم تسجيل صلاة الفجر في السجل اليومي."
    }
  }

  fun logPrayerForDate(
    dateKey: String,
    status: FajrStatus,
    prayedInMosque: Boolean,
    hijriText: String,
    fajrTimeText: String,
    note: String = "",
  ) {
    viewModelScope.launch {
      trackerRepo.logPrayer(
        dateKey = dateKey,
        status = status,
        prayedInMosque = prayedInMosque,
        fajrTimeText = fajrTimeText,
        hijriDateText = hijriText,
        note = note,
      )
      statusMessage.value = "تم تحديث سجل اليوم بنجاح"
    }
  }

  fun deletePrayerLog(dateKey: String) {
    viewModelScope.launch {
      trackerRepo.removeLog(dateKey)
      statusMessage.value = "تم حذف السجل المحدد"
    }
  }

  fun previewAdhanVoice(voice: AdhanVoice) {
    val state = uiState.value
    if (voice == AdhanVoice.SYSTEM_CUSTOM) {
      val uri = state.settings.adhanCustomUri
      if (uri.isNotBlank()) {
        startPreviewUri(uri, voice.arabicName)
      } else {
        statusMessage.value = "اختر نغمة مخصصة من جهازك أولاً"
      }
      return
    }
    startPreviewRaw(voice.rawResId ?: R.raw.adhan_iraqi, voice.arabicName)
  }

  fun previewWakeTone(tone: WakeTone) {
    val state = uiState.value
    when (tone) {
      WakeTone.DAWN_CHIME -> startPreviewRaw(R.raw.alarm_dawn_chime, tone.arabicName)
      WakeTone.BRIGHT_BELL -> startPreviewRaw(R.raw.alarm_bright_bell, tone.arabicName)
      WakeTone.ADHAN_SELECTED -> previewAdhanVoice(state.settings.adhanVoice)
      WakeTone.SYSTEM_ALARM -> {
        val uri = state.settings.wakeCustomUri
        if (uri.isNotBlank()) startPreviewUri(uri, tone.arabicName)
        else statusMessage.value = "اختر نغمة منبه من جهازك أولاً"
      }
    }
  }

  fun testFullWakeAlarmNow() {
    val fajrText = uiState.value.nextFajr?.formattedArabic12Hour() ?: ""
    val snoozeMin = uiState.value.settings.wakeAlarmSnoozeMinutes
    val intent =
      Intent(context, FajrAudioService::class.java).apply {
        action = FajrAudioService.CMD_PLAY_WAKE_ALARM
        putExtra(FajrAudioService.EXTRA_FAJR_TIME, fajrText)
        putExtra(FajrAudioService.EXTRA_SNOOZE_MIN, snoozeMin)
      }
    ContextCompat.startForegroundService(context, intent)
  }

  fun stopAudioPlayback() {
    val intent =
      Intent(context, FajrAudioService::class.java).apply { action = FajrAudioService.CMD_STOP }
    context.startService(intent)
  }

  private fun startPreviewRaw(rawResId: Int, label: String) {
    val intent =
      Intent(context, FajrAudioService::class.java).apply {
        action = FajrAudioService.CMD_PREVIEW_RAW
        putExtra(FajrAudioService.EXTRA_RAW_RES, rawResId)
        putExtra(FajrAudioService.EXTRA_LABEL, label)
      }
    ContextCompat.startForegroundService(context, intent)
  }

  private fun startPreviewUri(uri: String, label: String) {
    val intent =
      Intent(context, FajrAudioService::class.java).apply {
        action = FajrAudioService.CMD_PREVIEW_URI
        putExtra(FajrAudioService.EXTRA_AUDIO_URI, uri)
        putExtra(FajrAudioService.EXTRA_LABEL, label)
      }
    ContextCompat.startForegroundService(context, intent)
  }

  fun incrementDhikrCount(dhikrId: String, target: Int) {
    val current = adhkarCounts.value[dhikrId] ?: 0
    val next = if (current >= target) target else current + 1
    adhkarCounts.value = adhkarCounts.value + (dhikrId to next)
  }

  fun resetDhikrCount(dhikrId: String) {
    adhkarCounts.value = adhkarCounts.value - dhikrId
  }

  fun resetAllDhikrCounts() {
    adhkarCounts.value = emptyMap()
  }
}
