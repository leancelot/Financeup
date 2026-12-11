package com.leancelot.financeup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.leancelot.financeup.ui.theme.LocalSunsetAtmosphere

/**
 * Fundo atmosférico de entardecer em tons pastéis com cache de gradientes radiais multi-stop,
 * garantindo renderização leve e fluida sem quedas de FPS durante animações e rolagens.
 */
@Composable
fun SunsetAmbientBackdrop(
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val baseBg = MaterialTheme.colorScheme.background

  val topTint = if (atmosphere.isDark) {
    atmosphere.orbDuskRose.copy(alpha = 0.12f)
  } else {
    atmosphere.orbWarmPeach.copy(alpha = 0.15f)
  }
  val bottomTint = if (atmosphere.isDark) {
    atmosphere.orbTwilightLavender.copy(alpha = 0.13f)
  } else {
    atmosphere.orbTwilightLavender.copy(alpha = 0.13f)
  }

  val bgBrush = Brush.verticalGradient(
    colors = listOf(
      baseBg,
      lerpOverlay(baseBg, topTint),
      lerpOverlay(baseBg, bottomTint),
      baseBg,
    ),
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(bgBrush)
      .drawWithCache {
        val w = size.width
        val h = size.height
        val primaryAlpha = if (atmosphere.isDark) 0.25f else 0.34f
        val secondaryAlpha = if (atmosphere.isDark) 0.20f else 0.28f
        val accentAlpha = if (atmosphere.isDark) 0.18f else 0.24f

        val orb1Center = Offset(w * 0.86f, h * 0.10f)
        val orb1Radius = w * 0.92f
        val orb1Brush = smoothOrbBrush(atmosphere.orbWarmPeach, primaryAlpha, orb1Center, orb1Radius)

        val orb2Center = Offset(w * 0.12f, h * 0.28f)
        val orb2Radius = w * 0.84f
        val orb2Brush = smoothOrbBrush(atmosphere.orbDuskRose, secondaryAlpha, orb2Center, orb2Radius)

        val orb3Center = Offset(w * 0.78f, h * 0.64f)
        val orb3Radius = w * 0.86f
        val orb3Brush = smoothOrbBrush(atmosphere.orbAccent, accentAlpha, orb3Center, orb3Radius)

        val orb4Center = Offset(w * 0.22f, h * 0.88f)
        val orb4Radius = w * 0.90f
        val orb4Brush = smoothOrbBrush(atmosphere.orbTwilightLavender, secondaryAlpha * 0.9f, orb4Center, orb4Radius)

        onDrawBehind {
          drawCircle(brush = orb1Brush, radius = orb1Radius, center = orb1Center)
          drawCircle(brush = orb2Brush, radius = orb2Radius, center = orb2Center)
          drawCircle(brush = orb3Brush, radius = orb3Radius, center = orb3Center)
          drawCircle(brush = orb4Brush, radius = orb4Radius, center = orb4Center)
        }
      },
  )
}

private fun smoothOrbBrush(
  color: Color,
  alpha: Float,
  center: Offset,
  radius: Float,
): Brush {
  val safeRadius = radius.coerceAtLeast(1f)
  return Brush.radialGradient(
    colorStops = arrayOf(
      0.0f to color.copy(alpha = alpha),
      0.24f to color.copy(alpha = alpha * 0.72f),
      0.52f to color.copy(alpha = alpha * 0.34f),
      0.78f to color.copy(alpha = alpha * 0.10f),
      1.0f to Color.Transparent,
    ),
    center = center,
    radius = safeRadius,
  )
}

private fun lerpOverlay(base: Color, overlay: Color): Color {
  val a = overlay.alpha
  return Color(
    red = base.red * (1f - a) + overlay.red * a,
    green = base.green * (1f - a) + overlay.green * a,
    blue = base.blue * (1f - a) + overlay.blue * a,
    alpha = 1f,
  )
}
