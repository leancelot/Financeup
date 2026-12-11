package com.leancelot.financeup.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.BuildConfig
import com.leancelot.financeup.core.model.ThemeMode
import com.leancelot.financeup.ui.FinanceUiState
import com.leancelot.financeup.ui.components.AdvancedNotificationsAndSimulatorCard
import com.leancelot.financeup.ui.components.AgentSettingsCard
import com.leancelot.financeup.ui.components.AppearanceSettingsCard
import com.leancelot.financeup.ui.components.BackupSettingsCard
import com.leancelot.financeup.ui.components.ConnectedAppsSection
import com.leancelot.financeup.ui.components.DeveloperAppCheckCard
import com.leancelot.financeup.ui.components.FinanceCard
import com.leancelot.financeup.ui.components.ReferenceHeader
import com.leancelot.financeup.ui.components.SecuritySettingsCard

/**
 * Perfil/Ajustes no padrão da referência, mantendo segurança, apps
 * monitorados, aparência, backup e notificações.
 */
@Composable
fun SettingsScreen(
  state: FinanceUiState,
  isListenerPermissionGranted: Boolean,
  isNotificationPostGranted: Boolean,
  onThemeModeChange: (ThemeMode) -> Unit,
  onToggleBiometricLock: (Boolean) -> Unit,
  onAutoBackupToggle: (Boolean) -> Unit,
  onConnectDrive: () -> Unit,
  onBackupNow: () -> Unit,
  onRestoreBackup: () -> Unit,
  onDisconnectDrive: () -> Unit,
  onToggleMonitoredApp: (String, Boolean) -> Unit,
  onOpenListenerSettings: () -> Unit,
  onRequestPostNotifications: () -> Unit,
  onSimulatePush: (String, String, String) -> Unit,
  onOpenNotifications: () -> Unit = {},
  onToggleAgentCloudFallback: (Boolean) -> Unit = {},
  contentBottomPadding: Dp = 110.dp,
  modifier: Modifier = Modifier,
) {
  val prefs = state.preferences
  var showRestoreConfirm by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 20.dp, top = 20.dp, end = 20.dp, bottom = contentBottomPadding),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    item {
      ReferenceHeader(
        title = "Perfil",
        pendingCount = state.pendingCount,
        onOpenNotifications = onOpenNotifications,
      )
    }

    item {
      FinanceCard(
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Leandro",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Ajustes de segurança, bancos conectados, aparência e backup",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    item {
      SecuritySettingsCard(
        biometricLockEnabled = prefs.biometricLockEnabled,
        onToggleBiometricLock = onToggleBiometricLock,
      )
    }

    item {
      AgentSettingsCard(
        agentCloudFallbackEnabled = prefs.agentCloudFallbackEnabled,
        onToggleAgentCloudFallback = onToggleAgentCloudFallback,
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

    item {
      AdvancedNotificationsAndSimulatorCard(
        isListenerPermissionGranted = isListenerPermissionGranted,
        isNotificationPostGranted = isNotificationPostGranted,
        onOpenListenerSettings = onOpenListenerSettings,
        onRequestPostNotifications = onRequestPostNotifications,
        onSimulatePush = onSimulatePush,
      )
    }

    if (BuildConfig.DEBUG) {
      item {
        DeveloperAppCheckCard()
      }
    }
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
