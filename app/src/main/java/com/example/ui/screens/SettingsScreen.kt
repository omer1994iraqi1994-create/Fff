package com.example.ui.screens

import android.Manifest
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alarm.LocationHelper
import com.example.data.prefs.AppThemeMode
import com.example.domain.CalculationMethod
import com.example.domain.CityCatalog
import com.example.ui.FajrUiState
import com.example.ui.FajrViewModel
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: FajrUiState,
  viewModel: FajrViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val settings = uiState.settings

  var showCityPicker by remember { mutableStateOf(false) }
  var showManualCoordsDialog by remember { mutableStateOf(false) }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        viewModel.detectLocationAutomatically()
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
        Text(
          text = "الإعدادات",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "الموقع الجغرافي، طريقة حساب الفجر، والمظهر",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // 1. Location Section
    item {
      Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "الموقع الجغرافي (يدعم جميع مدن العراق)", style = MaterialTheme.typography.titleLarge)
          }

          Text(
            text = "الموقع الحالي: ${settings.locationName}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("settings_current_location"),
          )
          Text(
            text =
              String.format(
                Locale.US,
                "خط العرض: %.4f°  •  خط الطول: %.4f°  •  (%s)",
                settings.latitude,
                settings.longitude,
                settings.timezoneId,
              ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                if (LocationHelper.hasLocationPermission(context)) {
                  viewModel.detectLocationAutomatically()
                } else {
                  locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
              },
              enabled = !uiState.isDetectingLocation,
              modifier = Modifier.weight(1f).height(48.dp).testTag("settings_auto_location_btn"),
            ) {
              if (uiState.isDetectingLocation) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text("تحديد تلقائي")
            }

            OutlinedButton(
              onClick = { showCityPicker = true },
              modifier = Modifier.weight(1f).height(48.dp).testTag("settings_pick_city_btn"),
            ) {
              Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("اختيار المدينة")
            }
          }

          TextButton(
            onClick = { showManualCoordsDialog = true },
            modifier = Modifier.align(Alignment.End).testTag("settings_manual_coords_btn"),
          ) {
            Text("إدخال خط العرض والطول يدوياً")
          }
        }
      }
    }

    // 2. Calculation Method Section
    item {
      Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Calculate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "طريقة حساب صلاة الفجر", style = MaterialTheme.typography.titleLarge)
          }

          CalculationMethod.entries.forEach { method ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { viewModel.setCalculationMethod(method) }
                  .padding(vertical = 4.dp)
                  .testTag("calc_method_${method.id}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = settings.calculationMethod == method,
                onClick = { viewModel.setCalculationMethod(method) },
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(text = method.arabicName, style = MaterialTheme.typography.bodyLarge)
                Text(
                  text = method.subtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          if (settings.calculationMethod == CalculationMethod.CUSTOM) {
            Column(modifier = Modifier.padding(top = 6.dp)) {
              Text(
                text =
                  String.format(Locale.US, "زاوية الفجر المخصصة: %.1f°", settings.customFajrAngle),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Slider(
                value = settings.customFajrAngle.toFloat(),
                onValueChange = { viewModel.setCustomFajrAngle((it * 2f).roundToInt() / 2.0) },
                valueRange = 12f..22f,
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("ضبط احتياطي بالدقائق", style = MaterialTheme.typography.titleMedium)
              Text(
                "تعديل وقت الفجر بمقدار دقائق محددة",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { viewModel.setFajrMinuteOffset(settings.fajrMinuteOffset - 1) },
                modifier = Modifier.testTag("offset_minus_btn"),
              ) {
                Icon(Icons.Filled.Remove, contentDescription = "إنقاص دقيقة")
              }
              Text(
                text =
                  when {
                    settings.fajrMinuteOffset > 0 -> "+${settings.fajrMinuteOffset} د"
                    settings.fajrMinuteOffset < 0 -> "${settings.fajrMinuteOffset} د"
                    else -> "0 د"
                  },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              IconButton(
                onClick = { viewModel.setFajrMinuteOffset(settings.fajrMinuteOffset + 1) },
                modifier = Modifier.testTag("offset_plus_btn"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "زيادة دقيقة")
              }
            }
          }
        }
      }
    }

    // 3. Appearance Section
    item {
      Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Palette,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "المظهر واللغة", style = MaterialTheme.typography.titleLarge)
          }

          Text(
            text = "وضع العرض",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = settings.themeMode == mode,
                onClick = { viewModel.setThemeMode(mode) },
                label = { Text(mode.arabicLabel) },
                modifier = Modifier.testTag("theme_mode_${mode.id}"),
              )
            }
          }
          Text(
            text = "اللغة: العربية (مدعومة بالكامل ومضبوطة لراحة القراءة)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 4. About Section
    item {
      Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "عن تطبيق رفيق الفجر", style = MaterialTheme.typography.titleMedium)
          }
          Text(
            text =
              "تطبيق إسلامي مخصص لصلاة الفجر فقط، يعرض موعد الفجر بدقة فلكية عالية حسب الموقع والتاريخ دون عرض أي صلوات أخرى، ويعمل دون إنترنت لحفظ سجل الصلاة والأذكار والتنبيهات.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }

  if (showCityPicker) {
    CityPickerDialog(
      selectedCityId = settings.cityId,
      onDismiss = { showCityPicker = false },
      onSelectCity = { city ->
        viewModel.selectCity(city)
        showCityPicker = false
      },
    )
  }

  if (showManualCoordsDialog) {
    ManualCoordsDialog(
      currentName = settings.locationName,
      currentLat = settings.latitude,
      currentLon = settings.longitude,
      onDismiss = { showManualCoordsDialog = false },
      onSave = { name, lat, lon ->
        viewModel.saveManualCoordinates(name, lat, lon)
        showManualCoordsDialog = false
      },
    )
  }
}

