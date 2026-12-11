package com.leancelot.financeup.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.leancelot.financeup.core.model.ThemeMode

/**
 * Cantos bem arredondados, como os cartões da referência profissional.
 */
val FinanceShapes = Shapes(
  extraSmall = RoundedCornerShape(10.dp),
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FinanceUpTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val targetScheme = buildFinanceColorScheme(darkTheme = isDark)
  val targetAtmosphere = buildFinanceAtmosphere(darkTheme = isDark)

  val animSpec = tween<Color>(
    durationMillis = 420,
    easing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f),
  )
  val animatedScheme = targetScheme.copy(
    primary = animateColorAsState(targetScheme.primary, animSpec, label = "primary").value,
    primaryContainer = animateColorAsState(targetScheme.primaryContainer, animSpec, label = "primaryContainer").value,
    onPrimaryContainer = animateColorAsState(targetScheme.onPrimaryContainer, animSpec, label = "onPrimaryContainer").value,
    secondary = animateColorAsState(targetScheme.secondary, animSpec, label = "secondary").value,
    secondaryContainer = animateColorAsState(targetScheme.secondaryContainer, animSpec, label = "secondaryContainer").value,
    onSecondaryContainer = animateColorAsState(targetScheme.onSecondaryContainer, animSpec, label = "onSecondaryContainer").value,
    tertiary = animateColorAsState(targetScheme.tertiary, animSpec, label = "tertiary").value,
    tertiaryContainer = animateColorAsState(targetScheme.tertiaryContainer, animSpec, label = "tertiaryContainer").value,
    onTertiaryContainer = animateColorAsState(targetScheme.onTertiaryContainer, animSpec, label = "onTertiaryContainer").value,
    background = animateColorAsState(targetScheme.background, animSpec, label = "background").value,
    surface = animateColorAsState(targetScheme.surface, animSpec, label = "surface").value,
    surfaceVariant = animateColorAsState(targetScheme.surfaceVariant, animSpec, label = "surfaceVariant").value,
    onBackground = animateColorAsState(targetScheme.onBackground, animSpec, label = "onBackground").value,
    onSurface = animateColorAsState(targetScheme.onSurface, animSpec, label = "onSurface").value,
    onSurfaceVariant = animateColorAsState(targetScheme.onSurfaceVariant, animSpec, label = "onSurfaceVariant").value,
    outline = animateColorAsState(targetScheme.outline, animSpec, label = "outline").value,
  )

  val animatedAtmosphere = targetAtmosphere.copy(
    cardSurface = animateColorAsState(targetAtmosphere.cardSurface, animSpec, label = "cardSurface").value,
    cardSurfaceElevated = animateColorAsState(targetAtmosphere.cardSurfaceElevated, animSpec, label = "cardSurfaceElevated").value,
    border = animateColorAsState(targetAtmosphere.border, animSpec, label = "border").value,
    borderSubtle = animateColorAsState(targetAtmosphere.borderSubtle, animSpec, label = "borderSubtle").value,
    divider = animateColorAsState(targetAtmosphere.divider, animSpec, label = "divider").value,
    accentSoft = animateColorAsState(targetAtmosphere.accentSoft, animSpec, label = "accentSoft").value,
    chartBar = animateColorAsState(targetAtmosphere.chartBar, animSpec, label = "chartBar").value,
    gradientTop = animateColorAsState(targetAtmosphere.gradientTop, animSpec, label = "gradientTop").value,
    gradientMiddle = animateColorAsState(targetAtmosphere.gradientMiddle, animSpec, label = "gradientMiddle").value,
    gradientBottom = animateColorAsState(targetAtmosphere.gradientBottom, animSpec, label = "gradientBottom").value,
    success = animateColorAsState(targetAtmosphere.success, animSpec, label = "success").value,
    successContainer = animateColorAsState(targetAtmosphere.successContainer, animSpec, label = "successContainer").value,
    warning = animateColorAsState(targetAtmosphere.warning, animSpec, label = "warning").value,
    warningContainer = animateColorAsState(targetAtmosphere.warningContainer, animSpec, label = "warningContainer").value,
    danger = animateColorAsState(targetAtmosphere.danger, animSpec, label = "danger").value,
    dangerContainer = animateColorAsState(targetAtmosphere.dangerContainer, animSpec, label = "dangerContainer").value,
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
    LocalFinanceAtmosphere provides animatedAtmosphere,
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
