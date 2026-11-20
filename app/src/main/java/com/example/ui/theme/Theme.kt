package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.data.preferences.AppearanceMode

@Immutable
data class NeumorphicPalette(
  val isDark: Boolean,
  val background: Color,
  val surface: Color,
  val insetSurface: Color,
  val highlightShadow: Color,
  val darkShadow: Color,
  val bevelBorder: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val primaryBlue: Color,
  val skyAccent: Color,
  val primaryGradient: Brush,
  val softSurfaceGradient: Brush
)

private val LightNeumorphicPalette =
  NeumorphicPalette(
    isDark = false,
    background = NeuLightBackground,
    surface = NeuLightSurface,
    insetSurface = NeuLightInset,
    highlightShadow = NeuLightShadowHighlight,
    darkShadow = NeuLightShadowDark,
    bevelBorder = NeuLightBevelBorder,
    textPrimary = NeuLightTextPrimary,
    textSecondary = NeuLightTextSecondary,
    primaryBlue = BrandBluePrimary,
    skyAccent = BrandSkyAccent,
    primaryGradient = Brush.linearGradient(listOf(BrandBlueLight, BrandBlueDeep)),
    softSurfaceGradient = Brush.linearGradient(listOf(Color(0xFFF9FBFF), Color(0xFFECF2FB)))
  )

private val DarkNeumorphicPalette =
  NeumorphicPalette(
    isDark = true,
    background = NeuDarkBackground,
    surface = NeuDarkSurface,
    insetSurface = NeuDarkInset,
    highlightShadow = NeuDarkShadowHighlight,
    darkShadow = NeuDarkShadowDark,
    bevelBorder = NeuDarkBevelBorder,
    textPrimary = NeuDarkTextPrimary,
    textSecondary = NeuDarkTextSecondary,
    primaryBlue = BrandBlueLight,
    skyAccent = BrandSkySoft,
    primaryGradient = Brush.linearGradient(listOf(BrandBlueLight, BrandBluePrimary)),
    softSurfaceGradient = Brush.linearGradient(listOf(Color(0xFF233047), Color(0xFF1A2436)))
  )

val LocalNeumorphicPalette = staticCompositionLocalOf { LightNeumorphicPalette }

private val LightMaterialScheme =
  lightColorScheme(
    primary = BrandBluePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF0D2D6B),
    secondary = BrandSkyAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = StatusViolet,
    onTertiary = Color.White,
    background = NeuLightBackground,
    onBackground = NeuLightTextPrimary,
    surface = NeuLightSurface,
    onSurface = NeuLightTextPrimary,
    surfaceVariant = NeuLightInset,
    onSurfaceVariant = NeuLightTextSecondary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = NeuLightSurface,
    surfaceContainer = NeuLightBackground,
    surfaceContainerHigh = NeuLightInset,
    surfaceContainerHighest = Color(0xFFD6E2F3),
    outline = Color(0xFF9FB1CC),
    outlineVariant = NeuLightShadowDark,
    error = StatusCoral,
    onError = Color.White
  )

private val DarkMaterialScheme =
  darkColorScheme(
    primary = BrandBlueLight,
    onPrimary = Color(0xFF0A1936),
    primaryContainer = Color(0xFF1D355E),
    onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = BrandSkySoft,
    onSecondary = Color(0xFF092234),
    secondaryContainer = Color(0xFF133A52),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = StatusViolet,
    onTertiary = Color.White,
    background = NeuDarkBackground,
    onBackground = NeuDarkTextPrimary,
    surface = NeuDarkSurface,
    onSurface = NeuDarkTextPrimary,
    surfaceVariant = NeuDarkInset,
    onSurfaceVariant = NeuDarkTextSecondary,
    surfaceContainerLowest = Color(0xFF0D131E),
    surfaceContainerLow = NeuDarkInset,
    surfaceContainer = NeuDarkBackground,
    surfaceContainerHigh = NeuDarkSurface,
    surfaceContainerHighest = Color(0xFF28364F),
    outline = Color(0xFF475C80),
    outlineVariant = Color(0xFF2B3A55),
    error = StatusCoral,
    onError = Color.White
  )

@Composable
fun LifemateCloudTheme(
  appearanceMode: AppearanceMode = AppearanceMode.LIGHT,
  fontScaleMultiplier: Float = 1.0f,
  content: @Composable () -> Unit
) {
  val useDark =
    when (appearanceMode) {
      AppearanceMode.LIGHT -> false
      AppearanceMode.DARK -> true
      AppearanceMode.SYSTEM -> isSystemInDarkTheme()
    }
  val palette = if (useDark) DarkNeumorphicPalette else LightNeumorphicPalette
  val colorScheme = if (useDark) DarkMaterialScheme else LightMaterialScheme
  val currentDensity = LocalDensity.current
  val scaledDensity =
    Density(
      density = currentDensity.density,
      fontScale = (currentDensity.fontScale * fontScaleMultiplier).coerceIn(0.85f, 1.45f)
    )

  CompositionLocalProvider(
    LocalNeumorphicPalette provides palette,
    LocalNeumorphicElevation provides DefaultNeumorphicElevation,
    LocalDensity provides scaledDensity
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = LifemateShapes,
      content = content
    )
  }
}