@Composable
private fun CityPickerDialog(
  selectedCityId: String,
  onDismiss: () -> Unit,
  onSelectCity: (com.example.domain.CityLocation) -> Unit,
) {
  var query by remember { mutableStateOf("") }
  var iraqOnly by remember { mutableStateOf(true) }

  val filteredCities =
    remember(query, iraqOnly) {
      CityCatalog.cities.filter { city ->
        val matchesIraq = !iraqOnly || city.isIraq
        val q = query.trim()
        val matchesQuery =
          q.isEmpty() || city.arabicName.contains(q) || city.countryArabic.contains(q)
        matchesIraq && matchesQuery
      }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("اختر المدينة") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("ابحث عن مدينة (مثلاً: بغداد، البصرة، أربيل...)") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("city_search_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = iraqOnly,
            onClick = { iraqOnly = true },
            label = { Text("مدن العراق") },
            modifier = Modifier.testTag("filter_iraq_cities"),
          )
          FilterChip(
            selected = !iraqOnly,
            onClick = { iraqOnly = false },
            label = { Text("جميع المدن") },
            modifier = Modifier.testTag("filter_all_cities"),
          )
        }
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
          items(filteredCities, key = { it.id }) { city ->
            val selected = city.id == selectedCityId
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { onSelectCity(city) }
                  .padding(vertical = 10.dp, horizontal = 4.dp)
                  .testTag("city_item_${city.id}"),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(city.arabicName, style = MaterialTheme.typography.bodyLarge)
                Text(
                  city.countryArabic,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (selected) {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = "محددة",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } },
  )
}

@Composable
private fun ManualCoordsDialog(
  currentName: String,
  currentLat: Double,
  currentLon: Double,
  onDismiss: () -> Unit,
  onSave: (String, Double, Double) -> Unit,
) {
  var name by remember { mutableStateOf(currentName) }
  var latText by remember { mutableStateOf(String.format(Locale.US, "%.4f", currentLat)) }
  var lonText by remember { mutableStateOf(String.format(Locale.US, "%.4f", currentLon)) }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إدخال الإحداثيات يدوياً") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("اسم الموقع") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = latText,
          onValueChange = { latText = it },
          label = { Text("خط العرض (Latitude)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = lonText,
          onValueChange = { lonText = it },
          label = { Text("خط الطول (Longitude)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorText != null) {
          Text(
            text = errorText!!,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val lat = latText.toDoubleOrNull()
          val lon = lonText.toDoubleOrNull()
          if (lat == null || lon == null || lat !in -89.9..89.9 || lon !in -180.0..180.0) {
            errorText = "يرجى إدخال أرقام صحيحة لخط العرض (-89 إلى 89) وخط الطول (-180 إلى 180)"
          } else {
            onSave(name, lat, lon)
          }
        }
      ) {
        Text("حفظ")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
  )
}
