package com.leancelot.financeup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.ui.theme.LocalSunsetAtmosphere

@Composable
fun LockGateScreen(
  onUnlockClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    PastelCard(
      containerColor = atmosphere.glassElevated,
      shape = RoundedCornerShape(14.dp),
      glowAccent = atmosphere.orbWarmPeach,
      modifier = Modifier.widthIn(max = 420.dp),
    ) {
      Column(
        modifier = Modifier.padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f))
            .border(1.dp, atmosphere.glassBorderTop, RoundedCornerShape(12.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(30.dp),
          )
        }
        Text(
          text = "financeup protegido",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(top = 18.dp),
        )
        Text(
          text = "Confirme sua biometria ou PIN do aparelho para visualizar suas finanças.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(top = 8.dp, bottom = 22.dp),
        )
        PastelPrimaryButton(
          text = "Desbloquear agora",
          icon = Icons.Rounded.Fingerprint,
          onClick = onUnlockClick,
          modifier = Modifier.testTag("unlock_biometric_button"),
        )
      }
    }
  }
}
