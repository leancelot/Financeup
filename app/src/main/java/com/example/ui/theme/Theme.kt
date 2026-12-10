package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.core.model.CustomPastelColor
import com.example.core.model.PastelPalettePreset
import com.example.core.model.ThemeMode

/**
 * Cantos quadrados levemente arredondados para estética minimalista e arquitetônica.
 */
val FinanceShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(10.dp),
  large = RoundedCornerShape(12.dp),
  extraLarge = RoundedCornerShape(14.dp),
)

@Composable
fun FinanceUpTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  palettePreset: PastelPalettePreset = PastelPalettePreset.MINT,
  customColor: CustomPastelColor = CustomPastelColor(),
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val targetScheme = buildPastelColorScheme(
    preset = palettePreset,
    customColor = customColor,
    darkTheme = isDark,
  )
  val targetAtmosphere = buildSunsetAtmosphere(
    preset = palettePreset,
    customColor = customColor,
    darkTheme = isDark,
  )

  val animDuration = 280
  val animatedScheme = targetScheme.copy(
    primary = animateColorAsState(targetScheme.primary, tween(animDuration), label = "primary").value,
    primaryContainer = animateColorAsState(targetScheme.primaryContainer, tween(animDuration), label = "primaryContainer").value,
    onPrimaryContainer = animateColorAsState(targetScheme.onPrimaryContainer, tween(animDuration), label = "onPrimaryContainer").value,
    secondary = animateColorAsState(targetScheme.secondary, tween(animDuration), label = "secondary").value,
    secondaryContainer = animateColorAsState(targetScheme.secondaryContainer, tween(animDuration), label = "secondaryContainer").value,
    onSecondaryContainer = animateColorAsState(targetScheme.onSecondaryContainer, tween(animDuration), label = "onSecondaryContainer").value,
    tertiary = animateColorAsState(targetScheme.tertiary, tween(animDuration), label = "tertiary").value,
    tertiaryContainer = animateColorAsState(targetScheme.tertiaryContainer, tween(animDuration), label = "tertiaryContainer").value,
    onTertiaryContainer = animateColorAsState(targetScheme.onTertiaryContainer, tween(animDuration), label = "onTertiaryContainer").value,
    background = animateColorAsState(targetScheme.background, tween(animDuration), label = "background").value,
    surface = animateColorAsState(targetScheme.surface, tween(animDuration), label = "surface").value,
    surfaceVariant = animateColorAsState(targetScheme.surfaceVariant, tween(animDuration), label = "surfaceVariant").value,
    onBackground = animateColorAsState(targetScheme.onBackground, tween(animDuration), label = "onBackground").value,
    onSurface = animateColorAsState(targetScheme.onSurface, tween(animDuration), label = "onSurface").value,
    onSurfaceVariant = animateColorAsState(targetScheme.onSurfaceVariant, tween(animDuration), label = "onSurfaceVariant").value,
    outline = animateColorAsState(targetScheme.outline, tween(animDuration), label = "outline").value,
  )

  val animatedAtmosphere = targetAtmosphere.copy(
    orbWarmPeach = animateColorAsState(targetAtmosphere.orbWarmPeach, tween(animDuration), label = "orbPeach").value,
    orbDuskRose = animateColorAsState(targetAtmosphere.orbDuskRose, tween(animDuration), label = "orbRose").value,
    orbTwilightLavender = animateColorAsState(targetAtmosphere.orbTwilightLavender, tween(animDuration), label = "orbLavender").value,
    orbAccent = animateColorAsState(targetAtmosphere.orbAccent, tween(animDuration), label = "orbAccent").value,
    glassSurface = animateColorAsState(targetAtmosphere.glassSurface, tween(animDuration), label = "glassSurface").value,
    glassElevated = animateColorAsState(targetAtmosphere.glassElevated, tween(animDuration), label = "glassElevated").value,
    success = animateColorAsState(targetAtmosphere.success, tween(animDuration), label = "success").value,
    successContainer = animateColorAsState(targetAtmosphere.successContainer, tween(animDuration), label = "successContainer").value,
    warning = animateColorAsState(targetAtmosphere.warning, tween(animDuration), label = "warning").value,
    warningContainer = animateColorAsState(targetAtmosphere.warningContainer, tween(animDuration), label = "warningContainer").value,
    danger = animateColorAsState(targetAtmosphere.danger, tween(animDuration), label = "danger").value,
    dangerContainer = animateColorAsState(targetAtmosphere.dangerContainer, tween(animDuration), label = "dangerContainer").value,
  )

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !isDark
      controller.isAppearanceLightNavigationBars = !isDark
    }
  }

  CompositionLocalProvider(
    LocalSunsetAtmosphere provides animatedAtmosphere,
    LocalContentColor provides animatedScheme.onBackground,
  ) {
    MaterialTheme(
      colorScheme = animatedScheme,
      typography = FinanceTypography,
      shapes = FinanceShapes,
      content = content,
    )
  }
}
