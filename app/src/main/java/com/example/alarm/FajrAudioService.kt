package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.AlarmRingingActivity
import com.example.MainActivity
import com.example.R
import com.example.data.prefs.UserPreferencesRepository
import com.example.domain.AdhanVoice
import com.example.domain.WakeTone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object AudioPlaybackState {
  private val _activeAudioLabel = MutableStateFlow<String?>(null)
  val activeAudioLabel: StateFlow<String?> = _activeAudioLabel.asStateFlow()

  internal fun setPlaying(label: String?) {
    _activeAudioLabel.value = label
  }
}

class FajrAudioService : Service() {

  companion object {
    const val CHANNEL_ALARM = "fajr_wake_alarm_channel"
    const val CHANNEL_ALERTS = "fajr_alerts_channel"
    const val NOTIF_ID_SERVICE = 401
    const val NOTIF_ID_PRE_ALERT = 402

    const val CMD_PLAY_ADHAN = "cmd_play_adhan"
    const val CMD_PLAY_WAKE_ALARM = "cmd_play_wake_alarm"
    const val CMD_PLAY_PRE_ALERT = "cmd_play_pre_alert"
    const val CMD_PREVIEW_RAW = "cmd_preview_raw"
    const val CMD_PREVIEW_URI = "cmd_preview_uri"
    const val CMD_STOP = "cmd_stop"

    const val EXTRA_RAW_RES = "extra_raw_res"
    const val EXTRA_AUDIO_URI = "extra_audio_uri"
    const val EXTRA_LABEL = "extra_label"
    const val EXTRA_MINUTES_LEFT = "extra_minutes_left"
    const val EXTRA_FAJR_TIME = "extra_fajr_time"
    const val EXTRA_SNOOZE_MIN = "extra_snooze_min"
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var mediaPlayer: MediaPlayer? = null
  private var vibrator: Vibrator? = null
  private var wakeLock: PowerManager.WakeLock? = null

  override fun onCreate() {
    super.onCreate()
    createChannels()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val safeIntent = intent
    val action = safeIntent?.action ?: CMD_STOP
    if (safeIntent == null || action == CMD_STOP) {
      stopPlaybackAndSelf()
      return START_NOT_STICKY
    }
    when (action) {
      CMD_PLAY_PRE_ALERT -> {
        val mins = safeIntent.getIntExtra(EXTRA_MINUTES_LEFT, 30)
        val fajrText = safeIntent.getStringExtra(EXTRA_FAJR_TIME) ?: ""
        startForeground(
          NOTIF_ID_SERVICE,
          buildAlertNotification(
            title = "تنبيه قبل أذان الفجر بـ $mins دقيقة",
            body = "موعد أذان الفجر اليوم: $fajrText • استعد للوضوء والصلاة.",
          ),
        )
        playAudioResource(
          rawResId = R.raw.alert_pre_fajr,
          customUri = null,
          loop = false,
          vibrate = true,
          label = "تنبيه الفجر",
          stopAfterFinish = true,
        )
      }
      CMD_PLAY_ADHAN -> {
        val fajrText = safeIntent.getStringExtra(EXTRA_FAJR_TIME) ?: ""
        startForeground(
          NOTIF_ID_SERVICE,
          buildAdhanNotification(fajrText),
        )
        scope.launch {
          val settings = UserPreferencesRepository(applicationContext).getCurrentSettings()
          val resId = settings.adhanVoice.rawResId
          val uri = settings.adhanCustomUri.takeIf { settings.adhanVoice == AdhanVoice.SYSTEM_CUSTOM && it.isNotBlank() }
          playAudioResource(
            rawResId = resId ?: R.raw.adhan_iraqi,
            customUri = uri,
            loop = false,
            vibrate = settings.vibrateEnabled,
            label = "أذان الفجر",
            stopAfterFinish = true,
          )
        }
      }
      CMD_PLAY_WAKE_ALARM -> {
        val fajrText = safeIntent.getStringExtra(EXTRA_FAJR_TIME) ?: ""
        val snoozeMin = safeIntent.getIntExtra(EXTRA_SNOOZE_MIN, 5)
        acquireWakeLock()
        startForeground(
          NOTIF_ID_SERVICE,
          buildWakeAlarmNotification(fajrText, snoozeMin),
        )
        // Also launch full-screen wake screen directly if allowed
        val alarmIntent =
          Intent(this, AlarmRingingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_FAJR_TIME, fajrText)
            putExtra(EXTRA_SNOOZE_MIN, snoozeMin)
          }
        runCatching { startActivity(alarmIntent) }

        scope.launch {
          val settings = UserPreferencesRepository(applicationContext).getCurrentSettings()
          val (resId, uri) = resolveWakeAudio(settings.wakeTone, settings.wakeCustomUri, settings.adhanVoice, settings.adhanCustomUri)
          playAudioResource(
            rawResId = resId,
            customUri = uri,
            loop = true,
            vibrate = settings.vibrateEnabled,
            label = "منبه صلاة الفجر",
            stopAfterFinish = false,
          )
        }
      }
      CMD_PREVIEW_RAW -> {
        val rawRes = safeIntent.getIntExtra(EXTRA_RAW_RES, R.raw.adhan_iraqi)
        val label = safeIntent.getStringExtra(EXTRA_LABEL) ?: "تجربة الصوت"
        startForeground(
          NOTIF_ID_SERVICE,
          buildAlertNotification(title = "جاري تجربة الصوت", body = label, withStop = true),
        )
        playAudioResource(
          rawResId = rawRes,
          customUri = null,
          loop = false,
          vibrate = false,
          label = label,
          stopAfterFinish = true,
        )
      }
      CMD_PREVIEW_URI -> {
        val uriStr = safeIntent.getStringExtra(EXTRA_AUDIO_URI)
        val label = safeIntent.getStringExtra(EXTRA_LABEL) ?: "تجربة الصوت"
        startForeground(
          NOTIF_ID_SERVICE,
          buildAlertNotification(title = "جاري تجربة الصوت", body = label, withStop = true),
        )
        playAudioResource(
          rawResId = R.raw.alarm_dawn_chime,
          customUri = uriStr,
          loop = false,
          vibrate = false,
          label = label,
          stopAfterFinish = true,
        )
      }
    }
    return START_NOT_STICKY
  }

