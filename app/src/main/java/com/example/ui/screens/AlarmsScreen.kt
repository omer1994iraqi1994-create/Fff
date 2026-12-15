package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.alarm.AlarmScheduler
import com.example.domain.AdhanVoice
import com.example.domain.WakeTone
import com.example.ui.FajrUiState
import com.example.ui.FajrViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlarmsScreen(
  uiState: FajrUiState,
  viewModel: FajrViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val settings = uiState.settings
  val nextMillis = uiState.nextFajr?.fajrTimeMillis

  val hasNotificationPermission =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else true

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  val adhanRingtoneLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
      if (res.resultCode == Activity.RESULT_OK) {
        @Suppress("DEPRECATION")
        val uri: Uri? = res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (uri != null) {
          viewModel.setAdhanVoice(AdhanVoice.SYSTEM_CUSTOM, uri.toString())
        }
      }
    }

  val wakeRingtoneLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
      if (res.resultCode == Activity.RESULT_OK) {
        @Suppress("DEPRECATION")
        val uri: Uri? = res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (uri != null) {
          viewModel.setWakeTone(WakeTone.SYSTEM_ALARM, uri.toString())
        }
      }
    }

  val canExactAlarm = AlarmScheduler.canScheduleExactAlarms(context)

  LazyColumn(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
        Text(
          text = "التنبيه والأذان ومنبه الاستيقاظ",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "يعمل المنبه والأذان بدقة حتى عند إغلاق التطبيق تماماً",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Active playback indicator
    if (uiState.activeAudioLabel != null) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "قيد التشغيل: ${uiState.activeAudioLabel}",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Button(
              onClick = { viewModel.stopAudioPlayback() },
              modifier = Modifier.testTag("alarms_stop_audio"),
            ) {
              Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("إيقاف")
            }
          }
        }
      }
    }

    // Permission prompts if missing
    if (!hasNotificationPermission || !canExactAlarm) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "صلاحيات مطلوبة لدقة التنبيه",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              Button(
                onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                modifier = Modifier.fillMaxWidth().testTag("grant_notif_permission"),
              ) {
                Text("تفعيل إشعارات الأذان والمنبه")
              }
            }
            if (!canExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
              OutlinedButton(
                onClick = {
                  runCatching {
                    val intent =
                      Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                      }
                    context.startActivity(intent)
                  }
                },
                modifier = Modifier.fillMaxWidth().testTag("grant_exact_alarm_permission"),
              ) {
                Text("السماح بالتنبيهات الدقيقة في الخلفية")
              }
            }
          }
        }
      }
    }

    // Section 1: Pre-Fajr Alerts & Adhan
    item {
      Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "التنبيهات وأذان الفجر",
              style = MaterialTheme.typography.titleLarge,
            )
          }

          ToggleRow(
            title = "تنبيه قبل الفجر بـ 30 دقيقة",
            subtitle =
              if (nextMillis != null)
                "موعد التنبيه القادم: ${formatOffsetTime(nextMillis - 30 * 60_000L, settings.timezoneId)}"
              else "تذكير للاستعداد والوتر",
            checked = settings.alert30MinEnabled,
            onCheckedChange = viewModel::setAlert30Min,
            testTag = "toggle_alert_30",
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

          ToggleRow(
            title = "تنبيه قبل الفجر بـ 10 دقائق",
            subtitle =
              if (nextMillis != null)
                "موعد التنبيه القادم: ${formatOffsetTime(nextMillis - 10 * 60_000L, settings.timezoneId)}"
              else "تذكير قبيل دخول وقت الفجر",
            checked = settings.alert10MinEnabled,
            onCheckedChange = viewModel::setAlert10Min,
            testTag = "toggle_alert_10",
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

          ToggleRow(
            title = "تشغيل أذان الفجر كاملاً",
            subtitle =
              if (nextMillis != null)
                "عند دخول الوقت: ${uiState.nextFajr.formattedArabic12Hour()}"
              else "تشغيل الأذان عند دخول الفجر",
            checked = settings.adhanEnabled,
            onCheckedChange = viewModel::setAdhanEnabled,
            testTag = "toggle_adhan_enabled",
          )

          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "اختيار صوت المؤذن",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )

          AdhanVoice.entries.forEach { voice ->
            val selected = settings.adhanVoice == voice
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    if (voice == AdhanVoice.SYSTEM_CUSTOM) {
                      val intent =
                        Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                          putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                          putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "اختر صوت الأذان")
                        }
                      adhanRingtoneLauncher.launch(intent)
                    } else {
                      viewModel.setAdhanVoice(voice)
                    }
                  }
                  .padding(vertical = 6.dp)
                  .testTag("adhan_voice_${voice.id}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selected,
                onClick = {
                  if (voice == AdhanVoice.SYSTEM_CUSTOM) {
                    val intent =
                      Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "اختر صوت الأذان")
                      }
                    adhanRingtoneLauncher.launch(intent)
                  } else {
                    viewModel.setAdhanVoice(voice)
                  }
                },
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(text = voice.arabicName, style = MaterialTheme.typography.bodyLarge)
                Text(
                  text = voice.description,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = { viewModel.previewAdhanVoice(voice) },
                modifier = Modifier.testTag("preview_adhan_${voice.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = "تجربة ${voice.arabicName}",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }

    // Section 2: Wake-up Alarm
    item {
      Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Alarm,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "منبه الاستيقاظ الخاص بالفجر",
              style = MaterialTheme.typography.titleLarge,
            )
          }

          ToggleRow(
            title = "تفعيل منبه الاستيقاظ",
            subtitle =
              if (nextMillis != null) {
                val alarmTime =
                  formatOffsetTime(
                    nextMillis - settings.wakeAlarmOffsetBeforeFajrMinutes * 60_000L,
                    settings.timezoneId,
                  )
                "يرن الساعة $alarmTime"
              } else "منبه مخصص للاستيقاظ لصلاة الفجر",
            checked = settings.wakeAlarmEnabled,
            onCheckedChange = viewModel::setWakeAlarmEnabled,
            testTag = "toggle_wake_alarm",
          )

          Text(
            text = "وقت المنبه بالنسبة لأذان الفجر",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          val offsetOptions = listOf(0, 5, 10, 15, 20, 30, 45)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            offsetOptions.forEach { min ->
              FilterChip(
                selected = settings.wakeAlarmOffsetBeforeFajrMinutes == min,
                onClick = { viewModel.setWakeAlarmOffset(min) },
                label = {
                  Text(if (min == 0) "عند الأذان" else "قبل $min د")
                },
                modifier = Modifier.testTag("wake_offset_$min"),
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

          ToggleRow(
            title = "تكرار المنبه يومياً تلقائياً",
            subtitle = "إعادة جدولة المنبه كل يوم حسب توقيت الفجر الجديد",
            checked = settings.wakeAlarmRepeatDaily,
            onCheckedChange = viewModel::setWakeAlarmRepeatDaily,
            testTag = "toggle_wake_repeat",
          )

          ToggleRow(
            title = "تفعيل الاهتزاز عند الرنين",
            subtitle = "اهتزاز متواصل مع نغمة الاستيقاظ",
            checked = settings.vibrateEnabled,
            onCheckedChange = viewModel::setVibrateEnabled,
            testTag = "toggle_wake_vibrate",
          )

          Text(
            text = "مدة التأجيل (Snooze)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3, 5, 10, 15).forEach { snooze ->
              FilterChip(
                selected = settings.wakeAlarmSnoozeMinutes == snooze,
                onClick = { viewModel.setWakeAlarmSnoozeMinutes(snooze) },
                label = { Text("$snooze دقائق") },
                modifier = Modifier.testTag("snooze_min_$snooze"),
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.VolumeUp,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "نغمة الاستيقاظ",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          WakeTone.entries.forEach { tone ->
            val selected = settings.wakeTone == tone
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    if (tone == WakeTone.SYSTEM_ALARM) {
                      val intent =
                        Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                          putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                          putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "اختر نغمة المنبه")
                        }
                      wakeRingtoneLauncher.launch(intent)
                    } else {
                      viewModel.setWakeTone(tone)
                    }
                  }
                  .padding(vertical = 6.dp)
                  .testTag("wake_tone_${tone.id}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selected,
                onClick = {
                  if (tone == WakeTone.SYSTEM_ALARM) {
                    val intent =
                      Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "اختر نغمة المنبه")
                      }
                    wakeRingtoneLauncher.launch(intent)
                  } else {
                    viewModel.setWakeTone(tone)
                  }
                },
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(text = tone.arabicName, style = MaterialTheme.typography.bodyLarge)
                Text(
                  text = tone.description,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = { viewModel.previewWakeTone(tone) },
                modifier = Modifier.testTag("preview_wake_${tone.id}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.PlayArrow,
                  contentDescription = "تجربة ${tone.arabicName}",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(6.dp))
          OutlinedButton(
            onClick = { viewModel.testFullWakeAlarmNow() },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("test_full_alarm_button"),
          ) {
            Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("تجربة شاشة منبه الاستيقاظ والتأجيل")
          }
        }
      }
    }
  }
}

@Composable
private fun ToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
