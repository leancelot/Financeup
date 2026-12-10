package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.core.model.CustomPastelColor
import com.example.core.model.PastelPalettePreset
import com.example.core.model.ThemeMode
import com.example.ui.FinanceUiState
import com.example.ui.components.AppearanceSettingsCard
import com.example.ui.components.BackupSettingsCard
import com.example.ui.components.ConnectedAppsSection
import com.example.ui.components.FinancialManagementCard
import com.example.ui.components.SecuritySettingsCard
import com.example.ui.theme.LocalSunsetAtmosphere

@Composable
fun SettingsScreen(
  state: FinanceUiState,
  onThemeModeChange: (ThemeMode) -> Unit,
  onPalettePresetChange: (PastelPalettePreset) -> Unit,
  onCustomColorChange: (CustomPastelColor) -> Unit,
  onToggleBiometricLock: (Boolean) -> Unit,
  onOpenWallets: () -> Unit,
  onOpenCards: () -> Unit,
  onOpenGoals: () -> Unit,
  onOpenBudgets: () -> Unit,
  onAutoBackupToggle: (Boolean) -> Unit,
  onConnectDrive: () -> Unit,
  onBackupNow: () -> Unit,
  onRestoreBackup: () -> Unit,
  onDisconnectDrive: () -> Unit,
  onToggleMonitoredApp: (String, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  val prefs = state.preferences
  var showRestoreConfirm by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(
              Brush.linearGradient(
                listOf(atmosphere.orbTwilightLavender, atmosphere.orbWarmPeach),
              ),
            ),
        )
        Text(
          text = "Ajustes e personalização",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }
    }

    item {
      SecuritySettingsCard(
        biometricLockEnabled = prefs.biometricLockEnabled,
        onToggleBiometricLock = onToggleBiometricLock,
      )
    }

    item {
      FinancialManagementCard(
        onOpenWallets = onOpenWallets,
        onOpenCards = onOpenCards,
        onOpenGoals = onOpenGoals,
        onOpenBudgets = onOpenBudgets,
      )
    }

    item {
      ConnectedAppsSection(
        monitoredPackages = prefs.monitoredPackages,
        onToggleMonitoredApp = onToggleMonitoredApp,
      )
    }

    item {
      AppearanceSettingsCard(
        prefs = prefs,
        onThemeModeChange = onThemeModeChange,
        onPalettePresetChange = onPalettePresetChange,
        onCustomColorChange = onCustomColorChange,
      )
    }

    item {
      BackupSettingsCard(
        prefs = prefs,
        isDriveBusy = state.isDriveBusy,
        onAutoBackupToggle = onAutoBackupToggle,
        onConnectDrive = onConnectDrive,
        onBackupNow = onBackupNow,
        onRequestRestore = { showRestoreConfirm = true },
        onDisconnectDrive = onDisconnectDrive,
      )
    }

    item { Spacer(Modifier.height(84.dp)) }
  }

  if (showRestoreConfirm) {
    AlertDialog(
      onDismissRequest = { showRestoreConfirm = false },
      shape = RoundedCornerShape(14.dp),
      title = { Text("Restaurar backup do Drive?") },
      text = {
        Text("Os dados locais serão substituídos pela cópia salva no seu Google Drive. Caso o arquivo esteja inválido, nada será apagado.")
      },
      confirmButton = {
        TextButton(
          onClick = {
            showRestoreConfirm = false
            onRestoreBackup()
          },
        ) {
          Text("Restaurar agora")
        }
      },
      dismissButton = {
        TextButton(onClick = { showRestoreConfirm = false }) {
          Text("Cancelar")
        }
      },
    )
  }
}
