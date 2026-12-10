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
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSunsetAtmosphere

/**
 * Fundo atmosférico com luz difusa de entardecer em tons pastéis e efeito blur suave
 * para os modos claro e escuro.
 */
@Composable
fun SunsetAmbientBackdrop(
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val baseBg = MaterialTheme.colorScheme.background

  val topTint = if (atmosphere.isDark) {
    atmosphere.orbDuskRose.copy(alpha = 0.11f)
  } else {
    atmosphere.orbWarmPeach.copy(alpha = 0.14f)
  }
  val bottomTint = if (atmosphere.isDark) {
    atmosphere.orbTwilightLavender.copy(alpha = 0.12f)
  } else {
    atmosphere.orbTwilightLavender.copy(alpha = 0.12f)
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
        .blur(radius = 52.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded),
    ) {
      val w = size.width
      val h = size.height
      val primaryAlpha = if (atmosphere.isDark) 0.24f else 0.34f
      val secondaryAlpha = if (atmosphere.isDark) 0.20f else 0.28f
      val accentAlpha = if (atmosphere.isDark) 0.17f else 0.24f

      // Brilho quente entardecer no canto superior direito
      val warmCenter = Offset(w * 0.86f, h * 0.10f)
      val warmRadius = w * 0.82f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            atmosphere.orbWarmPeach.copy(alpha = primaryAlpha),
            atmosphere.orbWarmPeach.copy(alpha = primaryAlpha * 0.38f),
            Color.Transparent,
          ),
          center = warmCenter,
          radius = warmRadius,
        ),
        radius = warmRadius,
        center = warmCenter,
      )

      // Brilho rosa crepúsculo no terço superior esquerdo
      val roseCenter = Offset(w * 0.12f, h * 0.28f)
      val roseRadius = w * 0.72f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            atmosphere.orbDuskRose.copy(alpha = secondaryAlpha),
            atmosphere.orbDuskRose.copy(alpha = secondaryAlpha * 0.32f),
            Color.Transparent,
          ),
          center = roseCenter,
          radius = roseRadius,
        ),
        radius = roseRadius,
        center = roseCenter,
      )

      // Brilho pastel da paleta ativa no centro-inferior
      val accentCenter = Offset(w * 0.78f, h * 0.64f)
      val accentRadius = w * 0.74f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            atmosphere.orbAccent.copy(alpha = accentAlpha),
            atmosphere.orbAccent.copy(alpha = accentAlpha * 0.30f),
            Color.Transparent,
          ),
          center = accentCenter,
          radius = accentRadius,
        ),
        radius = accentRadius,
        center = accentCenter,
      )

      // Brilho lavanda crepúsculo na base esquerda
      val lavenderCenter = Offset(w * 0.22f, h * 0.88f)
      val lavenderRadius = w * 0.78f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            atmosphere.orbTwilightLavender.copy(alpha = secondaryAlpha * 0.9f),
            atmosphere.orbTwilightLavender.copy(alpha = secondaryAlpha * 0.28f),
            Color.Transparent,
          ),
          center = lavenderCenter,
          radius = lavenderRadius,
        ),
        radius = lavenderRadius,
        center = lavenderCenter,
      )
    }
  }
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
