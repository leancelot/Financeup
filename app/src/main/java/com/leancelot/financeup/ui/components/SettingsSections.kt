package com.leancelot.financeup.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.leancelot.financeup.core.ai.readAppCheckDebugSecret
import com.leancelot.financeup.core.model.DefaultMonitoredApps
import com.leancelot.financeup.core.model.FinancialAppCategory
import com.leancelot.financeup.core.model.ThemeMode
import com.leancelot.financeup.core.model.UserPreferences
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere
import kotlinx.coroutines.delay

@Composable
fun SecuritySettingsCard(
  biometricLockEnabled: Boolean,
  onToggleBiometricLock: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  FinanceCard(
    glowAccent = atmosphere.accentSoft,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          Icons.Rounded.Fingerprint,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(19.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Bloqueio por biometria ou PIN",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Protege seus dados ao abrir o app",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = biometricLockEnabled,
        onCheckedChange = onToggleBiometricLock,
        modifier = Modifier.testTag("biometric_lock_switch"),
      )
    }
  }
}

@Composable
fun AgentSettingsCard(
  agentCloudFallbackEnabled: Boolean,
  onToggleAgentCloudFallback: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  FinanceCard(
    glowAccent = atmosphere.accentSoft,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(19.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Agente: usar IA na nuvem quando não entender",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Só o texto do comando é enviado para a IA. " +
            "Desligue para manter tudo no aparelho.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Switch(
        checked = agentCloudFallbackEnabled,
        onCheckedChange = onToggleAgentCloudFallback,
        modifier = Modifier.testTag("agent_cloud_fallback_switch"),
      )
    }
  }
}

