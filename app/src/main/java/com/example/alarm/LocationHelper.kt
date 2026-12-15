package com.example.alarm

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.domain.CityCatalog
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class DetectedLocation(
  val displayName: String,
  val latitude: Double,
  val longitude: Double,
  val timezoneId: String,
)

object LocationHelper {

  fun hasLocationPermission(context: Context): Boolean {
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return coarse || fine
  }

  @SuppressLint("MissingPermission")
  suspend fun detectCurrentLocation(context: Context): Result<DetectedLocation> =
    withContext(Dispatchers.IO) {
      if (!hasLocationPermission(context)) {
        return@withContext Result.failure(IllegalStateException("لم يتم منح صلاحية الموقع"))
      }

      val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return@withContext Result.failure(IllegalStateException("خدمة الموقع غير متوفرة على هذا الجهاز"))

      val providers =
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
          .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

      if (providers.isEmpty()) {
        return@withContext Result.failure(
          IllegalStateException("خدمة GPS متوقفة. يرجى تفعيل الموقع من إعدادات الجهاز أو اختيار المدينة يدوياً.")
        )
      }

      var location: Location? = null

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val primaryProvider =
          if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) LocationManager.NETWORK_PROVIDER
          else providers.first()
        location =
          withTimeoutOrNull(8000L) {
            suspendCancellableCoroutine { cont ->
              val signal = CancellationSignal()
              cont.invokeOnCancellation { signal.cancel() }
              runCatching {
                lm.getCurrentLocation(
                  primaryProvider,
                  signal,
                  ContextCompat.getMainExecutor(context),
                ) { loc ->
                  if (cont.isActive) cont.resume(loc)
                }
              }.onFailure {
                if (cont.isActive) cont.resume(null)
              }
            }
          }
      } else {
        location =
          withTimeoutOrNull(7000L) {
            suspendCancellableCoroutine { cont ->
              val listener =
                object : LocationListener {
                  override fun onLocationChanged(loc: Location) {
                    lm.removeUpdates(this)
                    if (cont.isActive) cont.resume(loc)
                  }
                }
              cont.invokeOnCancellation { lm.removeUpdates(listener) }
              runCatching {
                lm.requestSingleUpdate(providers.first(), listener, Looper.getMainLooper())
              }.onFailure {
                if (cont.isActive) cont.resume(null)
              }
            }
          }
      }

      if (location == null) {
        for (p in providers) {
          val last = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
          if (last != null) {
            location = last
            break
          }
        }
      }

      val finalLoc = location
        ?: return@withContext Result.failure(
          IllegalStateException("تعذّر الحصول على إحداثيات الموقع حالياً. يرجى التأكد من تفعيل GPS أو اختيار مدينتك يدوياً.")
        )

      val lat = finalLoc.latitude
      val lon = finalLoc.longitude
      val tzId = TimeZone.getDefault().id
      val resolvedName = resolveLocationName(context, lat, lon)

      Result.success(
        DetectedLocation(
          displayName = resolvedName,
          latitude = lat,
          longitude = lon,
          timezoneId = tzId,
        )
      )
    }

  private fun resolveLocationName(context: Context, lat: Double, lon: Double): String {
    // 1. Try nearest known Iraqi/Arab city first if within 45 km for crisp Arabic naming offline
    val (nearest, distanceKm) = CityCatalog.findNearestCity(lat, lon)
    if (distanceKm <= 45.0) {
      return nearest.fullDisplayName
    }

    // 2. Try Geocoder in Arabic if available
    try {
      if (Geocoder.isPresent()) {
        val geocoder = Geocoder(context, Locale("ar"))
        @Suppress("DEPRECATION")
        val addresses = geocoder.getFromLocation(lat, lon, 1)
        val first = addresses?.firstOrNull()
        if (first != null) {
          val locality = first.locality ?: first.subAdminArea ?: first.adminArea
          val country = first.countryName
          if (!locality.isNullOrBlank() && !country.isNullOrBlank()) {
            return "$locality، $country"
          } else if (!locality.isNullOrBlank()) {
            return locality
          }
        }
      }
    } catch (_: Exception) {
      // Offline or Geocoder unavailable
    }

    return if (distanceKm <= 250.0) {
      "بالقرب من ${nearest.arabicName}"
    } else {
      String.format(Locale.US, "موقع GPS (%.2f°, %.2f°)", lat, lon)
    }
  }
}
