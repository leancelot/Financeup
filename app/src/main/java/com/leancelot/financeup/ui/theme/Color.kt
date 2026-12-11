package com.leancelot.financeup.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.leancelot.financeup.core.model.CustomPastelColor
import com.leancelot.financeup.core.model.PastelPalettePreset

object PastelTokens {
  // Modo claro: marfim entardecer suave e translúcido
  val LightBackground = Color(0xFFFBF8F5)
  val LightSurface = Color(0xCCFFFFFF)
  val LightSurfaceSolid = Color(0xFFFFFCFA)
  val LightSurfaceVariant = Color(0xFFF3ECE6)
  val LightOnSurface = Color(0xFF1C191F)
  val LightOnSurfaceVariant = Color(0xFF645E66)
  val LightOutline = Color(0xFFE3D8D0)

  // Modo escuro: crepúsculo suave sem preto absoluto (ardósia aveludada)
  val DarkBackground = Color(0xFF23212D)
  val DarkSurface = Color(0xCC302D3D)
  val DarkSurfaceSolid = Color(0xFF2C2938)
  val DarkSurfaceVariant = Color(0xFF3B364A)
  val DarkOnSurface = Color(0xFFF4EFF7)
  val DarkOnSurfaceVariant = Color(0xFFC8C1D2)
  val DarkOutline = Color(0xFF5A536D)

  // Semântica pastel refinada (fallback claro/escuro)
  val SuccessPastel = Color(0xFF257A60)
  val SuccessContainerLight = Color(0xFFD9F2E8)
  val SuccessContainerDark = Color(0xFF28483E)

  val WarningPastel = Color(0xFFB86638)
  val WarningContainerLight = Color(0xFFFCE6D8)
  val WarningContainerDark = Color(0xFF4C3528)

  val DangerPastel = Color(0xFFB84C5E)
  val DangerContainerLight = Color(0xFFFADCE1)
  val DangerContainerDark = Color(0xFF4F2B34)
}

@Immutable
data class SunsetAtmosphere(
  val isDark: Boolean = false,
  val orbWarmPeach: Color = Color(0xFFF6C7AE),
  val orbDuskRose: Color = Color(0xFFEEC1D3),
  val orbTwilightLavender: Color = Color(0xFFD2C7EC),
  val orbAccent: Color = Color(0xFFB9E2D4),
  val glassSurface: Color = Color(0xB8FFFFFF),
  val glassElevated: Color = Color(0xD6FFFFFF),
  val glassBorderTop: Color = Color(0xCCFFFFFF),
  val glassBorderBottom: Color = Color(0x4DE0D3CA),
  val hairlineDivider: Color = Color(0x337A6E74),
  val success: Color = PastelTokens.SuccessPastel,
  val successContainer: Color = PastelTokens.SuccessContainerLight,
  val warning: Color = PastelTokens.WarningPastel,
  val warningContainer: Color = PastelTokens.WarningContainerLight,
  val danger: Color = PastelTokens.DangerPastel,
  val dangerContainer: Color = PastelTokens.DangerContainerLight,
)

val LocalSunsetAtmosphere = staticCompositionLocalOf { SunsetAtmosphere() }

