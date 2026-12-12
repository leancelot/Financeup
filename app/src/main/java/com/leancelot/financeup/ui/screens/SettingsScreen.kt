package com.leancelot.financeup.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.BuildConfig
import com.leancelot.financeup.core.model.DefaultMonitoredApps
import com.leancelot.financeup.core.model.ThemeMode
import com.leancelot.financeup.ui.FinanceUiState
import com.leancelot.financeup.ui.components.AdminNoticesSheet
import com.leancelot.financeup.ui.components.AdvancedNotificationsAndSimulatorCard
import com.leancelot.financeup.ui.components.AgentSettingsCard
import com.leancelot.financeup.ui.components.AppearanceSettingsCard
import com.leancelot.financeup.ui.components.BackupSettingsCard
import com.leancelot.financeup.ui.components.ConnectedAppsSection
import com.leancelot.financeup.ui.components.DeveloperAppCheckCard
import com.leancelot.financeup.ui.components.FinanceCard
import com.leancelot.financeup.ui.components.NotificationTestCard
import com.leancelot.financeup.ui.components.ReferenceHeader
import com.leancelot.financeup.ui.components.SecuritySettingsCard

/**
 * Ajustes reorganizados por assunto, na mesma tela: busca no topo, seções
 * recolhíveis ordenadas pelo uso provável (Agente e Notificações abertos
 * por padrão, para o interruptor da nuvem e o monitoramento de bancos
 * nunca ficarem escondidos) e nenhuma função removida.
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
  onRefreshSystemNotices: () -> Unit = {},
  onResetApp: (Boolean) -> Unit = {},
  contentBottomPadding: Dp = 110.dp,
  modifier: Modifier = Modifier,
) {
  val prefs = state.preferences
  var showRestoreConfirm by remember { mutableStateOf(false) }
  var resetStep by remember { mutableStateOf(0) }
  var resetDeleteDrive by remember { mutableStateOf(false) }
  var resetTyped by remember { mutableStateOf("") }
  var showAdminNotices by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  var expandedSectionIds by remember {
    mutableStateOf(setOf(SECTION_AGENT, SECTION_NOTIFICATIONS))
  }

  val sections = remember {
    settingsSections(includeDeveloper = BuildConfig.DEBUG)
  }
  val searching = searchQuery.isNotBlank()
  val visibleSections = remember(searchQuery, sections) {
    SettingsSearch.filterSections(searchQuery, sections)
  }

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
        hasUnreadSystemNotices = state.hasUnreadSystemNotices,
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
            text = "Ajustes do agente, notificações, aparência, segurança e backup",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("settings_search_input"),
        placeholder = { Text("Buscar nos ajustes") },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        },
        trailingIcon = if (searching) {
          {
            IconButton(
              onClick = { searchQuery = "" },
              modifier = Modifier.testTag("settings_search_clear"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Limpar busca",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          null
        },
        singleLine = true,
        shape = RoundedCornerShape(24.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
      )
    }

    if (visibleSections.isEmpty()) {
      item {
        FinanceCard(
          shape = RoundedCornerShape(32.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_search_empty"),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.SearchOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(24.dp),
            )
            Text(
              text = "Nenhum ajuste encontrado",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Nada corresponde a \"$searchQuery\". Tente outra palavra, como \"backup\" ou \"biometria\".",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { searchQuery = "" }) {
              Text("Limpar busca")
            }
          }
        }
      }
    }

    items(visibleSections, key = { it.id }) { section ->
      // Durante a busca, resultados aparecem mesmo em seções recolhidas.
      val expanded = searching || section.id in expandedSectionIds
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionHeader(
          section = section,
          expanded = expanded,
          onToggle = {
            if (!searching) {
              expandedSectionIds = if (section.id in expandedSectionIds) {
                expandedSectionIds - section.id
              } else {
                expandedSectionIds + section.id
              }
            }
          },
        )
        if (expanded) {
          when (section.id) {
            SECTION_AGENT -> AgentSettingsCard(
              agentCloudFallbackEnabled = prefs.agentCloudFallbackEnabled,
              onToggleAgentCloudFallback = onToggleAgentCloudFallback,
            )
            SECTION_NOTIFICATIONS -> Column(
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              NotificationTestCard(
                isListenerPermissionGranted = isListenerPermissionGranted,
                monitoredPackages = prefs.monitoredPackages,
                onOpenListenerSettings = onOpenListenerSettings,
                onSimulatePush = onSimulatePush,
              )
              ConnectedAppsSection(
                monitoredPackages = prefs.monitoredPackages,
                onToggleMonitoredApp = onToggleMonitoredApp,
              )
              AdvancedNotificationsAndSimulatorCard(
                isListenerPermissionGranted = isListenerPermissionGranted,
                isNotificationPostGranted = isNotificationPostGranted,
                onOpenListenerSettings = onOpenListenerSettings,
                onRequestPostNotifications = onRequestPostNotifications,
                onSimulatePush = onSimulatePush,
              )
            }
            SECTION_APPEARANCE -> AppearanceSettingsCard(
              prefs = prefs,
              onThemeModeChange = onThemeModeChange,
            )
            SECTION_SECURITY -> SecuritySettingsCard(
              biometricLockEnabled = prefs.biometricLockEnabled,
              onToggleBiometricLock = onToggleBiometricLock,
            )
            SECTION_BACKUP -> BackupSettingsCard(
              prefs = prefs,
              isDriveBusy = state.isDriveBusy,
              onAutoBackupToggle = onAutoBackupToggle,
              onConnectDrive = onConnectDrive,
              onBackupNow = onBackupNow,
              onRequestRestore = { showRestoreConfirm = true },
              onDisconnectDrive = onDisconnectDrive,
              onRequestReset = {
                resetDeleteDrive = false
                resetTyped = ""
                resetStep = 1
              },
            )
            SECTION_ABOUT -> AboutSettingsCard(
              onOpenAdminNotices = { showAdminNotices = true },
            )
            SECTION_DEVELOPER -> DeveloperAppCheckCard()
          }
        }
      }
    }
  }

  if (showAdminNotices) {
    AdminNoticesSheet(
      onDismiss = { showAdminNotices = false },
      onNoticesChanged = onRefreshSystemNotices,
    )
  }

  if (showRestoreConfirm) {
    AlertDialog(
      onDismissRequest = { showRestoreConfirm = false },
      shape = RoundedCornerShape(14.dp),
      title = { Text("Restaurar backup do Drive?") },
      text = {
        Text("Os dados locais serão substituídos pela cópia salva no seu Google Drive. Antes, o app guarda uma cópia de segurança dos dados atuais neste aparelho. Caso o arquivo esteja inválido, nada será apagado.")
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

  if (resetStep == 1) {
    AlertDialog(
      onDismissRequest = { resetStep = 0 },
      shape = RoundedCornerShape(14.dp),
      title = { Text("Resetar o FinanceUp?") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Isso apaga deste aparelho: lançamentos, contas, cartões, metas, " +
              "categorias, fila de aprovação e ajustes locais (tema, biometria, " +
              "bancos monitorados e a conexão com o Google). O app volta ao " +
              "estado de instalação nova. Essa ação não tem desfazer.",
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
              checked = resetDeleteDrive,
              onCheckedChange = { resetDeleteDrive = it },
              enabled = !prefs.connectedAccountEmail.isNullOrBlank(),
              modifier = Modifier.testTag("reset_delete_drive_checkbox"),
            )
            Text(
              if (prefs.connectedAccountEmail.isNullOrBlank()) {
                "Apagar também o backup no Drive (nenhuma conta conectada)"
              } else {
                "Apagar também o backup no Google Drive"
              },
              style = MaterialTheme.typography.bodyMedium,
            )
          }
          Text(
            "Sem marcar, o backup que já está no Drive é mantido e você pode " +
              "restaurar depois.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = { resetStep = 2 },
          modifier = Modifier.testTag("reset_continue_button"),
        ) {
          Text("Continuar", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { resetStep = 0 }) {
          Text("Cancelar")
        }
      },
    )
  }

  if (resetStep == 2) {
    val confirmationValid =
      com.leancelot.financeup.core.drive.DriveBackupPolicy
        .isResetConfirmationValid(resetTyped)
    AlertDialog(
      onDismissRequest = { resetStep = 0 },
      shape = RoundedCornerShape(14.dp),
      title = { Text("Confirmação final") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Para confirmar, digite RESETAR abaixo." +
              if (resetDeleteDrive) {
                " O backup no Google Drive também será apagado."
              } else {
                ""
              },
          )
          OutlinedTextField(
            value = resetTyped,
            onValueChange = { resetTyped = it },
            singleLine = true,
            label = { Text("Digite RESETAR") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("reset_confirmation_input"),
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val deleteDrive = resetDeleteDrive
            resetStep = 0
            resetTyped = ""
            onResetApp(deleteDrive)
          },
          enabled = confirmationValid,
          modifier = Modifier.testTag("reset_confirm_button"),
        ) {
          Text("Resetar agora", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { resetStep = 0 }) {
          Text("Cancelar")
        }
      },
    )
  }
}

@Composable
private fun SettingsSectionHeader(
  section: SettingsSectionSpec,
  expanded: Boolean,
  onToggle: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable { onToggle() }
      .padding(horizontal = 4.dp, vertical = 6.dp)
      .testTag("settings_section_${section.id}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = section.title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = section.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Icon(
      imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
      contentDescription = if (expanded) {
        "Recolher ${section.title}"
      } else {
        "Expandir ${section.title}"
      },
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun AboutSettingsCard(onOpenAdminNotices: () -> Unit = {}) {
  // Entrada discreta da área reservada: 5 toques na versão.
  var versionTaps by remember { mutableStateOf(0) }
  FinanceCard(
    shape = RoundedCornerShape(32.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_about_card"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = "FinanceUp",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Versão ${BuildConfig.VERSION_NAME} • Controle de gastos com leitura " +
          "inteligente, agente e avisos do sistema na central de notificações.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable {
            versionTaps += 1
            if (versionTaps >= ADMIN_ENTRY_TAPS) {
              versionTaps = 0
              onOpenAdminNotices()
            }
          }
          .padding(vertical = 2.dp)
          .testTag("settings_about_version"),
      )
      if (versionTaps in 3 until ADMIN_ENTRY_TAPS) {
        Text(
          text = "Toque mais ${ADMIN_ENTRY_TAPS - versionTaps} " +
            if (ADMIN_ENTRY_TAPS - versionTaps == 1) "vez…" else "vezes…",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

private const val ADMIN_ENTRY_TAPS = 5

private const val SECTION_AGENT = "agente"
private const val SECTION_NOTIFICATIONS = "notificacoes"
private const val SECTION_APPEARANCE = "aparencia"
private const val SECTION_SECURITY = "seguranca"
private const val SECTION_BACKUP = "backup"
private const val SECTION_ABOUT = "sobre"
private const val SECTION_DEVELOPER = "desenvolvedor"

/** Seções na ordem de uso provável, com palavras-chave dos itens de cada uma. */
private fun settingsSections(includeDeveloper: Boolean): List<SettingsSectionSpec> {
  val monitoredNames = DefaultMonitoredApps.catalog.map { it.displayName }
  val sections = mutableListOf(
    SettingsSectionSpec(
      id = SECTION_AGENT,
      title = "Agente",
      subtitle = "Assistente de comandos do app",
      keywords = listOf(
        "agente", "ia", "nuvem", "inteligência artificial", "assistente",
        "comando", "usar ia na nuvem quando não entender",
      ),
    ),
    SettingsSectionSpec(
      id = SECTION_NOTIFICATIONS,
      title = "Notificações",
      subtitle = "Bancos monitorados, permissões e lembretes",
      keywords = listOf(
        "notificações", "bancos", "apps financeiros conectados", "monitorados",
        "leitura automática", "push", "permissões", "lembretes de vencimento",
        "simulador", "simular notificação bancária", "teste de notificação",
        "gerar notificação de teste", "acesso a notificações",
      ) + monitoredNames,
    ),
    SettingsSectionSpec(
      id = SECTION_APPEARANCE,
      title = "Aparência",
      subtitle = "Tema claro, escuro ou do sistema",
      keywords = listOf(
        "aparência", "tema", "claro", "escuro", "sistema", "branco", "marinho",
      ),
    ),
    SettingsSectionSpec(
      id = SECTION_SECURITY,
      title = "Segurança",
      subtitle = "Proteção ao abrir o app",
      keywords = listOf(
        "segurança", "biometria", "pin", "bloqueio", "digital", "senha",
      ),
    ),
    SettingsSectionSpec(
      id = SECTION_BACKUP,
      title = "Backup e dados",
      subtitle = "Cópia dos seus dados no Google Drive",
      keywords = listOf(
        "backup", "drive", "google drive", "restaurar", "dados",
        "backup automático", "conectar", "desconectar", "conta google",
        "resetar", "apagar tudo", "começar do zero",
      ),
    ),
    SettingsSectionSpec(
      id = SECTION_ABOUT,
      title = "Sobre",
      subtitle = "Versão e informações do FinanceUp",
      keywords = listOf("sobre", "versão", "financeup", "informações"),
    ),
  )
  if (includeDeveloper) {
    sections += SettingsSectionSpec(
      id = SECTION_DEVELOPER,
      title = "Desenvolvedor",
      subtitle = "Ferramentas de depuração",
      keywords = listOf("desenvolvedor", "app check", "token", "depuração", "firebase"),
    )
  }
  return sections
}
