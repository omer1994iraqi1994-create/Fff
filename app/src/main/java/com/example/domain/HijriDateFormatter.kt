package com.example.domain

import android.icu.util.IslamicCalendar
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DualDateInfo(
  val weekdayArabic: String,
  val hijriDateArabic: String,
  val gregorianDateArabic: String,
  val hijriYear: Int,
  val hijriMonthName: String,
  val hijriDay: Int,
)

object HijriDateFormatter {
  private val hijriMonths =
    listOf(
      "محرم",
      "صفر",
      "ربيع الأول",
      "ربيع الآخر",
      "جمادى الأولى",
      "جمادى الآخرة",
      "رجب",
      "شعبان",
      "رمضان",
      "شوال",
      "ذو القعدة",
      "ذو الحجة",
    )

  private val gregorianMonths =
    listOf(
      "كانون الثاني (يناير)",
      "شباط (فبراير)",
      "آذار (مارس)",
      "نيسان (أبريل)",
      "أيار (مايو)",
      "حزيران (يونيو)",
      "تموز (يوليو)",
      "آب (أغسطس)",
      "أيلول (سبتمبر)",
      "تشرين الأول (أكتوبر)",
      "تشرين الثاني (نوفمبر)",
      "كانون الأول (ديسمبر)",
    )

  private val arabicDays =
    mapOf(
      Calendar.SATURDAY to "السبت",
      Calendar.SUNDAY to "الأحد",
      Calendar.MONDAY to "الإثنين",
      Calendar.TUESDAY to "الثلاثاء",
      Calendar.WEDNESDAY to "الأربعاء",
      Calendar.THURSDAY to "الخميس",
      Calendar.FRIDAY to "الجمعة",
    )

  fun formatForMillis(millis: Long, timezoneId: String): DualDateInfo {
    val tz = TimeZone.getTimeZone(timezoneId)
    val gregCal = Calendar.getInstance(tz).apply { timeInMillis = millis }

    val weekday = arabicDays[gregCal.get(Calendar.DAY_OF_WEEK)] ?: ""
    val gDay = gregCal.get(Calendar.DAY_OF_MONTH)
    val gMonth = gregorianMonths.getOrElse(gregCal.get(Calendar.MONTH)) { "" }
    val gYear = gregCal.get(Calendar.YEAR)

    val islamicCal =
      IslamicCalendar(android.icu.util.TimeZone.getTimeZone(timezoneId), Locale("ar")).apply {
        calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        time = Date(millis)
      }
    val hYear = islamicCal.get(IslamicCalendar.YEAR)
    val hMonthIdx = islamicCal.get(IslamicCalendar.MONTH).coerceIn(0, 11)
    val hDay = islamicCal.get(IslamicCalendar.DAY_OF_MONTH)
    val hMonthName = hijriMonths[hMonthIdx]

    return DualDateInfo(
      weekdayArabic = weekday,
      hijriDateArabic = "$hDay $hMonthName $hYear هـ",
      gregorianDateArabic = "$gDay $gMonth $gYear م",
      hijriYear = hYear,
      hijriMonthName = hMonthName,
      hijriDay = hDay,
    )
  }

  fun dateKeyForMillis(millis: Long, timezoneId: String): String {
    val tz = TimeZone.getTimeZone(timezoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = millis }
    return String.format(
      Locale.US,
      "%04d-%02d-%02d",
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
  }
}
