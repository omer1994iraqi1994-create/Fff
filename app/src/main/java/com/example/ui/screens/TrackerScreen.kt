package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.db.FajrLogEntity
import com.example.data.db.FajrStatus
import com.example.domain.FajrCalculator
import com.example.domain.HijriDateFormatter
import com.example.ui.FajrUiState
import com.example.ui.FajrViewModel
import com.example.ui.theme.LocalFajrColors
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun TrackerScreen(
  uiState: FajrUiState,
  viewModel: FajrViewModel,
  modifier: Modifier = Modifier,
) {
  val fajrColors = LocalFajrColors.current
  val stats = uiState.trackerStats
  val tzId = uiState.settings.timezoneId

  val initialCal = remember(tzId) { Calendar.getInstance(TimeZone.getTimeZone(tzId)) }
  var displayYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
  var displayMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH) + 1) } // 1..12

  var editingDateKey by remember { mutableStateOf<String?>(null) }
  var editingMillis by remember { mutableStateOf<Long?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
        Text(
          text = "متابعة وسجل صلاة الفجر",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "سجل يومي محفوظ محلياً لمتابعة التزامك الأسبوعي والشهري",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // 1. Streak Cards Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        StatHighlightCard(
          icon = Icons.Filled.LocalFireDepartment,
          title = "الأيام المتتالية",
          value = "${stats?.currentStreak ?: 0} يوم",
          accent = fajrColors.goldAccent,
          container = fajrColors.goldContainer,
          modifier = Modifier.weight(1f).testTag("tracker_current_streak"),
        )
        StatHighlightCard(
          icon = Icons.Filled.EmojiEvents,
          title = "أفضل سلسلة",
          value = "${stats?.bestStreak ?: 0} يوم",
          accent = fajrColors.success,
          container = fajrColors.successContainer,
          modifier = Modifier.weight(1f).testTag("tracker_best_streak"),
        )
      }
    }

    // 2. Weekly & Monthly Analytics
    item {
      val weeklyDone = stats?.weeklyCompleted ?: 0
      val weeklyPct = ((weeklyDone / 7f) * 100).toInt()
      val monthlyDone = stats?.monthlyCompleted ?: 0
      val monthlyPct = ((monthlyDone / 30f) * 100).toInt()

      Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Text(
            text = "الإحصائيات الأسبوعية والشهرية",
            style = MaterialTheme.typography.titleLarge,
          )

          // Weekly progress
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("الأسبوع الأخير (7 أيام)", style = MaterialTheme.typography.titleMedium)
              Text(
                "$weeklyDone / 7 ($weeklyPct%)",
                style = MaterialTheme.typography.labelLarge,
                color = fajrColors.success,
              )
            }
            LinearProgressIndicator(
              progress = { (weeklyDone / 7f).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
              color = fajrColors.success,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
          }

          // 7-day dots strip
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            (stats?.last7Days ?: emptyList()).forEach { day ->
              val bg =
                when (day.status) {
                  FajrStatus.ON_TIME -> fajrColors.success
                  FajrStatus.QADA -> fajrColors.goldAccent
                  FajrStatus.MISSED -> MaterialTheme.colorScheme.error
                  null -> MaterialTheme.colorScheme.surfaceVariant
                }
              val fg =
                if (day.status != null) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant

              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Box(
                  modifier = Modifier.size(34.dp).clip(CircleShape).background(bg),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = day.dayNumber.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                  )
                }
                Text(
                  text = day.dayShortArabic,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          // Monthly progress
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("الشهر الأخير (30 يوماً)", style = MaterialTheme.typography.titleMedium)
              Text(
                "$monthlyDone / 30 ($monthlyPct%)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            LinearProgressIndicator(
              progress = { (monthlyDone / 30f).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
              color = MaterialTheme.colorScheme.primary,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MiniStatChip(
              label = "في وقتها",
              count = stats?.monthlyOnTime ?: 0,
              color = fajrColors.success,
              modifier = Modifier.weight(1f),
            )
            MiniStatChip(
              label = "في المسجد",
              count = stats?.monthlyMosqueCount ?: 0,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            MiniStatChip(
              label = "قضاءً",
              count = stats?.monthlyQada ?: 0,
              color = fajrColors.goldAccent,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // 3. Monthly Interactive Calendar
    item {
      val logsMap = stats?.logsByDate ?: emptyMap()
      CalendarMonthCard(
        year = displayYear,
        month = displayMonth,
        timezoneId = tzId,
        logsByDate = logsMap,
        onPrevMonth = {
          if (displayMonth == 1) {
            displayMonth = 12
            displayYear -= 1
          } else {
            displayMonth -= 1
          }
        },
        onNextMonth = {
          if (displayMonth == 12) {
            displayMonth = 1
            displayYear += 1
          } else {
            displayMonth += 1
          }
        },
        onDayClick = { key, millis ->
          editingDateKey = key
          editingMillis = millis
        },
      )
    }

    // 4. Daily Logs List
    val allLogs = stats?.logsByDate?.values?.sortedByDescending { it.dateKey } ?: emptyList()
    item {
      Text(
        text = "السجل اليومي المحفوظ",
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
      )
    }

    if (allLogs.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.EventAvailable,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(40.dp),
            )
            Text(
              text = "لا توجد سجلات محفوظة بعد",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "اضغط على زر تأكيد صلاة الفجر في الرئيسية أو اختر أي يوم من التقويم لتوثيق صلاتك.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    } else {
      items(allLogs.take(30), key = { it.dateKey }) { log ->
        LogItemRow(
          log = log,
          onEdit = {
            editingDateKey = log.dateKey
            editingMillis = log.loggedAtMillis
          },
          onDelete = { viewModel.deletePrayerLog(log.dateKey) },
        )
      }
    }
  }

  // Day Edit / Log Dialog
  val activeKey = editingDateKey
  if (activeKey != null) {
    val existing = stats?.logsByDate?.get(activeKey)
    val dateMillis = editingMillis ?: System.currentTimeMillis()
    DayLogEditorDialog(
      dateKey = activeKey,
      existing = existing,
      hijriText = existing?.hijriDateText ?: HijriDateFormatter.formatForMillis(dateMillis, tzId).hijriDateArabic,
      fajrTimeText =
        existing?.fajrTimeText
          ?: run {
            val parts = activeKey.split("-")
            if (parts.size == 3) {
              FajrCalculator.calculateFajrForDate(
                  year = parts[0].toIntOrNull() ?: 2026,
                  month = parts[1].toIntOrNull() ?: 1,
                  day = parts[2].toIntOrNull() ?: 1,
                  latitude = uiState.settings.latitude,
                  longitude = uiState.settings.longitude,
                  timezoneId = tzId,
                  fajrAngle = uiState.settings.effectiveFajrAngle,
                  minuteOffset = uiState.settings.fajrMinuteOffset,
                )
                .formattedArabic12Hour()
            } else ""
          },
      onDismiss = { editingDateKey = null },
      onSave = { status, mosque, hijri, fajrTxt, note ->
        viewModel.logPrayerForDate(activeKey, status, mosque, hijri, fajrTxt, note)
        editingDateKey = null
      },
      onDelete = {
        viewModel.deletePrayerLog(activeKey)
        editingDateKey = null
      },
    )
  }
}

@Composable
private fun StatHighlightCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  value: String,
  accent: Color,
  container: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = container),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
      Text(text = value, style = MaterialTheme.typography.headlineMedium, color = accent)
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun MiniStatChip(
  label: String,
  count: Int,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = MaterialTheme.shapes.small,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(text = count.toString(), style = MaterialTheme.typography.titleLarge, color = color)
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun CalendarMonthCard(
  year: Int,
  month: Int,
  timezoneId: String,
  logsByDate: Map<String, FajrLogEntity>,
  onPrevMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onDayClick: (String, Long) -> Unit,
) {
  val fajrColors = LocalFajrColors.current
  val tz = TimeZone.getTimeZone(timezoneId)
  val monthNames =
    listOf(
      "يناير",
      "فبراير",
      "مارس",
      "أبريل",
      "مايو",
      "يونيو",
      "يوليو",
      "أغسطس",
      "سبتمبر",
      "أكتوبر",
      "نوفمبر",
      "ديسمبر",
    )

  val cal =
    Calendar.getInstance(tz).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, 1)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
    }
  val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  // Week starts Saturday (Calendar.SATURDAY == 7 -> offset 0)
  val firstDow = cal.get(Calendar.DAY_OF_WEEK)
  val leadingEmpty = (firstDow - Calendar.SATURDAY + 7) % 7
  val weekHeaders = listOf("سبت", "أحد", "إثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة")
  val todayKey = HijriDateFormatter.dateKeyForMillis(System.currentTimeMillis(), timezoneId)

  Card(
    modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onPrevMonth, modifier = Modifier.testTag("calendar_prev_month")) {
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "الشهر السابق")
        }
        Text(
          text = "${monthNames.getOrElse(month - 1) { "" }} $year",
          style = MaterialTheme.typography.titleLarge,
        )
        IconButton(onClick = onNextMonth, modifier = Modifier.testTag("calendar_next_month")) {
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "الشهر التالي")
        }
      }

      Row(modifier = Modifier.fillMaxWidth()) {
        weekHeaders.forEach { header ->
          Text(
            text = header,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      val totalCells = leadingEmpty + daysInMonth
      val rows = (totalCells + 6) / 7
      for (r in 0 until rows) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          for (c in 0 until 7) {
            val idx = r * 7 + c
            val dayNum = idx - leadingEmpty + 1
            if (dayNum in 1..daysInMonth) {
              val dayCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayNum) }
              val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayNum)
              val log = logsByDate[dateKey]
              val st = log?.let { FajrStatus.fromId(it.status) }
              val isToday = dateKey == todayKey

              val cellBg =
                when (st) {
                  FajrStatus.ON_TIME -> fajrColors.successContainer
                  FajrStatus.QADA -> fajrColors.goldContainer
                  FajrStatus.MISSED -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                  null -> Color.Transparent
                }
              val cellText =
                when (st) {
                  FajrStatus.ON_TIME -> fajrColors.success
                  FajrStatus.QADA -> fajrColors.goldAccent
                  FajrStatus.MISSED -> MaterialTheme.colorScheme.error
                  null -> MaterialTheme.colorScheme.onSurface
                }

              Box(
                modifier =
                  Modifier.weight(1f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(cellBg)
                    .then(
                      if (isToday)
                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                      else Modifier
                    )
                    .clickable { onDayClick(dateKey, dayCal.timeInMillis) },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = dayNum.toString(),
                  style = MaterialTheme.typography.labelLarge,
                  color = cellText,
                  fontWeight = if (isToday || st != null) FontWeight.Bold else FontWeight.Normal,
                )
              }
            } else {
              Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LogItemRow(
  log: FajrLogEntity,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val fajrColors = LocalFajrColors.current
  val status = FajrStatus.fromId(log.status)
  val statusColor =
    when (status) {
      FajrStatus.ON_TIME -> fajrColors.success
      FajrStatus.QADA -> fajrColors.goldAccent
      FajrStatus.MISSED -> MaterialTheme.colorScheme.error
    }

  Card(
    modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).clickable(onClick = onEdit),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = if (log.prayedInMosque) Icons.Filled.Mosque else Icons.Filled.CheckCircle,
        contentDescription = null,
        tint = statusColor,
        modifier = Modifier.size(24.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = log.hijriDateText.ifBlank { log.dateKey },
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text =
            "${log.dateKey} • ${status.arabicLabel}" +
              (if (log.prayedInMosque) " • جماعة في المسجد" else "") +
              (if (log.fajrTimeText.isNotBlank()) " • الفجر: ${log.fajrTimeText}" else ""),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (log.note.isNotBlank()) {
          Text(
            text = log.note,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = "حذف السجل",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun DayLogEditorDialog(
  dateKey: String,
  existing: FajrLogEntity?,
  hijriText: String,
  fajrTimeText: String,
  onDismiss: () -> Unit,
  onSave: (FajrStatus, Boolean, String, String, String) -> Unit,
  onDelete: () -> Unit,
) {
  var selectedStatus by remember {
    mutableStateOf(existing?.let { FajrStatus.fromId(it.status) } ?: FajrStatus.ON_TIME)
  }
  var mosque by remember { mutableStateOf(existing?.prayedInMosque ?: false) }
  var note by remember { mutableStateOf(existing?.note ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("توثيق صلاة الفجر ($dateKey)") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "$hijriText • الفجر: $fajrTimeText",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FajrStatus.entries.forEach { st ->
            val selected = selectedStatus == st
            if (selected) {
              Button(
                onClick = { selectedStatus = st },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
              ) {
                Text(st.arabicLabel, style = MaterialTheme.typography.labelMedium)
              }
            } else {
              OutlinedButton(
                onClick = { selectedStatus = st },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
              ) {
                Text(st.arabicLabel, style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.clickable { mosque = !mosque },
        ) {
          Checkbox(checked = mosque, onCheckedChange = { mosque = it })
          Text("أدّيتها جماعة في المسجد")
        }
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("ملاحظة اختيارية") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(selectedStatus, mosque, hijriText, fajrTimeText, note) },
        colors = ButtonDefaults.buttonColors(),
      ) {
        Text("حفظ")
      }
    },
    dismissButton = {
      Row {
        if (existing != null) {
          TextButton(onClick = onDelete) {
            Text("حذف", color = MaterialTheme.colorScheme.error)
          }
        }
        TextButton(onClick = onDismiss) { Text("إلغاء") }
      }
    },
  )
}
