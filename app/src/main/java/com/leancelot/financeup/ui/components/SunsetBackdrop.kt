package com.leancelot.financeup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere

/**
 * Fundo da referência: degradê vertical quase imperceptível, azulado no topo
 * e rosado embaixo no tema claro; cinza-azulado escuro no tema escuro.
 * Sem orbes, sem vidro e sem preto puro.
 */
@Composable
fun FinanceBackdrop(
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            atmosphere.gradientTop,
            atmosphere.gradientMiddle,
            atmosphere.gradientBottom,
          ),
        ),
      ),
  )
}
