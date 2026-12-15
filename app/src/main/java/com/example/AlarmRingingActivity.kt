package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.alarm.AlarmScheduler
import com.example.alarm.FajrAudioService
import com.example.data.FajrTrackerRepository
import com.example.data.db.FajrDatabase
import com.example.data.db.FajrStatus
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.UserPreferencesRepository
import com.example.domain.HijriDateFormatter
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalFajrColors
import com.example.ui.theme.RafiqAlFajrTheme
import kotlinx.coroutines.launch

class AlarmRingingActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    } else {
      @Suppress("DEPRECATION")
      window.addFlags(
        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
          WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
          WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
      )
    }

    val fajrTimeText = intent.getStringExtra(FajrAudioService.EXTRA_FAJR_TIME) ?: ""
    val snoozeMinutes = intent.getIntExtra(FajrAudioService.EXTRA_SNOOZE_MIN, 5)

    setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RafiqAlFajrTheme(themeMode = AppThemeMode.NIGHT) {
          val fajrColors = LocalFajrColors.current
          val bg = MaterialTheme.colorScheme.background
          Box(modifier = Modifier.fillMaxSize().background(bg)) {
            Image(
              painter = painterResource(id = R.drawable.img_fajr_night_hero),
              contentDescription = null,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
            )
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(bg.copy(alpha = 0.65f), bg.copy(alpha = 0.90f), bg)
                    )
                  )
            )

            Column(
              modifier =
                Modifier.fillMaxSize()
                  .safeDrawingPadding()
                  .padding(horizontal = 24.dp, vertical = 32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "الصلاة خيرٌ من النوم",
                  fontFamily = AmiriFontFamily,
                  fontSize = 30.sp,
                  fontWeight = FontWeight.Bold,
                  color = fajrColors.goldAccent,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "منبه صلاة الفجر",
                  style = MaterialTheme.typography.headlineMedium,
                  color = Color.White,
                )
                if (fajrTimeText.isNotBlank()) {
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = "موعد أذان الفجر: $fajrTimeText",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }

              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Button(
                  onClick = {
                    lifecycleScope.launch {
                      val settings = UserPreferencesRepository(applicationContext).getCurrentSettings()
                      val now = System.currentTimeMillis()
                      val dateKey = HijriDateFormatter.dateKeyForMillis(now, settings.timezoneId)
                      val hijri = HijriDateFormatter.formatForMillis(now, settings.timezoneId).hijriDateArabic
                      FajrTrackerRepository(FajrDatabase.getInstance(applicationContext).fajrLogDao())
                        .logPrayer(
                          dateKey = dateKey,
                          status = FajrStatus.ON_TIME,
                          prayedInMosque = false,
                          fajrTimeText = fajrTimeText,
                          hijriDateText = hijri,
                        )
                      stopAudioAndFinish()
                    }
                  },
                  modifier = Modifier.fillMaxWidth().height(58.dp).testTag("alarm_prayed_btn"),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = fajrColors.success,
                      contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                ) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null)
                  Spacer(modifier = Modifier.width(10.dp))
                  Text("استيقظت وأدّيت الفجر", style = MaterialTheme.typography.titleMedium)
                }

                Button(
                  onClick = {
                    AlarmScheduler.scheduleSnooze(applicationContext, snoozeMinutes, fajrTimeText)
                    stopAudioAndFinish()
                  },
                  modifier = Modifier.fillMaxWidth().height(56.dp).testTag("alarm_snooze_btn"),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                  Icon(Icons.Filled.Snooze, contentDescription = null)
                  Spacer(modifier = Modifier.width(10.dp))
                  Text("تأجيل المنبه ($snoozeMinutes دقائق)", style = MaterialTheme.typography.titleMedium)
                }

                OutlinedButton(
                  onClick = { stopAudioAndFinish() },
                  modifier = Modifier.fillMaxWidth().height(54.dp).testTag("alarm_dismiss_btn"),
                ) {
                  Icon(Icons.Filled.AlarmOff, contentDescription = null, tint = Color.White)
                  Spacer(modifier = Modifier.width(10.dp))
                  Text("إيقاف المنبه", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
              }
            }
          }
        }
      }
    }
  }

  private fun stopAudioAndFinish() {
    val stopIntent =
      Intent(this, FajrAudioService::class.java).apply { action = FajrAudioService.CMD_STOP }
    startService(stopIntent)
    finish()
  }
}
