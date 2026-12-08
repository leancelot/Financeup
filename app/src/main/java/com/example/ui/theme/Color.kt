package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.core.model.CustomPastelColor
import com.example.core.model.PastelPalettePreset

object PastelTokens {
  val LightBackground = Color(0xFFFAF9F6)
  val LightSurface = Color(0xFFFFFFFF)
  val LightSurfaceVariant = Color(0xFFF1F0EC)
  val LightOnSurface = Color(0xFF1A1F1E)
  val LightOnSurfaceVariant = Color(0xFF5A6361)
  val LightOutline = Color(0xFFDCE0DD)

  val DarkBackground = Color(0xFF111417)
  val DarkSurface = Color(0xFF191D22)
  val DarkSurfaceVariant = Color(0xFF23282F)
  val DarkOnSurface = Color(0xFFECEFF1)
  val DarkOnSurfaceVariant = Color(0xFFA9B2B8)
  val DarkOutline = Color(0xFF2F3640)

  val SuccessPastel = Color(0xFF2E7D63)
  val SuccessContainerLight = Color(0xFFD6F2E7)
  val SuccessContainerDark = Color(0xFF1E3E33)

  val WarningPastel = Color(0xFFB56E3D)
  val WarningContainerLight = Color(0xFFFCE7D6)
  val WarningContainerDark = Color(0xFF3E2A1C)

  val DangerPastel = Color(0xFFB85462)
  val DangerContainerLight = Color(0xFFFBDCE1)
  val DangerContainerDark = Color(0xFF422026)
}

fun buildPastelColorScheme(
  preset: PastelPalettePreset,
  customColor: CustomPastelColor,
  darkTheme: Boolean,
): ColorScheme {
  val hue = when (preset) {
    PastelPalettePreset.CUSTOM -> customColor.hue.coerceIn(0f, 360f)
    else -> preset.defaultHue
  }
  val sat = if (preset == PastelPalettePreset.CUSTOM) {
    customColor.saturation.coerceIn(0.18f, 0.60f)
  } else {
    0.38f
  }
  val light = if (preset == PastelPalettePreset.CUSTOM) {
    customColor.lightness.coerceIn(0.55f, 0.85f)
  } else {
    0.76f
  }

  val secondaryHue = (hue + 38f) % 360f
  val tertiaryHue = (hue + 305f) % 360f

  return if (!darkTheme) {
    val primary = Color.hsl(hue, (sat + 0.14f).coerceAtMost(0.65f), 0.34f)
    val primaryContainer = Color.hsl(hue, sat, (light + 0.08f).coerceAtMost(0.90f))
    val secondary = Color.hsl(secondaryHue, (sat * 0.85f).coerceAtLeast(0.16f), 0.40f)
    val secondaryContainer = Color.hsl(secondaryHue, sat * 0.78f, 0.88f)
    val tertiary = Color.hsl(tertiaryHue, sat.coerceAtLeast(0.24f), 0.42f)
    val tertiaryContainer = Color.hsl(tertiaryHue, sat * 0.90f, 0.88f)

    lightColorScheme(
      primary = primary,
      onPrimary = Color.White,
      primaryContainer = primaryContainer,
      onPrimaryContainer = Color(0xFF10241F),
      secondary = secondary,
      onSecondary = Color.White,
      secondaryContainer = secondaryContainer,
      onSecondaryContainer = Color(0xFF1F2428),
      tertiary = tertiary,
      onTertiary = Color.White,
      tertiaryContainer = tertiaryContainer,
      onTertiaryContainer = Color(0xFF281B22),
      background = PastelTokens.LightBackground,
      onBackground = PastelTokens.LightOnSurface,
      surface = PastelTokens.LightSurface,
      onSurface = PastelTokens.LightOnSurface,
      surfaceVariant = PastelTokens.LightSurfaceVariant,
      onSurfaceVariant = PastelTokens.LightOnSurfaceVariant,
      outline = PastelTokens.LightOutline,
      outlineVariant = PastelTokens.LightOutline.copy(alpha = 0.6f),
      error = PastelTokens.DangerPastel,
      onError = Color.White,
      errorContainer = PastelTokens.DangerContainerLight,
      onErrorContainer = Color(0xFF4A151D),
    )
  } else {
    val primary = Color.hsl(hue, (sat + 0.08f).coerceAtMost(0.65f), (light - 0.02f).coerceIn(0.62f, 0.82f))
    val primaryContainer = Color.hsl(hue, (sat * 0.72f).coerceAtLeast(0.18f), 0.24f)
    val secondary = Color.hsl(secondaryHue, (sat * 0.80f).coerceAtLeast(0.18f), 0.72f)
    val secondaryContainer = Color.hsl(secondaryHue, sat * 0.60f, 0.25f)
    val tertiary = Color.hsl(tertiaryHue, sat.coerceAtLeast(0.24f), 0.74f)
    val tertiaryContainer = Color.hsl(tertiaryHue, sat * 0.65f, 0.26f)

    darkColorScheme(
      primary = primary,
      onPrimary = Color(0xFF0E1C18),
      primaryContainer = primaryContainer,
      onPrimaryContainer = Color(0xFFE5F4EF),
      secondary = secondary,
      onSecondary = Color(0xFF14181D),
      secondaryContainer = secondaryContainer,
      onSecondaryContainer = Color(0xFFE3E9EE),
      tertiary = tertiary,
      onTertiary = Color(0xFF211319),
      tertiaryContainer = tertiaryContainer,
      onTertiaryContainer = Color(0xFFF6E2EB),
      background = PastelTokens.DarkBackground,
      onBackground = PastelTokens.DarkOnSurface,
      surface = PastelTokens.DarkSurface,
      onSurface = PastelTokens.DarkOnSurface,
      surfaceVariant = PastelTokens.DarkSurfaceVariant,
      onSurfaceVariant = PastelTokens.DarkOnSurfaceVariant,
      outline = PastelTokens.DarkOutline,
      outlineVariant = PastelTokens.DarkOutline.copy(alpha = 0.6f),
      error = Color(0xFFEFA5B0),
      onError = Color(0xFF3A1017),
      errorContainer = PastelTokens.DangerContainerDark,
      onErrorContainer = Color(0xFFFBDCE1),
    )
  }
}

fun pastelAccentPreviewColor(
  preset: PastelPalettePreset,
  customColor: CustomPastelColor,
): Color {
  val hue = if (preset == PastelPalettePreset.CUSTOM) customColor.hue else preset.defaultHue
  val sat = if (preset == PastelPalettePreset.CUSTOM) customColor.saturation else 0.40f
  val light = if (preset == PastelPalettePreset.CUSTOM) customColor.lightness else 0.76f
  return Color.hsl(hue.coerceIn(0f, 360f), sat.coerceIn(0.18f, 0.60f), light.coerceIn(0.55f, 0.85f))
}
