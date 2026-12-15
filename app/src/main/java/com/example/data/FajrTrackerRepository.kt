package com.example.data

import com.example.data.db.FajrLogDao
import com.example.data.db.FajrLogEntity
import com.example.data.db.FajrStatus
import com.example.domain.HijriDateFormatter
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class DaySummary(
  val dateKey: String,
  val dayShortArabic: String,
  val dayNumber: Int,
  val status: FajrStatus?,
  val inMosque: Boolean,
)

data class TrackerStats(
  val currentStreak: Int,
  val bestStreak: Int,
  val weeklyCompleted: Int,
  val weeklyTotal: Int,
  val monthlyCompleted: Int,
  val monthlyTotal: Int,
  val monthlyOnTime: Int,
  val monthlyQada: Int,
  val monthlyMosqueCount: Int,
  val totalLoggedCount: Int,
  val last7Days: List<DaySummary>,
  val logsByDate: Map<String, FajrLogEntity>,
)

class FajrTrackerRepository(private val dao: FajrLogDao) {

  fun observeAllLogs(): Flow<List<FajrLogEntity>> = dao.observeAllLogs()

  fun observeLogForDate(dateKey: String): Flow<FajrLogEntity?> = dao.observeLogForDate(dateKey)

  fun observeStats(timezoneId: String): Flow<TrackerStats> =
    dao.observeAllLogs().map { logs -> computeStats(logs, timezoneId) }

  suspend fun logPrayer(
    dateKey: String,
    status: FajrStatus,
    prayedInMosque: Boolean,
    fajrTimeText: String,
    hijriDateText: String,
    note: String = "",
  ) {
    dao.upsertLog(
      FajrLogEntity(
        dateKey = dateKey,
        status = status.id,
        prayedInMosque = prayedInMosque,
        fajrTimeText = fajrTimeText,
        hijriDateText = hijriDateText,
        loggedAtMillis = System.currentTimeMillis(),
        note = note,
      )
    )
  }

  suspend fun removeLog(dateKey: String) {
    dao.deleteByDate(dateKey)
  }

  companion object {
    private val shortArabicDays =
      mapOf(
        Calendar.SATURDAY to "سبت",
        Calendar.SUNDAY to "أحد",
        Calendar.MONDAY to "إثن",
        Calendar.TUESDAY to "ثلا",
        Calendar.WEDNESDAY to "أرب",
        Calendar.THURSDAY to "خميس",
        Calendar.FRIDAY to "جمعة",
      )

    fun computeStats(logs: List<FajrLogEntity>, timezoneId: String): TrackerStats {
      val logsMap = logs.associateBy { it.dateKey }
      val tz = TimeZone.getTimeZone(timezoneId)
      val todayCal = Calendar.getInstance(tz)

      fun isPrayerCompleted(entity: FajrLogEntity?): Boolean {
        if (entity == null) return false
        return entity.status == FajrStatus.ON_TIME.id || entity.status == FajrStatus.QADA.id
      }

      fun isOnTime(entity: FajrLogEntity?): Boolean = entity?.status == FajrStatus.ON_TIME.id

      // Last 7 days (oldest -> today)
      val last7Days = mutableListOf<DaySummary>()
      var weeklyCompleted = 0
      for (offset in 6 downTo 0) {
        val c = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -offset) }
        val key = HijriDateFormatter.dateKeyForMillis(c.timeInMillis, timezoneId)
        val entry = logsMap[key]
        val st = entry?.let { FajrStatus.fromId(it.status) }
        if (isPrayerCompleted(entry)) weeklyCompleted++
        last7Days.add(
          DaySummary(
            dateKey = key,
            dayShortArabic = shortArabicDays[c.get(Calendar.DAY_OF_WEEK)] ?: "",
            dayNumber = c.get(Calendar.DAY_OF_MONTH),
            status = st,
            inMosque = entry?.prayedInMosque == true,
          )
        )
      }

      // Last 30 days
      var monthlyCompleted = 0
      var monthlyOnTime = 0
      var monthlyQada = 0
      var monthlyMosque = 0
      for (offset in 0 until 30) {
        val c = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -offset) }
        val key = HijriDateFormatter.dateKeyForMillis(c.timeInMillis, timezoneId)
        val entry = logsMap[key]
        if (entry != null) {
          when (FajrStatus.fromId(entry.status)) {
            FajrStatus.ON_TIME -> {
              monthlyCompleted++
              monthlyOnTime++
              if (entry.prayedInMosque) monthlyMosque++
            }
            FajrStatus.QADA -> {
              monthlyCompleted++
              monthlyQada++
              if (entry.prayedInMosque) monthlyMosque++
            }
            FajrStatus.MISSED -> {}
          }
        }
      }

      // Current streak (consecutive days praying Fajr on time or logged; if today is not yet logged, start checking from yesterday)
      val todayKey = HijriDateFormatter.dateKeyForMillis(todayCal.timeInMillis, timezoneId)
      val todayCompleted = isPrayerCompleted(logsMap[todayKey])
      var currentStreak = 0
      val startOffset = if (todayCompleted) 0 else 1
      for (offset in startOffset until 3650) {
        val c = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -offset) }
        val key = HijriDateFormatter.dateKeyForMillis(c.timeInMillis, timezoneId)
        if (isPrayerCompleted(logsMap[key])) {
          currentStreak++
        } else {
          break
        }
      }

      // Best historical streak across sorted dateKeys
      val completedDates =
        logs
          .filter { isPrayerCompleted(it) }
          .map { it.dateKey }
          .distinct()
          .sorted()

      var bestStreak = 0
      var running = 0
      var prevDayMillis: Long? = null
      for (dateStr in completedDates) {
        val parts = dateStr.split("-")
        if (parts.size == 3) {
          val c =
            Calendar.getInstance(tz).apply {
              set(Calendar.YEAR, parts[0].toIntOrNull() ?: 2026)
              set(Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
              set(Calendar.DAY_OF_MONTH, parts[2].toIntOrNull() ?: 1)
              set(Calendar.HOUR_OF_DAY, 12)
              set(Calendar.MINUTE, 0)
              set(Calendar.SECOND, 0)
              set(Calendar.MILLISECOND, 0)
            }
          val millis = c.timeInMillis
          if (prevDayMillis != null && kotlin.math.abs((millis - prevDayMillis) - 86_400_000L) < 10_000_000L) {
            running++
          } else {
            running = 1
          }
          if (running > bestStreak) bestStreak = running
          prevDayMillis = millis
        }
      }
      bestStreak = maxOf(bestStreak, currentStreak)

      val totalCompleted = logs.count { isPrayerCompleted(it) }

      return TrackerStats(
        currentStreak = currentStreak,
        bestStreak = bestStreak,
        weeklyCompleted = weeklyCompleted,
        weeklyTotal = 7,
        monthlyCompleted = monthlyCompleted,
        monthlyTotal = 30,
        monthlyOnTime = monthlyOnTime,
        monthlyQada = monthlyQada,
        monthlyMosqueCount = monthlyMosque,
        totalLoggedCount = totalCompleted,
        last7Days = last7Days,
        logsByDate = logsMap,
      )
    }
  }
}