fun buildSunsetAtmosphere(
  preset: PastelPalettePreset,
  customColor: CustomPastelColor,
  darkTheme: Boolean,
): SunsetAtmosphere {
  val hue = when (preset) {
    PastelPalettePreset.CUSTOM -> customColor.hue.coerceIn(0f, 360f)
    else -> preset.defaultHue
  }
  val sat = if (preset == PastelPalettePreset.CUSTOM) {
    customColor.saturation.coerceIn(0.18f, 0.60f)
  } else {
    0.44f
  }
  val sunsetWarmHue = 22f
  val sunsetRoseHue = 336f
  val twilightHue = (hue + 245f) % 360f

  return if (!darkTheme) {
    SunsetAtmosphere(
      isDark = false,
      orbWarmPeach = Color.hsl(sunsetWarmHue, 0.68f, 0.84f),
      orbDuskRose = Color.hsl(sunsetRoseHue, 0.52f, 0.85f),
      orbTwilightLavender = Color.hsl(268f, 0.42f, 0.86f),
      orbAccent = Color.hsl(hue, sat, 0.82f),
      glassSurface = Color(0xA6FFFFFF),
      glassElevated = Color(0xC2FFFDFB),
      glassBorderTop = Color(0xD9FFFFFF),
      glassBorderBottom = Color(0x4DD6C8BF),
      hairlineDivider = Color(0x2E5D535B),
      success = PastelTokens.SuccessPastel,
      successContainer = PastelTokens.SuccessContainerLight,
      warning = PastelTokens.WarningPastel,
      warningContainer = PastelTokens.WarningContainerLight,
      danger = PastelTokens.DangerPastel,
      dangerContainer = PastelTokens.DangerContainerLight,
    )
  } else {
    SunsetAtmosphere(
      isDark = true,
      orbWarmPeach = Color.hsl(sunsetWarmHue, 0.62f, 0.64f),
      orbDuskRose = Color.hsl(sunsetRoseHue, 0.52f, 0.62f),
      orbTwilightLavender = Color.hsl(twilightHue, 0.46f, 0.62f),
      orbAccent = Color.hsl(hue, (sat * 0.92f).coerceAtLeast(0.32f), 0.62f),
      glassSurface = Color(0xA8302C3D),
      glassElevated = Color(0xC9383448),
      glassBorderTop = Color(0x45FFFFFF),
      glassBorderBottom = Color(0x3BD6CEE8),
      hairlineDivider = Color(0x40EFE9F8),
      success = Color(0xFF84E3C2),
      successContainer = PastelTokens.SuccessContainerDark,
      warning = Color(0xFFF5BE8F),
      warningContainer = PastelTokens.WarningContainerDark,
      danger = Color(0xFFF49AA7),
      dangerContainer = PastelTokens.DangerContainerDark,
    )
  }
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

  val secondaryHue = (hue + 28f) % 360f
  val tertiaryHue = 334f

  return if (!darkTheme) {
    val primary = Color.hsl(hue, (sat + 0.14f).coerceAtMost(0.62f), 0.34f)
    val primaryContainer = Color.hsl(hue, sat * 0.92f, (light + 0.10f).coerceAtMost(0.91f))
    val secondary = Color.hsl(secondaryHue, (sat * 0.82f).coerceAtLeast(0.16f), 0.40f)
    val secondaryContainer = Color.hsl(26f, 0.46f, 0.90f)
    val tertiary = Color.hsl(tertiaryHue, 0.36f, 0.44f)
    val tertiaryContainer = Color.hsl(tertiaryHue, 0.44f, 0.90f)

    lightColorScheme(
      primary = primary,
      onPrimary = Color.White,
      primaryContainer = primaryContainer,
      onPrimaryContainer = Color(0xFF14211E),
      secondary = secondary,
      onSecondary = Color.White,
      secondaryContainer = secondaryContainer,
      onSecondaryContainer = Color(0xFF2B1E19),
      tertiary = tertiary,
      onTertiary = Color.White,
      tertiaryContainer = tertiaryContainer,
      onTertiaryContainer = Color(0xFF2D1922),
      background = PastelTokens.LightBackground,
      onBackground = PastelTokens.LightOnSurface,
      surface = PastelTokens.LightSurfaceSolid,
      onSurface = PastelTokens.LightOnSurface,
      surfaceVariant = PastelTokens.LightSurfaceVariant,
      onSurfaceVariant = PastelTokens.LightOnSurfaceVariant,
      outline = PastelTokens.LightOutline,
      outlineVariant = PastelTokens.LightOutline.copy(alpha = 0.65f),
      error = PastelTokens.DangerPastel,
      onError = Color.White,
      errorContainer = PastelTokens.DangerContainerLight,
      onErrorContainer = Color(0xFF4A151D),
    )
  } else {
    val primary = Color.hsl(hue, (sat + 0.12f).coerceAtMost(0.65f), (light + 0.02f).coerceIn(0.68f, 0.84f))
    val primaryContainer = Color.hsl(hue, (sat * 0.65f).coerceAtLeast(0.24f), 0.32f)
    val secondary = Color.hsl(secondaryHue, (sat * 0.82f).coerceAtLeast(0.24f), 0.78f)
    val secondaryContainer = Color.hsl(24f, 0.38f, 0.31f)
    val tertiary = Color.hsl(tertiaryHue, 0.48f, 0.79f)
    val tertiaryContainer = Color.hsl(tertiaryHue, 0.36f, 0.31f)

    darkColorScheme(
      primary = primary,
      onPrimary = Color(0xFF1E232A),
      primaryContainer = primaryContainer,
      onPrimaryContainer = Color(0xFFF1F8F5),
      secondary = secondary,
      onSecondary = Color(0xFF251F24),
      secondaryContainer = secondaryContainer,
      onSecondaryContainer = Color(0xFFF7ECE6),
      tertiary = tertiary,
      onTertiary = Color(0xFF271C23),
      tertiaryContainer = tertiaryContainer,
      onTertiaryContainer = Color(0xFFFAEAF1),
      background = PastelTokens.DarkBackground,
      onBackground = PastelTokens.DarkOnSurface,
      surface = PastelTokens.DarkSurfaceSolid,
      onSurface = PastelTokens.DarkOnSurface,
      surfaceVariant = PastelTokens.DarkSurfaceVariant,
      onSurfaceVariant = PastelTokens.DarkOnSurfaceVariant,
      outline = PastelTokens.DarkOutline,
      outlineVariant = PastelTokens.DarkOutline.copy(alpha = 0.82f),
      error = Color(0xFFF49AA7),
      onError = Color(0xFF331B22),
      errorContainer = PastelTokens.DangerContainerDark,
      onErrorContainer = Color(0xFFFCE4E8),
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
