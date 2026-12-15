package com.example.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class CityLocation(
  val id: String,
  val arabicName: String,
  val countryArabic: String,
  val latitude: Double,
  val longitude: Double,
  val timezoneId: String,
  val isIraq: Boolean = true,
) {
  val fullDisplayName: String
    get() = "$arabicName، $countryArabic"
}

object CityCatalog {
  val baghdad =
    CityLocation(
      id = "baghdad",
      arabicName = "بغداد",
      countryArabic = "العراق",
      latitude = 33.3152,
      longitude = 44.3661,
      timezoneId = "Asia/Baghdad",
    )

  val cities: List<CityLocation> =
    listOf(
      baghdad,
      CityLocation("basra", "البصرة", "العراق", 30.5085, 47.7804, "Asia/Baghdad"),
      CityLocation("mosul", "الموصل (نينوى)", "العراق", 36.3489, 43.1577, "Asia/Baghdad"),
      CityLocation("erbil", "أربيل", "العراق", 36.1911, 44.0092, "Asia/Baghdad"),
      CityLocation("najaf", "النجف الأشرف", "العراق", 32.0000, 44.3360, "Asia/Baghdad"),
      CityLocation("karbala", "كربلاء المقدسة", "العراق", 32.6160, 44.0249, "Asia/Baghdad"),
      CityLocation("kirkuk", "كركوك", "العراق", 35.4681, 44.3922, "Asia/Baghdad"),
      CityLocation("sulaymaniyah", "السليمانية", "العراق", 35.5613, 45.4309, "Asia/Baghdad"),
      CityLocation("duhok", "دهوك", "العراق", 36.8669, 42.9503, "Asia/Baghdad"),
      CityLocation("ramadi", "الرمادي (الأنبار)", "العراق", 33.4258, 43.2992, "Asia/Baghdad"),
      CityLocation("fallujah", "الفلوجة", "العراق", 33.3491, 43.7860, "Asia/Baghdad"),
      CityLocation("hillah", "الحلة (بابل)", "العراق", 32.4637, 44.4196, "Asia/Baghdad"),
      CityLocation("baqubah", "بعقوبة (ديالى)", "العراق", 33.7481, 44.6436, "Asia/Baghdad"),
      CityLocation("nasiriyah", "الناصرية (ذي قار)", "العراق", 31.0439, 46.2573, "Asia/Baghdad"),
      CityLocation("amarah", "العمارة (ميسان)", "العراق", 31.8356, 47.1448, "Asia/Baghdad"),
      CityLocation("kut", "الكوت (واسط)", "العراق", 32.5128, 45.8182, "Asia/Baghdad"),
      CityLocation("tikrit", "تكريت (صلاح الدين)", "العراق", 34.6158, 43.6786, "Asia/Baghdad"),
      CityLocation("samarra", "سامراء", "العراق", 34.1983, 43.8742, "Asia/Baghdad"),
      CityLocation("samawah", "السماوة (المثنى)", "العراق", 31.3320, 45.2944, "Asia/Baghdad"),
      CityLocation("diwaniyah", "الديوانية (القادسية)", "العراق", 31.9929, 44.9255, "Asia/Baghdad"),
      CityLocation("halabja", "حلبجة", "العراق", 35.1778, 45.9861, "Asia/Baghdad"),
      CityLocation("zakho", "زاخو", "العراق", 37.1436, 42.6819, "Asia/Baghdad"),
      CityLocation("talafar", "تلعفر", "العراق", 36.3742, 42.4497, "Asia/Baghdad"),
      // Major Arab & Islamic Cities
      CityLocation("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262, "Asia/Riyadh", false),
      CityLocation("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6111, "Asia/Riyadh", false),
      CityLocation("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh", false),
      CityLocation("quds", "القدس الشريف", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem", false),
      CityLocation("cairo", "القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo", false),
      CityLocation("amman", "عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman", false),
      CityLocation("damascus", "دمشق", "سوريا", 33.5138, 36.2765, "Asia/Damascus", false),
      CityLocation("kuwait", "الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait", false),
      CityLocation("doha", "الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar", false),
      CityLocation("dubai", "دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai", false),
      CityLocation("beirut", "بيروت", "لبنان", 33.8938, 35.5018, "Asia/Beirut", false),
      CityLocation("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul", false),
    )

  fun findById(id: String?): CityLocation =
    cities.firstOrNull { it.id == id } ?: baghdad

  fun findNearestCity(lat: Double, lon: Double): Pair<CityLocation, Double> {
    var best = baghdad
    var bestKm = Double.MAX_VALUE
    for (city in cities) {
      val km = haversineKm(lat, lon, city.latitude, city.longitude)
      if (km < bestKm) {
        bestKm = km
        best = city
      }
    }
    return best to bestKm
  }

  private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a =
      sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
  }
}
