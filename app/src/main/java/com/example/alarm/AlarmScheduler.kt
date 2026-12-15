package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.prefs.UserSettings
import com.example.domain.FajrCalculator
import java.util.Calendar
import java.util.TimeZone

object AlarmScheduler {
  const val ACTION_PRE_FAJR_30 = "com.example.action.PRE_FAJR_30"
  const val ACTION_PRE_FAJR_10 = "com.example.action.PRE_FAJR_10"
  const val ACTION_FAJR_ADHAN = "com.example.action.FAJR_ADHAN"
  const val ACTION_WAKE_UP_ALARM = "com.example.action.WAKE_UP_ALARM"
  const val ACTION_SNOOZE_ALARM = "com.example.action.SNOOZE_ALARM"
  const val ACTION_DISMISS_AUDIO = "com.example.action.DISMISS_AUDIO"
  const val ACTION_MARK_PRAYED = "com.example.action.MARK_PRAYED"

  const val EXTRA_FAJR_TIME_TEXT = "extra_fajr_time_text"

  private const val REQ_PRE_30 = 1001
  private const val REQ_PRE_10 = 1002
  private const val REQ_ADHAN = 1003
  private const val REQ_WAKE = 1004
  private const val REQ_SNOOZE = 1005

  fun canScheduleExactAlarms(context: Context): Boolean {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      am.canScheduleExactAlarms()
    } else {
      true
    }
  }

  fun scheduleAllAlarms(context: Context, settings: UserSettings) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val now = System.currentTimeMillis()

    // Calculate today's and tomorrow's Fajr
    val tz = TimeZone.getTimeZone(settings.timezoneId)
    val todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
    val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }

    val todayFajr =
      FajrCalculator.calculateFajrForDate(
        year = todayCal.get(Calendar.YEAR),
        month = todayCal.get(Calendar.MONTH) + 1,
        day = todayCal.get(Calendar.DAY_OF_MONTH),
        latitude = settings.latitude,
        longitude = settings.longitude,
        timezoneId = settings.timezoneId,
        fajrAngle = settings.effectiveFajrAngle,
        minuteOffset = settings.fajrMinuteOffset,
      )
    val tomorrowFajr =
      FajrCalculator.calculateFajrForDate(
        year = tomorrowCal.get(Calendar.YEAR),
        month = tomorrowCal.get(Calendar.MONTH) + 1,
        day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
        latitude = settings.latitude,
        longitude = settings.longitude,
        timezoneId = settings.timezoneId,
        fajrAngle = settings.effectiveFajrAngle,
        minuteOffset = settings.fajrMinuteOffset,
      )

    fun nextTriggerForOffset(minutesBeforeFajr: Int): Pair<Long, String> {
      val tToday = todayFajr.fajrTimeMillis - minutesBeforeFajr * 60_000L
      return if (tToday > now + 2_000L) {
        tToday to todayFajr.formattedArabic12Hour()
      } else {
        (tomorrowFajr.fajrTimeMillis - minutesBeforeFajr * 60_000L) to
          tomorrowFajr.formattedArabic12Hour()
      }
    }

    // 1. Pre-Fajr 30 min alert
    if (settings.alert30MinEnabled) {
      val (triggerAt, fajrText) = nextTriggerForOffset(30)
      scheduleExact(am, context, ACTION_PRE_FAJR_30, REQ_PRE_30, triggerAt, fajrText, asAlarmClock = false)
    } else {
      cancelPending(am, context, ACTION_PRE_FAJR_30, REQ_PRE_30)
    }

    // 2. Pre-Fajr 10 min alert
    if (settings.alert10MinEnabled) {
      val (triggerAt, fajrText) = nextTriggerForOffset(10)
      scheduleExact(am, context, ACTION_PRE_FAJR_10, REQ_PRE_10, triggerAt, fajrText, asAlarmClock = false)
    } else {
      cancelPending(am, context, ACTION_PRE_FAJR_10, REQ_PRE_10)
    }

    // 3. Full Fajr Adhan at Fajr time
    if (settings.adhanEnabled) {
      val (triggerAt, fajrText) = nextTriggerForOffset(0)
      scheduleExact(am, context, ACTION_FAJR_ADHAN, REQ_ADHAN, triggerAt, fajrText, asAlarmClock = true)
    } else {
      cancelPending(am, context, ACTION_FAJR_ADHAN, REQ_ADHAN)
    }

    // 4. Wake-up Alarm
    if (settings.wakeAlarmEnabled) {
      val (triggerAt, fajrText) = nextTriggerForOffset(settings.wakeAlarmOffsetBeforeFajrMinutes)
      scheduleExact(am, context, ACTION_WAKE_UP_ALARM, REQ_WAKE, triggerAt, fajrText, asAlarmClock = true)
    } else {
      cancelPending(am, context, ACTION_WAKE_UP_ALARM, REQ_WAKE)
    }
  }

  fun scheduleSnooze(context: Context, snoozeMinutes: Int, fajrTimeText: String) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val triggerAt = System.currentTimeMillis() + snoozeMinutes * 60_000L
    scheduleExact(am, context, ACTION_SNOOZE_ALARM, REQ_SNOOZE, triggerAt, fajrTimeText, asAlarmClock = true)
  }

  fun cancelSnooze(context: Context) {
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    cancelPending(am, context, ACTION_SNOOZE_ALARM, REQ_SNOOZE)
  }

  private fun scheduleExact(
    am: AlarmManager,
    context: Context,
    action: String,
    requestCode: Int,
    triggerAtMillis: Long,
    fajrTimeText: String,
    asAlarmClock: Boolean,
  ) {
    val intent =
      Intent(context, FajrAlarmReceiver::class.java).apply {
        this.action = action
        putExtra(EXTRA_FAJR_TIME_TEXT, fajrTimeText)
      }
    val pi =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    try {
      if (asAlarmClock && canScheduleExactAlarms(context)) {
        val showIntent =
          PendingIntent.getActivity(
            context,
            requestCode + 50,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
        val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
        am.setAlarmClock(info, pi)
      } else if (canScheduleExactAlarms(context)) {
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
      } else {
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
      }
    } catch (_: SecurityException) {
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }
  }

  private fun cancelPending(am: AlarmManager, context: Context, action: String, requestCode: Int) {
    val intent = Intent(context, FajrAlarmReceiver::class.java).apply { this.action = action }
    val pi =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (pi != null) {
      am.cancel(pi)
      pi.cancel()
    }
  }
}
