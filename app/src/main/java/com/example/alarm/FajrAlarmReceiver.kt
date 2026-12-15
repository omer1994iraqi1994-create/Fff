package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.data.FajrTrackerRepository
import com.example.data.db.FajrDatabase
import com.example.data.db.FajrStatus
import com.example.data.prefs.UserPreferencesRepository
import com.example.domain.HijriDateFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FajrAlarmReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    val fajrTimeText = intent.getStringExtra(AlarmScheduler.EXTRA_FAJR_TIME_TEXT) ?: ""
    val pendingResult = goAsync()

    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefsRepo = UserPreferencesRepository(context.applicationContext)
        val settings = prefsRepo.getCurrentSettings()

        when (action) {
          AlarmScheduler.ACTION_PRE_FAJR_30 -> {
            startAudioService(context) {
              this.action = FajrAudioService.CMD_PLAY_PRE_ALERT
              putExtra(FajrAudioService.EXTRA_MINUTES_LEFT, 30)
              putExtra(FajrAudioService.EXTRA_FAJR_TIME, fajrTimeText)
            }
            AlarmScheduler.scheduleAllAlarms(context, settings)
          }
          AlarmScheduler.ACTION_PRE_FAJR_10 -> {
            startAudioService(context) {
              this.action = FajrAudioService.CMD_PLAY_PRE_ALERT
              putExtra(FajrAudioService.EXTRA_MINUTES_LEFT, 10)
              putExtra(FajrAudioService.EXTRA_FAJR_TIME, fajrTimeText)
            }
            AlarmScheduler.scheduleAllAlarms(context, settings)
          }
          AlarmScheduler.ACTION_FAJR_ADHAN -> {
            startAudioService(context) {
              this.action = FajrAudioService.CMD_PLAY_ADHAN
              putExtra(FajrAudioService.EXTRA_FAJR_TIME, fajrTimeText)
            }
            AlarmScheduler.scheduleAllAlarms(context, settings)
          }
          AlarmScheduler.ACTION_WAKE_UP_ALARM -> {
            startAudioService(context) {
              this.action = FajrAudioService.CMD_PLAY_WAKE_ALARM
              putExtra(FajrAudioService.EXTRA_FAJR_TIME, fajrTimeText)
              putExtra(FajrAudioService.EXTRA_SNOOZE_MIN, settings.wakeAlarmSnoozeMinutes)
            }
            if (settings.wakeAlarmRepeatDaily) {
              AlarmScheduler.scheduleAllAlarms(context, settings)
            } else {
              prefsRepo.setWakeAlarmEnabled(false)
            }
          }
          AlarmScheduler.ACTION_SNOOZE_ALARM -> {
            // If triggered from notification snooze button while ringing, schedule snooze & stop audio;
            // if triggered by scheduled snooze alarm (no extra flag), ring wake alarm.
            val isFromNotificationButton = intent.getBooleanExtra("is_snooze_click", false)
            if (isFromNotificationButton) {
              AlarmScheduler.scheduleSnooze(context, settings.wakeAlarmSnoozeMinutes, fajrTimeText)
              stopAudioService(context)
            } else {
              startAudioService(context) {
                this.action = FajrAudioService.CMD_PLAY_WAKE_ALARM
                putExtra(FajrAudioService.EXTRA_FAJR_TIME, fajrTimeText)
                putExtra(FajrAudioService.EXTRA_SNOOZE_MIN, settings.wakeAlarmSnoozeMinutes)
              }
            }
          }
          AlarmScheduler.ACTION_DISMISS_AUDIO -> {
            stopAudioService(context)
          }
          AlarmScheduler.ACTION_MARK_PRAYED -> {
            stopAudioService(context)
            val now = System.currentTimeMillis()
            val dateKey = HijriDateFormatter.dateKeyForMillis(now, settings.timezoneId)
            val hijri = HijriDateFormatter.formatForMillis(now, settings.timezoneId).hijriDateArabic
            val repo = FajrTrackerRepository(FajrDatabase.getInstance(context).fajrLogDao())
            repo.logPrayer(
              dateKey = dateKey,
              status = FajrStatus.ON_TIME,
              prayedInMosque = false,
              fajrTimeText = fajrTimeText,
              hijriDateText = hijri,
            )
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun startAudioService(context: Context, configure: Intent.() -> Unit) {
    val serviceIntent = Intent(context, FajrAudioService::class.java).apply(configure)
    ContextCompat.startForegroundService(context, serviceIntent)
  }

  private fun stopAudioService(context: Context) {
    val serviceIntent =
      Intent(context, FajrAudioService::class.java).apply { action = FajrAudioService.CMD_STOP }
    context.startService(serviceIntent)
  }
}
