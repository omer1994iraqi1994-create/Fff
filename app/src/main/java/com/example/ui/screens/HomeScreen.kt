package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.FajrStatus
import com.example.data.prefs.AppThemeMode
import com.example.domain.AdhkarRepository
import com.example.domain.DhikrCategory
import com.example.ui.FajrUiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalFajrColors
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun HomeScreen(
  uiState: FajrUiState,
  onConfirmFajr: (FajrStatus, Boolean) -> Unit,
  onToggleTheme: (AppThemeMode) -> Unit,
  onOpenLocationSettings: () -> Unit,
  onOpenAlarmsTab: () -> Unit,
  onStopAudio: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fajrColors = LocalFajrColors.current
  val isNight = fajrColors.isNight
  val heroDrawable = if (isNight) R.drawable.img_fajr_night_hero else R.drawable.img_fajr_dawn_hero
  val bgColor = MaterialTheme.colorScheme.background

  var prayedInMosque by remember { mutableStateOf(false) }

  val virtues = remember {
    AdhkarRepository.allItems.filter { it.category == DhikrCategory.FAJR_VIRTUES }
  }
  val dailyHadith = remember(uiState.todayDateKey) {
    val idx = (uiState.todayDateKey.hashCode().let { if (it < 0) -it else it }) % virtues.size
    virtues[idx]
  }

  val animatedProgress by
    animateFloatAsState(
      targetValue = uiState.nightProgress,
      animationSpec = spring(),
      label = "night_progress",
    )

  LazyColumn(
    modifier = modifier.fillMaxSize().background(bgColor),
    contentPadding = PaddingValues(bottom = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Atmospheric Hero Header with Night/Dawn Sky, Location, Dates & Countdown Ring
    item {
      Box(modifier = Modifier.fillMaxWidth()) {
        Image(
          painter = painterResource(id = heroDrawable),
          contentDescription = "خلفية سماء الفجر",
          modifier = Modifier.fillMaxWidth().height(420.dp),
          contentScale = ContentScale.Crop,
        )

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(420.dp)
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      bgColor.copy(alpha = if (isNight) 0.45f else 0.25f),
                      bgColor.copy(alpha = if (isNight) 0.55f else 0.35f),
                      bgColor,
                    )
                )
              )
        )

        Column(
          modifier =
            Modifier.fillMaxWidth()
              .widthIn(max = 640.dp)
              .align(Alignment.TopCenter)
              .statusBarsPadding()
              .padding(horizontal = 20.dp, vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Top Bar: Location Pill + Theme Switch
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              modifier =
                Modifier.weight(1f, fill = false)
                  .clip(RoundedCornerShape(50))
                  .clickable(onClick = onOpenLocationSettings)
                  .testTag("home_location_chip"),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
              shape = RoundedCornerShape(50),
              tonalElevation = 4.dp,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.LocationOn,
                  contentDescription = "الموقع الحالي",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = uiState.settings.locationName,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
              shape = CircleShape,
            ) {
              IconButton(
                onClick = {
                  onToggleTheme(if (isNight) AppThemeMode.DAY else AppThemeMode.NIGHT)
                },
                modifier = Modifier.testTag("home_theme_toggle"),
              ) {
                Icon(
                  imageVector = if (isNight) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                  contentDescription = if (isNight) "التبديل للوضع النهاري" else "التبديل للوضع الليلي",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Dual Hijri & Gregorian Date Banner
          Text(
            text = "${uiState.dateInfo.weekdayArabic} • ${uiState.dateInfo.hijriDateArabic}",
            fontFamily = AmiriFontFamily,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = if (isNight) Color.White else MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("home_hijri_date"),
          )
          Text(
            text = uiState.dateInfo.gregorianDateArabic,
            style = MaterialTheme.typography.bodyMedium,
            color =
              if (isNight) Color.White.copy(alpha = 0.82f)
              else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("home_gregorian_date"),
          )

          Spacer(modifier = Modifier.height(20.dp))

          // Circular Fajr Countdown Ring
          val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
          val arcColor = MaterialTheme.colorScheme.primary
          Box(
            modifier = Modifier.size(236.dp),
            contentAlignment = Alignment.Center,
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val strokeWidth = 12.dp.toPx()
              drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
              )
              drawArc(
                color = arcColor,
                startAngle = 135f,
                sweepAngle = 270f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
              )
            }

            Surface(
              modifier = Modifier.size(200.dp),
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
              tonalElevation = 6.dp,
            ) {
              Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text =
                    if (uiState.isCountdownForTomorrow) "فجر الغد"
                    else "أذان الفجر اليوم",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = uiState.nextFajr?.formattedArabic12Hour() ?: "--:--",
                  style = MaterialTheme.typography.displayMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.testTag("home_fajr_time"),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "الوقت المتبقي",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = uiState.countdownFormatted,
                  style = MaterialTheme.typography.titleLarge,
                  color = fajrColors.goldAccent,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.testTag("home_countdown"),
                )
              }
            }
          }
        }
      }
    }

    // Active audio playback banner if playing
    if (uiState.activeAudioLabel != null) {
      item {
        Card(
          modifier =
            Modifier.fillMaxWidth()
              .widthIn(max = 640.dp)
              .padding(horizontal = 20.dp, vertical = 6.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "يُشغَّل الآن: ${uiState.activeAudioLabel}",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Button(onClick = onStopAudio, modifier = Modifier.testTag("home_stop_audio")) {
              Text("إيقاف")
            }
          }
        }
      }
    }

    // 2. Today's Fajr Confirmation Card
    item {
      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        val todayLog = uiState.todayLog
        val streak = uiState.trackerStats?.currentStreak ?: 0

        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "متابعة صلاة الفجر اليوم",
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text =
                    if (todayLog != null)
                      "الحالة المسجلة: ${FajrStatus.fromId(todayLog.status).arabicLabel}" +
                        if (todayLog.prayedInMosque) " • في المسجد" else ""
                    else "أكّد أداء صلاة الفجر لحفظ سلسلتك اليومية",
                  style = MaterialTheme.typography.bodyMedium,
                  color =
                    if (todayLog != null) fajrColors.success
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Surface(
                color = fajrColors.goldContainer,
                shape = RoundedCornerShape(14.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = fajrColors.goldAccent,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "$streak يوم",
                    style = MaterialTheme.typography.labelLarge,
                    color = fajrColors.goldAccent,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedVisibility(visible = todayLog == null) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  FilterChip(
                    selected = prayedInMosque,
                    onClick = { prayedInMosque = !prayedInMosque },
                    label = { Text("صليت جماعة في المسجد") },
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Filled.Mosque,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                    },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = fajrColors.successContainer,
                        selectedLabelColor = fajrColors.success,
                        selectedLeadingIconColor = fajrColors.success,
                      ),
                    modifier = Modifier.testTag("home_mosque_chip"),
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Button(
                    onClick = { onConfirmFajr(FajrStatus.ON_TIME, prayedInMosque) },
                    modifier = Modifier.weight(1.4f).height(50.dp).testTag("confirm_fajr_button"),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = fajrColors.success,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                      ),
                    shape = MaterialTheme.shapes.medium,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.CheckCircle,
                      contentDescription = null,
                      modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("أدّيت الفجر في وقتها")
                  }

                  OutlinedButton(
                    onClick = { onConfirmFajr(FajrStatus.QADA, false) },
                    modifier = Modifier.weight(0.9f).height(50.dp).testTag("confirm_qada_button"),
                    shape = MaterialTheme.shapes.medium,
                  ) {
                    Text("قضاءً")
                  }
                }
              }
            }

            AnimatedVisibility(visible = todayLog != null) {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                color = fajrColors.successContainer,
                shape = MaterialTheme.shapes.medium,
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "تم تسجيل الصلاة",
                    tint = fajrColors.success,
                    modifier = Modifier.size(26.dp),
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Text(
                    text = "تقبل الله طاعتك! تم توثيق صلاة الفجر لهذا اليوم في سجلك.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = fajrColors.success,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }

        // 3. Active Fajr Alerts & Alarm Schedule Card (Strictly Fajr Only)
        val nextMillis = uiState.nextFajr?.fajrTimeMillis
        val tzId = uiState.settings.timezoneId
        Card(
          modifier =
            Modifier.fillMaxWidth()
              .clip(MaterialTheme.shapes.large)
              .clickable(onClick = onOpenAlarmsTab)
              .testTag("home_alarms_summary_card"),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "جدول تنبيهات ومنبه الفجر",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "تعديل",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }

            ScheduleRow(
              icon = Icons.Outlined.Schedule,
              label = "تنبيه قبل الفجر بـ 30 دقيقة",
              timeText =
                if (uiState.settings.alert30MinEnabled && nextMillis != null)
                  formatOffsetTime(nextMillis - 30 * 60_000L, tzId)
                else "متوقف",
              active = uiState.settings.alert30MinEnabled,
            )
            ScheduleRow(
              icon = Icons.Outlined.Schedule,
              label = "تنبيه قبل الفجر بـ 10 دقائق",
              timeText =
                if (uiState.settings.alert10MinEnabled && nextMillis != null)
                  formatOffsetTime(nextMillis - 10 * 60_000L, tzId)
                else "متوقف",
              active = uiState.settings.alert10MinEnabled,
            )
            ScheduleRow(
              icon = Icons.Filled.Alarm,
              label =
                if (uiState.settings.wakeAlarmOffsetBeforeFajrMinutes == 0)
                  "منبه الاستيقاظ (عند الأذان)"
                else "منبه الاستيقاظ (قبل ${uiState.settings.wakeAlarmOffsetBeforeFajrMinutes} د)",
              timeText =
                if (uiState.settings.wakeAlarmEnabled && nextMillis != null)
                  formatOffsetTime(
                    nextMillis - uiState.settings.wakeAlarmOffsetBeforeFajrMinutes * 60_000L,
                    tzId,
                  )
                else "متوقف",
              active = uiState.settings.wakeAlarmEnabled,
            )
            ScheduleRow(
              icon = Icons.Filled.NotificationsActive,
              label = "أذان الفجر (${uiState.settings.adhanVoice.arabicName.substringBefore(" (")})",
              timeText =
                if (uiState.settings.adhanEnabled && nextMillis != null)
                  uiState.nextFajr.formattedArabic12Hour()
                else "متوقف",
              active = uiState.settings.adhanEnabled,
            )
          }
        }

        // 4. Authentic Hadith Card
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "من فضل صلاة الفجر • ${dailyHadith.title}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = dailyHadith.arabicText,
              fontFamily = AmiriFontFamily,
              fontSize = 20.sp,
              lineHeight = 32.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = dailyHadith.source,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ScheduleRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  timeText: String,
  active: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint =
          if (active) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color =
          if (active) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = timeText,
      style = MaterialTheme.typography.labelLarge,
      color =
        if (active) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

fun formatOffsetTime(millis: Long, timezoneId: String): String {
  val cal = Calendar.getInstance(TimeZone.getTimeZone(timezoneId)).apply { timeInMillis = millis }
  val h24 = cal.get(Calendar.HOUR_OF_DAY)
  val m = cal.get(Calendar.MINUTE)
  val period = if (h24 < 12) "ص" else "م"
  val h12 =
    when {
      h24 == 0 -> 12
      h24 > 12 -> h24 - 12
      else -> h24
    }
  return String.format(Locale.US, "%02d:%02d %s", h12, m, period)
}