@Composable
fun AppearanceSettingsCard(
  prefs: UserPreferences,
  onThemeModeChange: (ThemeMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(true) }

  FinanceCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable { expanded = !expanded },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column {
            Text(
              text = "Aparência",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Tema profissional branco e marinho • ${prefs.themeMode.labelPt}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = if (expanded) "Encolher aparência" else "Expandir aparência",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      val fluidEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)
      AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(tween(380, easing = fluidEasing)) + fadeIn(tween(320, easing = fluidEasing)),
        exit = shrinkVertically(tween(280, easing = fluidEasing)) + fadeOut(tween(220, easing = fluidEasing)),
      ) {
        Column(modifier = Modifier.padding(top = 12.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
              val icon = when (mode) {
                ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                ThemeMode.DARK -> Icons.Rounded.DarkMode
              }
              FilterChip(
                selected = prefs.themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                label = { Text(mode.labelPt) },
                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant,
                  labelColor = MaterialTheme.colorScheme.onSurface,
                  iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                  selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
              )
            }
          }
          Spacer(Modifier.size(10.dp))
          Text(
            text = "O tema claro é o principal. O tema escuro usa cinza-azulado, sem preto puro.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun BackupSettingsCard(
  prefs: UserPreferences,
  isDriveBusy: Boolean,
  onAutoBackupToggle: (Boolean) -> Unit,
  onConnectDrive: () -> Unit,
  onBackupNow: () -> Unit,
  onRequestRestore: () -> Unit,
  onDisconnectDrive: () -> Unit,
  onRequestReset: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  var expanded by remember { mutableStateOf(false) }
  var showManualBackupConfirm by remember { mutableStateOf(false) }
  val connected = !prefs.connectedAccountEmail.isNullOrBlank()
  // Pós-reset aguardando restauração: backup manual só com confirmação,
  // pois substituiria o backup bom do Drive pelos dados atuais (vazios).
  val requestBackupNow: () -> Unit = {
    if (com.leancelot.financeup.core.drive.DriveBackupPolicy
        .requiresManualBackupConfirmation(prefs.awaitingRestore)
    ) {
      showManualBackupConfirm = true
    } else {
      onBackupNow()
    }
  }

  if (showManualBackupConfirm) {
    AlertDialog(
      onDismissRequest = { showManualBackupConfirm = false },
      title = { Text("Substituir o backup do Drive?") },
      text = {
        Text(
          "O app foi resetado e ainda não foi restaurado. Fazer backup " +
            "agora substitui o backup que está no Google Drive pelos " +
            "dados atuais deste aparelho. Se quer recuperar seus dados, " +
            "use Restaurar primeiro.",
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showManualBackupConfirm = false
            onBackupNow()
          },
          modifier = Modifier.testTag("manual_backup_confirm_button"),
        ) { Text("Substituir backup") }
      },
      dismissButton = {
        TextButton(onClick = { showManualBackupConfirm = false }) {
          Text("Cancelar")
        }
      },
    )
  }

  FinanceCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .clip(RoundedCornerShape(8.dp))
          .clickable { expanded = !expanded },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column {
            Text(
              text = "Backup no Google Drive",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = prefs.connectedAccountEmail
                ?: "Conta Google não conectada — toque para conectar",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = if (expanded) "Encolher backup" else "Expandir backup",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      val fluidEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)
      AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(tween(380, easing = fluidEasing)) + fadeIn(tween(320, easing = fluidEasing)),
        exit = shrinkVertically(tween(280, easing = fluidEasing)) + fadeOut(tween(220, easing = fluidEasing)),
      ) {
        Column(
          modifier = Modifier.padding(top = 10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = if (connected) {
              "Conectado: ${prefs.connectedAccountEmail}"
            } else {
              "Nenhuma conta Google conectada neste aparelho."
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("drive_connection_status"),
          )
          Text(
            text = com.leancelot.financeup.core.drive.DriveBackupPolicy
              .lastBackupLabel(prefs.lastBackupMillis),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("last_backup_label"),
          )
          if (!prefs.lastBackupError.isNullOrBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = prefs.lastBackupError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
              )
              TextButton(
                onClick = requestBackupNow,
                enabled = !isDriveBusy,
                modifier = Modifier.testTag("backup_retry_button"),
              ) {
                Text("Tentar de novo")
              }
            }
          }
          if (!prefs.lastDriveFailureDetail.isNullOrBlank()) {
            val clipboardManager = LocalClipboardManager.current
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Detalhe técnico: ${prefs.lastDriveFailureDetail}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = FontFamily.Monospace,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                  .weight(1f)
                  .testTag("drive_failure_detail"),
              )
              TextButton(
                onClick = {
                  clipboardManager.setText(
                    AnnotatedString(prefs.lastDriveFailureDetail),
                  )
                },
                modifier = Modifier.testTag("drive_failure_copy_button"),
              ) {
                Text("Copiar")
              }
            }
          }

          HorizontalDivider(color = atmosphere.divider)

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Backup automático no Drive",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                when {
                  prefs.awaitingRestore ->
                    "App resetado: restaure seu backup ou ligue manualmente " +
                      "para começar a salvar. Nada é enviado automaticamente " +
                      "para não sobrescrever o backup do Drive."
                  connected ->
                    "Salva sozinho alguns minutos após alterações e uma vez por dia"
                  else -> "Conecte sua conta Google para ativar"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = connected && prefs.autoBackupEnabled,
              onCheckedChange = onAutoBackupToggle,
              enabled = connected && !isDriveBusy,
              modifier = Modifier.testTag("auto_backup_switch"),
            )
          }

          if (isDriveBusy) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              Text(
                "Sincronizando com o Google Drive...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FinancePrimaryButton(
              text = "Fazer backup agora",
              icon = Icons.Rounded.CloudUpload,
              enabled = !isDriveBusy,
              onClick = requestBackupNow,
              modifier = Modifier
                .weight(1f)
                .testTag("backup_now_button"),
            )
            FinanceTonalButton(
              text = "Restaurar",
              icon = Icons.Rounded.CloudDownload,
              enabled = !isDriveBusy,
              onClick = onRequestRestore,
              modifier = Modifier
                .weight(1f)
                .testTag("restore_backup_button"),
            )
          }

          if (!connected) {
            FinanceOutlinedButton(
              text = "Conectar conta Google",
              onClick = onConnectDrive,
              enabled = !isDriveBusy,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("connect_drive_button"),
            )
          } else {
            TextButton(
              onClick = onDisconnectDrive,
              enabled = !isDriveBusy,
              modifier = Modifier.testTag("disconnect_drive_button"),
            ) {
              Text("Desconectar conta deste aparelho")
            }
          }

          HorizontalDivider(color = atmosphere.divider)

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Resetar o app",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error,
              )
              Text(
                "Apaga os dados deste aparelho e volta ao início",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TextButton(
              onClick = onRequestReset,
              enabled = !isDriveBusy,
              modifier = Modifier.testTag("reset_app_button"),
            ) {
              Icon(
                Icons.Rounded.RestartAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
              )
              Text("Resetar", color = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }
  }
}

/**
 * Menu compacto e organizado por categorias recolhíveis para os aplicativos financeiros conectados.
 */
