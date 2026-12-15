package com.example

import com.example.data.FajrTrackerRepository
import com.example.data.db.FajrLogEntity
import com.example.data.db.FajrStatus
import com.example.domain.CityCatalog
import com.example.domain.FajrCalculator
import com.example.domain.HijriDateFormatter
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun baghdad_fajr_winter_time_is_accurate() {
    val baghdad = CityCatalog.baghdad
    val result =
      FajrCalculator.calculateFajrForDate(
        year = 2026,
        month = 12,
        day = 15,
        latitude = baghdad.latitude,
        longitude = baghdad.longitude,
        timezoneId = baghdad.timezoneId,
        fajrAngle = 18.0,
      )
    assertEquals(5, result.hour24)
    assertTrue("Expected Fajr minute in 20..40, got ${result.minute}", result.minute in 20..40)
  }

  @Test
  fun basra_fajr_is_earlier_than_mosul_in_winter_east_west_check() {
    val basra = CityCatalog.findById("basra")
    val mosul = CityCatalog.findById("mosul")
    val rBasra =
      FajrCalculator.calculateFajrForDate(
        2026, 12, 15, basra.latitude, basra.longitude, basra.timezoneId, 18.0
      )
    val rMosul =
      FajrCalculator.calculateFajrForDate(
        2026, 12, 15, mosul.latitude, mosul.longitude, mosul.timezoneId, 18.0
      )
    assertTrue(rBasra.fajrTimeMillis < rMosul.fajrTimeMillis)
  }

  @Test
  fun nearest_city_lookup_returns_baghdad_for_baghdad_coords() {
    val (nearest, km) = CityCatalog.findNearestCity(33.32, 44.37)
    assertEquals("baghdad", nearest.id)
    assertTrue(km < 5.0)
  }

  @Test
  fun tracker_computes_streak_and_weekly_count_accurately() {
    val tzId = "Asia/Baghdad"
    val cal = Calendar.getInstance(TimeZone.getTimeZone(tzId))
    val logs =
      (0..2).map { offset ->
        val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -offset) }
        val key = HijriDateFormatter.dateKeyForMillis(c.timeInMillis, tzId)
        FajrLogEntity(
          dateKey = key,
          status = FajrStatus.ON_TIME.id,
          prayedInMosque = offset == 0,
          fajrTimeText = "05:30 ص",
          hijriDateText = "5 رجب 1448 هـ",
          loggedAtMillis = c.timeInMillis,
        )
      }
    val stats = FajrTrackerRepository.computeStats(logs, tzId)
    assertEquals(3, stats.currentStreak)
    assertEquals(3, stats.bestStreak)
    assertEquals(3, stats.weeklyCompleted)
    assertEquals(1, stats.monthlyMosqueCount)
  }
}
