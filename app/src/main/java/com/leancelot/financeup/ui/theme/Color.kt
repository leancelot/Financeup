package com.leancelot.financeup.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Tokens do tema profissional do FinanceUp.
 *
 * Claro (principal): fundo cinza bem claro, cartões brancos sólidos, marinho
 * profundo como cor primária e texto quase preto. Escuro: cinza-azulado
 * escuro (nunca preto puro), cartões um tom acima do fundo e o marinho
 * clareado para manter contraste.
 */
object FinanceTokens {
  // Tema claro
  val LightBackground = Color(0xFFF6F7F9)
  val LightSurface = Color(0xFFFFFFFF)
  val LightSurfaceVariant = Color(0xFFEEF2F8)
  val LightPrimary = Color(0xFF16283F)
  val LightOnPrimary = Color(0xFFFFFFFF)
  val LightPrimaryContainer = Color(0xFFE9EFF7)
  val LightOnPrimaryContainer = Color(0xFF16283F)
  val LightSecondary = Color(0xFF3E5C82)
  val LightOnSecondary = Color(0xFFFFFFFF)
  val LightSecondaryContainer = Color(0xFFEDF2F8)
  val LightOnSecondaryContainer = Color(0xFF22354E)
  val LightOnSurface = Color(0xFF121826)
  val LightOnSurfaceVariant = Color(0xFF7C8AA0)
  val LightOutline = Color(0xFFE9EDF3)
  val LightOutlineVariant = Color(0xFFF1F4F9)
  val LightChartBar = Color(0xFFDCE6F2)
  val LightSuccess = Color(0xFF14855F)
  val LightSuccessContainer = Color(0xFFE2F2EC)
  val LightWarning = Color(0xFFB7791F)
  val LightWarningContainer = Color(0xFFFBF0DC)
  val LightDanger = Color(0xFFD64545)
  val LightDangerContainer = Color(0xFFFCE8E8)

  // Tema escuro (cinza-azulado, sem preto puro)
  val DarkBackground = Color(0xFF1B1E26)
  val DarkSurface = Color(0xFF242833)
  val DarkSurfaceVariant = Color(0xFF2C313E)
  val DarkPrimary = Color(0xFF8FB4E3)
  val DarkOnPrimary = Color(0xFF101623)
  val DarkPrimaryContainer = Color(0xFF2C3E57)
  val DarkOnPrimaryContainer = Color(0xFFDCE7F5)
  val DarkSecondary = Color(0xFFA9C2E0)
  val DarkOnSecondary = Color(0xFF16233A)
  val DarkSecondaryContainer = Color(0xFF33415A)
  val DarkOnSecondaryContainer = Color(0xFFDCE7F5)
  val DarkOnSurface = Color(0xFFF2F4F7)
  val DarkOnSurfaceVariant = Color(0xFF9AA3B2)
  val DarkOutline = Color(0xFF303745)
  val DarkOutlineVariant = Color(0xFF2C313E)
  val DarkChartBar = Color(0xFF3A465E)
  val DarkSuccess = Color(0xFF4CC38A)
  val DarkSuccessContainer = Color(0xFF1E3A2E)
  val DarkWarning = Color(0xFFE3B341)
  val DarkWarningContainer = Color(0xFF40351C)
  val DarkDanger = Color(0xFFF27D72)
  val DarkDangerContainer = Color(0xFF46272A)
}

/**
 * Superfícies e cores semânticas complementares ao [ColorScheme] do Material3:
 * cartões sólidos, bordas finas e as cores de receita/despesa/alerta.
 */
@Immutable
data class FinanceAtmosphere(
  val isDark: Boolean = false,
  val cardSurface: Color = FinanceTokens.LightSurface,
  val cardSurfaceElevated: Color = FinanceTokens.LightSurface,
  val border: Color = Color(0xFFEDF1F7),
  val borderSubtle: Color = Color(0xFFF1F4F9),
  val divider: Color = Color(0xFFF0F3F8),
  /** Cor-base da sombra difusa dos cartões/círculos (usada com alpha baixo). */
  val softShadow: Color = FinanceTokens.LightPrimary,
  /** Disco pálido atrás dos ícones de linha, como na referência. */
  val iconDisc: Color = Color(0xFFEEF2F8),
  /** Tom dos ícones de linha: marinho suavizado, nunca preto chapado. */
  val iconTint: Color = Color(0xFF2A3D57),
  val accentSoft: Color = FinanceTokens.LightPrimaryContainer,
  val chartBar: Color = FinanceTokens.LightChartBar,
  val gradientTop: Color = Color(0xFFDFEAF8),
  val gradientMiddle: Color = Color(0xFFF7F5F8),
  val gradientBottom: Color = Color(0xFFF9E3EA),
  val success: Color = FinanceTokens.LightSuccess,
  val successContainer: Color = FinanceTokens.LightSuccessContainer,
  val warning: Color = FinanceTokens.LightWarning,
  val warningContainer: Color = FinanceTokens.LightWarningContainer,
  val danger: Color = FinanceTokens.LightDanger,
  val dangerContainer: Color = FinanceTokens.LightDangerContainer,
)

val LocalFinanceAtmosphere = staticCompositionLocalOf { FinanceAtmosphere() }