  private fun resolveWakeAudio(
    wakeTone: WakeTone,
    wakeUri: String,
    adhanVoice: AdhanVoice,
    adhanUri: String,
  ): Pair<Int, String?> {
    return when (wakeTone) {
      WakeTone.DAWN_CHIME -> R.raw.alarm_dawn_chime to null
      WakeTone.BRIGHT_BELL -> R.raw.alarm_bright_bell to null
      WakeTone.ADHAN_SELECTED -> {
        if (adhanVoice == AdhanVoice.SYSTEM_CUSTOM && adhanUri.isNotBlank()) {
          R.raw.adhan_iraqi to adhanUri
        } else {
          (adhanVoice.rawResId ?: R.raw.adhan_iraqi) to null
        }
      }
      WakeTone.SYSTEM_ALARM -> {
        if (wakeUri.isNotBlank()) R.raw.alarm_dawn_chime to wakeUri
        else R.raw.alarm_dawn_chime to null
      }
    }
  }

  private fun playAudioResource(
    rawResId: Int,
    customUri: String?,
    loop: Boolean,
    vibrate: Boolean,
    label: String,
    stopAfterFinish: Boolean,
  ) {
    releaseMediaAndVibration()
    AudioPlaybackState.setPlaying(label)

    val attrs =
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    val mp = MediaPlayer()
    var initialized = false

    if (!customUri.isNullOrBlank()) {
      runCatching {
        mp.setAudioAttributes(attrs)
        mp.setDataSource(applicationContext, Uri.parse(customUri))
        mp.isLooping = loop
        mp.prepare()
        initialized = true
      }
    }

    if (!initialized) {
      runCatching {
        mp.reset()
        mp.setAudioAttributes(attrs)
        val afd = resources.openRawResourceFd(rawResId)
        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        afd.close()
        mp.isLooping = loop
        mp.prepare()
        initialized = true
      }
    }

    if (!initialized) {
      mp.release()
      stopPlaybackAndSelf()
      return
    }

    mp.setOnCompletionListener {
      if (!loop && stopAfterFinish) {
        stopPlaybackAndSelf()
      }
    }
    mp.setOnErrorListener { _, _, _ ->
      stopPlaybackAndSelf()
      true
    }
    mediaPlayer = mp
    mp.start()

    if (vibrate) {
      startVibration(loop)
    }
  }

