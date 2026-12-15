package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AppThemeMode

data class FajrExtendedColors(
  val isNight: Boolean,
  val success: Color,
  val successContainer: Color,
  val goldAccent: Color,
  val goldContainer: Color,
  val heroGradientStart: Color,
  val heroGradientEnd: Color,
)

val LocalFajrColors =
  staticCompositionLocalOf {
    FajrExtendedColors(
      isNight = true,
      success = EmeraldSuccess,
      successContainer = EmeraldContainerDark,
      goldAccent = CrescentGold,
      goldContainer = CrescentGoldDark,
      heroGradientStart = MidnightDeep,
      heroGradientEnd = MidnightSurfaceVariant,
    )
  }

private val FajrDarkColorScheme =
  darkColorScheme(
    primary = CrescentGold,
    onPrimary = MidnightDeep,
    primaryContainer = CrescentGoldDark,
    onPrimaryContainer = DawnAmber,
    secondary = EmeraldSuccess,
    onSecondary = MidnightDeep,
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = EmeraldSuccess,
    tertiary = DawnAmber,
    onTertiary = MidnightDeep,
    background = MidnightDeep,
    onBackground = IvoryText,
    surface = MidnightSurface,
    onSurface = IvoryText,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = MutedSilverText,
    surfaceContainerHigh = MidnightSurfaceElevated,
    outline = OutlineNight,
    error = CoralAlertDark,
  )

private val FajrLightColorScheme =
  lightColorScheme(
    primary = BronzeGold,
    onPrimary = Color.White,
    primaryContainer = BronzeGoldContainer,
    onPrimaryContainer = DeepSlateInk,
    secondary = EmeraldDay,
    onSecondary = Color.White,
    secondaryContainer = EmeraldDayContainer,
    onSecondaryContainer = EmeraldDay,
    tertiary = BronzeGold,
    onTertiary = Color.White,
    background = DawnSkyBg,
    onBackground = DeepSlateInk,
    surface = DawnCardSurface,
    onSurface = DeepSlateInk,
    surfaceVariant = DawnCardVariant,
    onSurfaceVariant = MutedSlateInk,
    surfaceContainerHigh = DawnCardVariant,
    outline = OutlineDay,
  )

private val FajrShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun RafiqAlFajrTheme(
  themeMode: AppThemeMode = AppThemeMode.NIGHT,
  content: @Composable () -> Unit,
) {
  val useDark =
    when (themeMode) {
      AppThemeMode.NIGHT -> true
      AppThemeMode.DAY -> false
      AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

  val colorScheme = if (useDark) FajrDarkColorScheme else FajrLightColorScheme
  val extended =
    if (useDark) {
      FajrExtendedColors(
        isNight = true,
        success = EmeraldSuccess,
        successContainer = EmeraldContainerDark,
        goldAccent = CrescentGold,
        goldContainer = CrescentGoldDark,
        heroGradientStart = MidnightDeep,
        heroGradientEnd = MidnightSurfaceVariant,
      )
    } else {
      FajrExtendedColors(
        isNight = false,
        success = EmeraldDay,
        successContainer = EmeraldDayContainer,
        goldAccent = BronzeGold,
        goldContainer = BronzeGoldContainer,
        heroGradientStart = DawnSkyBg,
        heroGradientEnd = DawnCardVariant,
      )
    }

  CompositionLocalProvider(LocalFajrColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = FajrTypography,
      shapes = FajrShapes,
      content = content,
    )
  }
}