@Composable
fun ConnectedAppsSection(
  monitoredPackages: Set<String>,
  onToggleMonitoredApp: (String, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  val catalog = DefaultMonitoredApps.catalog
  val totalActive = catalog.count { it.packageName in monitoredPackages }
  var sectionExpanded by remember { mutableStateOf(true) }
  var expandedCategories by remember {
    mutableStateOf(setOf(FinancialAppCategory.DIGITAL_BANKS))
  }

  val grouped = remember(catalog) {
    FinancialAppCategory.entries.map { cat ->
      cat to catalog.filter { it.category == cat }
    }
  }

  FinanceCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .clip(RoundedCornerShape(8.dp))
          .clickable { sectionExpanded = !sectionExpanded }
          .testTag("connected_apps_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(
              text = "Apps financeiros conectados",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "$totalActive de ${catalog.size} ativos por categoria",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Icon(
          imageVector = if (sectionExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = if (sectionExpanded) "Encolher apps conectados" else "Expandir apps conectados",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      val fluidEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)
      AnimatedVisibility(
        visible = sectionExpanded,
        enter = expandVertically(tween(380, easing = fluidEasing)) + fadeIn(tween(320, easing = fluidEasing)),
        exit = shrinkVertically(tween(280, easing = fluidEasing)) + fadeOut(tween(220, easing = fluidEasing)),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          grouped.forEach { (category, apps) ->
            val isCategoryOpen = category in expandedCategories
            val activeInCat = apps.count { it.packageName in monitoredPackages }
            val catIcon = when (category) {
              FinancialAppCategory.DIGITAL_BANKS -> Icons.Rounded.Smartphone
              FinancialAppCategory.TRADITIONAL_BANKS -> Icons.Rounded.AccountBalance
              FinancialAppCategory.WALLETS_AND_TERMINALS -> Icons.Rounded.Storefront
            }

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(atmosphere.cardSurfaceElevated)
                .border(0.75.dp, atmosphere.borderSubtle, RoundedCornerShape(10.dp)),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .clickable {
                    expandedCategories = if (isCategoryOpen) {
                      expandedCategories - category
                    } else {
                      expandedCategories + category
                    }
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("app_category_${category.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = catIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp),
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = category.labelPt,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  val previewText = apps
                    .filter { it.packageName in monitoredPackages }
                    .joinToString(", ") { it.displayName }
                    .ifBlank { "Nenhum app selecionado" }
                  Text(
                    text = if (isCategoryOpen) "${apps.size} app(s) nesta categoria" else previewText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                StatusPill(
                  label = "$activeInCat/${apps.size}",
                  containerColor = if (activeInCat > 0) {
                    MaterialTheme.colorScheme.primaryContainer
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant
                  },
                  contentColor = if (activeInCat > 0) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                )

                Icon(
                  imageVector = if (isCategoryOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                  contentDescription = if (isCategoryOpen) "Encolher ${category.labelPt}" else "Expandir ${category.labelPt}",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              AnimatedVisibility(
                visible = isCategoryOpen,
                enter = expandVertically(tween(340, easing = fluidEasing)) + fadeIn(tween(280, easing = fluidEasing)),
                exit = shrinkVertically(tween(260, easing = fluidEasing)) + fadeOut(tween(200, easing = fluidEasing)),
              ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                  apps.forEachIndexed { idx, app ->
                    val enabled = app.packageName in monitoredPackages
                    if (idx > 0) {
                      HorizontalDivider(color = atmosphere.divider)
                    }
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .padding(vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Box(
                          modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                              if (enabled) {
                                MaterialTheme.colorScheme.secondaryContainer
                              } else {
                                MaterialTheme.colorScheme.surfaceVariant
                              },
                            ),
                          contentAlignment = Alignment.Center,
                        ) {
                          Text(
                            text = app.displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (enabled) {
                              MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                              MaterialTheme.colorScheme.onSurfaceVariant
                            },
                          )
                        }
                        Text(
                          text = app.displayName,
                          style = MaterialTheme.typography.bodyMedium,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                      }
                      Switch(
                        checked = enabled,
                        onCheckedChange = { onToggleMonitoredApp(app.packageName, it) },
                        modifier = Modifier.testTag("monitored_app_${app.packageName}"),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdvancedNotificationsAndSimulatorCard(
  isListenerPermissionGranted: Boolean,
  isNotificationPostGranted: Boolean,
  onOpenListenerSettings: () -> Unit,
  onRequestPostNotifications: () -> Unit,
  onSimulatePush: (String, String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  var expanded by remember { mutableStateOf(false) }
  var simText by remember { mutableStateOf("PIX enviado para Padaria Central no valor de R$ 28,90") }

  FinanceCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .clip(RoundedCornerShape(8.dp))
          .clickable { expanded = !expanded }
          .testTag("toggle_push_simulator_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            Icons.Rounded.Science,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(
              text = "Permissões e simulador avançado",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Leitura push, lembretes e teste de regras",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = if (expanded) "Encolher opções avançadas" else "Expandir opções avançadas",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      val fluidEasing = CubicBezierEasing(0.25f, 0.72f, 0.22f, 1.0f)
      AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(tween(380, easing = fluidEasing)) + fadeIn(tween(320, easing = fluidEasing)),
        exit = shrinkVertically(tween(280, easing = fluidEasing)) + fadeOut(tween(220, easing = fluidEasing)),
      ) {
        Column(
          modifier = Modifier.padding(top = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Leitura automática (Push)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (isListenerPermissionGranted) {
                  "Acesso às notificações ativo"
                } else {
                  "Permite detectar compras de bancos"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TextButton(
              onClick = onOpenListenerSettings,
              modifier = Modifier.testTag("settings_open_listener_button"),
            ) {
              Text(if (isListenerPermissionGranted) "Ajustar" else "Ativar")
            }
          }

          HorizontalDivider(color = atmosphere.divider)

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Lembretes de vencimento",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (isNotificationPostGranted) {
                  "Alertas diários autorizados"
                } else {
                  "Receba avisos de contas a vencer"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (isNotificationPostGranted) {
              StatusPill(
                label = "Ativo",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            } else {
              TextButton(
                onClick = onRequestPostNotifications,
                modifier = Modifier.testTag("settings_request_notifications_button"),
              ) {
                Text("Permitir")
              }
            }
          }

          HorizontalDivider(color = atmosphere.divider)

          Text(
            text = "Simular notificação bancária",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          OutlinedTextField(
            value = simText,
            onValueChange = { simText = it },
            label = { Text("Texto simulado do banco") },
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = MaterialTheme.colorScheme.onSurface,
              unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = atmosphere.borderSubtle,
              focusedLabelColor = MaterialTheme.colorScheme.primary,
              unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("simulator_notification_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TextButton(
              onClick = { onSimulatePush("com.caixa.tem", "Caixa", simText) },
              modifier = Modifier
                .weight(1f)
                .testTag("simulate_caixa_button"),
            ) {
              Text("Caixa (Saída)", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(
              onClick = {
                onSimulatePush(
                  "io.infinitepay.app",
                  "InfinitePay",
                  "Você recebeu um Pix de R$ 240,00 de Cliente João",
                )
              },
              modifier = Modifier
                .weight(1f)
                .testTag("simulate_infinitepay_button"),
            ) {
              Text("InfinitePay", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(
              onClick = { onSimulatePush("com.nu.production", "Nubank", simText) },
              modifier = Modifier
                .weight(1f)
                .testTag("simulate_nubank_button"),
            ) {
              Text("Nubank", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }
    }
  }
}

/**
 * Seção de desenvolvedor, exibida apenas em builds de depuração: mostra o
 * token de depuração do App Check gerado neste aparelho para ser registrado
 * na lista de permissões do console do Firebase.
 */
@Composable
fun DeveloperAppCheckCard(
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var debugSecret by remember { mutableStateOf<String?>(null) }
  var loadFailed by remember { mutableStateOf(false) }
  var copied by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    try {
      val existing = readAppCheckDebugSecret(context)
      if (existing != null) {
        debugSecret = existing
      } else {
        // Solicitar um token força o provedor de depuração a gerar e
        // persistir o segredo; depois é só reler a preferência.
        FirebaseAppCheck.getInstance().getAppCheckToken(false)
          .addOnCompleteListener {
            val generated = readAppCheckDebugSecret(context)
            if (generated != null) {
              debugSecret = generated
            } else {
              loadFailed = true
            }
          }
      }
    } catch (e: Exception) {
      loadFailed = true
    }
  }

  LaunchedEffect(copied) {
    if (copied) {
      delay(2000)
      copied = false
    }
  }

  FinanceCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("developer_appcheck_section"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Rounded.Science,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(19.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Desenvolvedor",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Token de depuração do App Check",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = "Registre este token no console do Firebase em Segurança → App Check → " +
          "Apps → Gerenciar tokens de depuração para a leitura inteligente funcionar " +
          "neste aparelho.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      val secret = debugSecret
      when {
        secret != null -> {
          SelectionContainer {
            Text(
              text = secret,
              style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("appcheck_debug_token"),
            )
          }
          FinancePrimaryButton(
            text = if (copied) "Copiado" else "Copiar token",
            onClick = {
              clipboardManager.setText(AnnotatedString(secret))
              copied = true
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("appcheck_copy_token_button"),
          )
        }
        loadFailed -> {
          Text(
            text = "Não foi possível gerar o token neste aparelho. Verifique se o " +
              "Firebase está configurado e tente abrir os ajustes novamente.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
        else -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(
              text = "Gerando token…",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
