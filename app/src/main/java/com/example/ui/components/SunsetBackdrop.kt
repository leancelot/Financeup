package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSunsetAtmosphere

/**
 * Fundo atmosférico de entardecer em tons pastéis otimizado para renderização fluida (120Hz):
 * usa gradientes radiais multi-stop suaves com camada offscreen sem gargalo de blur pesado em tela cheia.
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

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            baseBg,
            lerpOverlay(baseBg, topTint),
            lerpOverlay(baseBg, bottomTint),
            baseBg,
          ),
        ),
      ),
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .blur(radius = 16.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded),
    ) {
      val w = size.width
      val h = size.height
      val primaryAlpha = if (atmosphere.isDark) 0.26f else 0.36f
      val secondaryAlpha = if (atmosphere.isDark) 0.21f else 0.30f
      val accentAlpha = if (atmosphere.isDark) 0.19f else 0.26f

      drawSmoothOrb(
        color = atmosphere.orbWarmPeach,
        alpha = primaryAlpha,
        center = Offset(w * 0.86f, h * 0.10f),
        radius = w * 0.86f,
      )
      drawSmoothOrb(
        color = atmosphere.orbDuskRose,
        alpha = secondaryAlpha,
        center = Offset(w * 0.12f, h * 0.28f),
        radius = w * 0.78f,
      )
      drawSmoothOrb(
        color = atmosphere.orbAccent,
        alpha = accentAlpha,
        center = Offset(w * 0.78f, h * 0.64f),
        radius = w * 0.80f,
      )
      drawSmoothOrb(
        color = atmosphere.orbTwilightLavender,
        alpha = secondaryAlpha * 0.9f,
        center = Offset(w * 0.22f, h * 0.88f),
        radius = w * 0.84f,
      )
    }
  }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSmoothOrb(
  color: Color,
  alpha: Float,
  center: Offset,
  radius: Float,
) {
  drawCircle(
    brush = Brush.radialGradient(
      colorStops = arrayOf(
        0.0f to color.copy(alpha = alpha),
        0.28f to color.copy(alpha = alpha * 0.68f),
        0.58f to color.copy(alpha = alpha * 0.28f),
        0.82f to color.copy(alpha = alpha * 0.08f),
        1.0f to Color.Transparent,
      ),
      center = center,
      radius = radius,
    ),
    radius = radius,
    center = center,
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
