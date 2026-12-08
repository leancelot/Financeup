package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.core.model.CustomPastelColor
import com.example.core.model.PastelPalettePreset
import com.example.core.model.ThemeMode

val FinanceShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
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

  val animDuration = 280
  val animatedScheme = targetScheme.copy(
    primary = animateColorAsState(targetScheme.primary, tween(animDuration), label = "primary").value,
    primaryContainer = animateColorAsState(targetScheme.primaryContainer, tween(animDuration), label = "primaryContainer").value,
    secondary = animateColorAsState(targetScheme.secondary, tween(animDuration), label = "secondary").value,
    secondaryContainer = animateColorAsState(targetScheme.secondaryContainer, tween(animDuration), label = "secondaryContainer").value,
    tertiary = animateColorAsState(targetScheme.tertiary, tween(animDuration), label = "tertiary").value,
    background = animateColorAsState(targetScheme.background, tween(animDuration), label = "background").value,
    surface = animateColorAsState(targetScheme.surface, tween(animDuration), label = "surface").value,
    surfaceVariant = animateColorAsState(targetScheme.surfaceVariant, tween(animDuration), label = "surfaceVariant").value,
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

  MaterialTheme(
    colorScheme = animatedScheme,
    typography = FinanceTypography,
    shapes = FinanceShapes,
    content = content,
  )
}
