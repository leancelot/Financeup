package com.leancelot.financeup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Fundo sólido e limpo do tema profissional: cinza bem claro no tema claro
 * e cinza-azulado escuro no tema escuro, sem gradientes nem orbes.
 */
@Composable
fun FinanceBackdrop(
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  )
}
