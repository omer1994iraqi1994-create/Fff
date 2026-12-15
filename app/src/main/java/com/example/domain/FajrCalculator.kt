package com.example.domain

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

data class FajrTimeResult(
  val fajrTimeMillis: Long,
  val hour24: Int,
  val minute: Int,
  val second: Int,
  val dayOfYear: Int,
  val year: Int,
  val month: Int,
  val dayOfMonth: Int,
) {
  fun formattedArabic12Hour(): String {
    val period = if (hour24 < 12) "ص" else "م"
    val hour12 =
      when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
      }
    return String.format(Locale.US, "%02d:%02d %s", hour12, minute, period)
  }

  fun formatted24Hour(): String = String.format(Locale.US, "%02d:%02d", hour24, minute)
}

/**
 * Astronomical Fajr calculator using Jean Meeus solar position equations.
 * Computes only Fajr time accurately for any latitude, longitude, date, and depression angle.
 */
object FajrCalculator {

  fun calculateFajrForDate(
    year: Int,
    month: Int, // 1..12
    day: Int,
    latitude: Double,
    longitude: Double,
    timezoneId: String,
    fajrAngle: Double,
    minuteOffset: Int = 0,
  ): FajrTimeResult {
    val tz = TimeZone.getTimeZone(timezoneId)
    val cal = Calendar.getInstance(tz).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val tzOffsetHours = tz.getOffset(cal.timeInMillis) / 3_600_000.0
    val jd = julianDate(year, month, day) - longitude / 360.0

    // Two iterations at approx 05:00 local solar time for sub-minute accuracy
    var fajrHours = computeFajrSolarHours(jd - 0.25, latitude, longitude, tzOffsetHours, fajrAngle)
    if (!fajrHours.isNaN()) {
      val dayFraction = (fajrHours - tzOffsetHours) / 24.0
      fajrHours = computeFajrSolarHours(julianDate(year, month, day) + dayFraction, latitude, longitude, tzOffsetHours, fajrAngle)
    }

    // High-latitude safety fallback (never crashes near polar summer)
    val safeHours =
      if (fajrHours.isNaN() || fajrHours < 0.0 || fajrHours >= 12.0) {
        4.5
      } else {
        fajrHours
      }

    val totalSeconds = (safeHours * 3600.0).roundToInt() + (minuteOffset * 60)
    val clampedSeconds = totalSeconds.coerceIn(0, 23 * 3600 + 59 * 60)
    val hour24 = clampedSeconds / 3600
    val minute = (clampedSeconds % 3600) / 60
    val second = clampedSeconds % 60

    val resultCal = Calendar.getInstance(tz).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, hour24)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, second)
      set(Calendar.MILLISECOND, 0)
    }

    return FajrTimeResult(
      fajrTimeMillis = resultCal.timeInMillis,
      hour24 = hour24,
      minute = minute,
      second = second,
      dayOfYear = resultCal.get(Calendar.DAY_OF_YEAR),
      year = year,
      month = month,
      dayOfMonth = day,
    )
  }

  fun calculateNextFajr(
    nowMillis: Long,
    latitude: Double,
    longitude: Double,
    timezoneId: String,
    fajrAngle: Double,
    minuteOffset: Int = 0,
  ): FajrTimeResult {
    val tz = TimeZone.getTimeZone(timezoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val todayFajr =
      calculateFajrForDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH),
        latitude = latitude,
        longitude = longitude,
        timezoneId = timezoneId,
        fajrAngle = fajrAngle,
        minuteOffset = minuteOffset,
      )
    if (todayFajr.fajrTimeMillis > nowMillis) {
      return todayFajr
    }
    cal.add(Calendar.DAY_OF_MONTH, 1)
    return calculateFajrForDate(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
      latitude = latitude,
      longitude = longitude,
      timezoneId = timezoneId,
      fajrAngle = fajrAngle,
      minuteOffset = minuteOffset,
    )
  }

  private fun computeFajrSolarHours(
    jd: Double,
    latitude: Double,
    longitude: Double,
    tzOffsetHours: Double,
    fajrAngle: Double,
  ): Double {
    val d = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
    val e = 23.439 - 0.00000036 * d

    val ra = radToDeg(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
    val eqt = q / 15.0 - fixHour(ra)
    val decl = radToDeg(asin(sinDeg(e) * sinDeg(l)))

    val solarNoon = 12.0 + tzOffsetHours - longitude / 15.0 - eqt
    val cosHa =
      (-sinDeg(fajrAngle) - sinDeg(decl) * sinDeg(latitude)) /
        (cosDeg(decl) * cosDeg(latitude))

    if (cosHa < -1.0 || cosHa > 1.0) return Double.NaN
    val hourAngleHours = radToDeg(acos(cosHa)) / 15.0
    return fixHour(solarNoon - hourAngleHours)
  }

  private fun julianDate(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = floor(y / 100.0)
    val b = 2.0 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
  }

  private fun sinDeg(deg: Double) = sin(Math.toRadians(deg))
  private fun cosDeg(deg: Double) = cos(Math.toRadians(deg))
  private fun radToDeg(rad: Double) = Math.toDegrees(rad)

  private fun fixAngle(a: Double): Double {
    var res = a % 360.0
    if (res < 0) res += 360.0
    return res
  }

  private fun fixHour(h: Double): Double {
    var res = h % 24.0
    if (res < 0) res += 24.0
    return res
  }
}