  private fun startVibration(repeat: Boolean) {
    val vib =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
    vibrator = vib
    val pattern = longArrayOf(0, 600, 400, 600, 800)
    val repeatIdx = if (repeat) 0 else -1
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      vib?.vibrate(VibrationEffect.createWaveform(pattern, repeatIdx))
    } else {
      @Suppress("DEPRECATION")
      vib?.vibrate(pattern, repeatIdx)
    }
  }

  private fun acquireWakeLock() {
    val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
    if (wakeLock == null) {
      wakeLock =
        pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RafiqAlFajr::WakeAlarmLock").apply {
          setReferenceCounted(false)
          acquire(10 * 60_000L)
        }
    }
  }

  private fun releaseMediaAndVibration() {
    runCatching {
      mediaPlayer?.stop()
    }
    runCatching {
      mediaPlayer?.release()
    }
    mediaPlayer = null
    runCatching { vibrator?.cancel() }
    vibrator = null
  }

  private fun stopPlaybackAndSelf() {
    releaseMediaAndVibration()
    AudioPlaybackState.setPlaying(null)
    runCatching {
      if (wakeLock?.isHeld == true) wakeLock?.release()
    }
    wakeLock = null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } else {
      @Suppress("DEPRECATION")
      stopForeground(true)
    }
    stopSelf()
  }

  override fun onDestroy() {
    releaseMediaAndVibration()
    AudioPlaybackState.setPlaying(null)
    runCatching {
      if (wakeLock?.isHeld == true) wakeLock?.release()
    }
    scope.cancel()
    super.onDestroy()
  }

  private fun createChannels() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val alarmChannel =
        NotificationChannel(
            CHANNEL_ALARM,
            "منبه وأذان صلاة الفجر",
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = "تنبيهات الأذان ومنبه الاستيقاظ لصلاة الفجر"
            setBypassDnd(true)
            enableVibration(true)
            setSound(null, null)
          }
      val alertChannel =
        NotificationChannel(
            CHANNEL_ALERTS,
            "التنبيهات المسبقة قبل الفجر",
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = "التنبيه قبل أذان الفجر بـ 30 و10 دقائق"
            setSound(null, null)
          }
      nm.createNotificationChannel(alarmChannel)
      nm.createNotificationChannel(alertChannel)
    }
  }

  private fun buildAlertNotification(
    title: String,
    body: String,
    withStop: Boolean = true,
  ): Notification {
    val openIntent =
      PendingIntent.getActivity(
        this,
        10,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val builder =
      NotificationCompat.Builder(this, CHANNEL_ALERTS)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(openIntent)
        .setAutoCancel(true)

    if (withStop) {
      val stopPi =
        PendingIntent.getBroadcast(
          this,
          11,
          Intent(this, FajrAlarmReceiver::class.java).apply { action = AlarmScheduler.ACTION_DISMISS_AUDIO },
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      builder.addAction(0, "إيقاف الصوت", stopPi)
    }
    return builder.build()
  }

  private fun buildAdhanNotification(fajrTimeText: String): Notification {
    val openIntent =
      PendingIntent.getActivity(
        this,
        20,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val stopPi =
      PendingIntent.getBroadcast(
        this,
        21,
        Intent(this, FajrAlarmReceiver::class.java).apply { action = AlarmScheduler.ACTION_DISMISS_AUDIO },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val prayedPi =
      PendingIntent.getBroadcast(
        this,
        22,
        Intent(this, FajrAlarmReceiver::class.java).apply {
          action = AlarmScheduler.ACTION_MARK_PRAYED
          putExtra(AlarmScheduler.EXTRA_FAJR_TIME_TEXT, fajrTimeText)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(this, CHANNEL_ALARM)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle("حان الآن موعد أذان الفجر")
      .setContentText("الصلاة خير من النوم • الوقت: $fajrTimeText")
      .setPriority(NotificationCompat.PRIORITY_MAX)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setContentIntent(openIntent)
      .addAction(0, "صليت الفجر ✓", prayedPi)
      .addAction(0, "إيقاف الأذان", stopPi)
      .build()
  }

  private fun buildWakeAlarmNotification(fajrTimeText: String, snoozeMinutes: Int): Notification {
    val fullScreenIntent =
      Intent(this, AlarmRingingActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        putExtra(EXTRA_FAJR_TIME, fajrTimeText)
        putExtra(EXTRA_SNOOZE_MIN, snoozeMinutes)
      }
    val fullScreenPi =
      PendingIntent.getActivity(
        this,
        30,
        fullScreenIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val snoozePi =
      PendingIntent.getBroadcast(
        this,
        31,
        Intent(this, FajrAlarmReceiver::class.java).apply {
          action = AlarmScheduler.ACTION_SNOOZE_ALARM
          putExtra(AlarmScheduler.EXTRA_FAJR_TIME_TEXT, fajrTimeText)
          putExtra("is_snooze_click", true)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val stopPi =
      PendingIntent.getBroadcast(
        this,
        32,
        Intent(this, FajrAlarmReceiver::class.java).apply { action = AlarmScheduler.ACTION_DISMISS_AUDIO },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(this, CHANNEL_ALARM)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle("منبه صلاة الفجر")
      .setContentText("قم إلى الصلاة بارك الله فيك • الفجر: $fajrTimeText")
      .setPriority(NotificationCompat.PRIORITY_MAX)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setOngoing(true)
      .setFullScreenIntent(fullScreenPi, true)
      .setContentIntent(fullScreenPi)
      .addAction(0, "تأجيل ($snoozeMinutes د)", snoozePi)
      .addAction(0, "إيقاف", stopPi)
      .build()
  }
}