fun buildFinanceAtmosphere(darkTheme: Boolean): FinanceAtmosphere {
  return if (!darkTheme) {
    FinanceAtmosphere(isDark = false)
  } else {
    FinanceAtmosphere(
      isDark = true,
      cardSurface = FinanceTokens.DarkSurface,
      cardSurfaceElevated = FinanceTokens.DarkSurface,
      border = Color(0xFF2E3543),
      borderSubtle = Color(0xFF2A303C),
      divider = Color(0xFF2A303C),
      softShadow = Color(0xFF0B0E14),
      iconDisc = Color(0xFF2E3543),
      iconTint = Color(0xFFC7D5E8),
      accentSoft = FinanceTokens.DarkPrimaryContainer,
      chartBar = FinanceTokens.DarkChartBar,
      gradientTop = Color(0xFF202633),
      gradientMiddle = FinanceTokens.DarkBackground,
      gradientBottom = Color(0xFF241F2B),
      success = FinanceTokens.DarkSuccess,
      successContainer = FinanceTokens.DarkSuccessContainer,
      warning = FinanceTokens.DarkWarning,
      warningContainer = FinanceTokens.DarkWarningContainer,
      danger = FinanceTokens.DarkDanger,
      dangerContainer = FinanceTokens.DarkDangerContainer,
    )
  }
}

fun buildFinanceColorScheme(darkTheme: Boolean): ColorScheme {
  return if (!darkTheme) {
    lightColorScheme(
      primary = FinanceTokens.LightPrimary,
      onPrimary = FinanceTokens.LightOnPrimary,
      primaryContainer = FinanceTokens.LightPrimaryContainer,
      onPrimaryContainer = FinanceTokens.LightOnPrimaryContainer,
      secondary = FinanceTokens.LightSecondary,
      onSecondary = FinanceTokens.LightOnSecondary,
      secondaryContainer = FinanceTokens.LightSecondaryContainer,
      onSecondaryContainer = FinanceTokens.LightOnSecondaryContainer,
      tertiary = FinanceTokens.LightSuccess,
      onTertiary = Color.White,
      tertiaryContainer = FinanceTokens.LightSuccessContainer,
      onTertiaryContainer = Color(0xFF0C3B2A),
      background = FinanceTokens.LightBackground,
      onBackground = FinanceTokens.LightOnSurface,
      surface = FinanceTokens.LightSurface,
      onSurface = FinanceTokens.LightOnSurface,
      surfaceVariant = FinanceTokens.LightSurfaceVariant,
      onSurfaceVariant = FinanceTokens.LightOnSurfaceVariant,
      outline = FinanceTokens.LightOutline,
      outlineVariant = FinanceTokens.LightOutlineVariant,
      error = FinanceTokens.LightDanger,
      onError = Color.White,
      errorContainer = FinanceTokens.LightDangerContainer,
      onErrorContainer = Color(0xFF5C1A1A),
    )
  } else {
    darkColorScheme(
      primary = FinanceTokens.DarkPrimary,
      onPrimary = FinanceTokens.DarkOnPrimary,
      primaryContainer = FinanceTokens.DarkPrimaryContainer,
      onPrimaryContainer = FinanceTokens.DarkOnPrimaryContainer,
      secondary = FinanceTokens.DarkSecondary,
      onSecondary = FinanceTokens.DarkOnSecondary,
      secondaryContainer = FinanceTokens.DarkSecondaryContainer,
      onSecondaryContainer = FinanceTokens.DarkOnSecondaryContainer,
      tertiary = FinanceTokens.DarkSuccess,
      onTertiary = Color(0xFF0B2417),
      tertiaryContainer = FinanceTokens.DarkSuccessContainer,
      onTertiaryContainer = Color(0xFFC9EBD9),
      background = FinanceTokens.DarkBackground,
      onBackground = FinanceTokens.DarkOnSurface,
      surface = FinanceTokens.DarkSurface,
      onSurface = FinanceTokens.DarkOnSurface,
      surfaceVariant = FinanceTokens.DarkSurfaceVariant,
      onSurfaceVariant = FinanceTokens.DarkOnSurfaceVariant,
      outline = FinanceTokens.DarkOutline,
      outlineVariant = FinanceTokens.DarkOutlineVariant,
      error = FinanceTokens.DarkDanger,
      onError = Color(0xFF3D1210),
      errorContainer = FinanceTokens.DarkDangerContainer,
      onErrorContainer = Color(0xFFFADBD8),
    )
  }
}

/**
 * Paleta profissional dos gráficos (donut de categorias): marinho primeiro,
 * depois azuis, verde, âmbar e cinzas — sem tons pastel.
 */
fun financeChartPalette(darkTheme: Boolean): List<Color> {
  return if (!darkTheme) {
    listOf(
      Color(0xFF159A8C),
      Color(0xFFF2A11F),
      Color(0xFF6C5CE7),
      Color(0xFF2E7FC2),
      Color(0xFF16283F),
      Color(0xFF2E9E62),
      Color(0xFFE86A92),
      Color(0xFF98A2B3),
    )
  } else {
    listOf(
      Color(0xFF35C4B5),
      Color(0xFFF5B84C),
      Color(0xFF9B8CF2),
      Color(0xFF63A4DC),
      Color(0xFF8FB4E3),
      Color(0xFF4CC38A),
      Color(0xFFF28BB4),
      Color(0xFF9AA3B2),
    )
  }
}
