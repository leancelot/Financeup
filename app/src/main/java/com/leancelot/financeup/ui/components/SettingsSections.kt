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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Storefront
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.model.DefaultMonitoredApps
import com.leancelot.financeup.core.model.FinancialAppCategory
import com.leancelot.financeup.core.model.ThemeMode
import com.leancelot.financeup.core.model.UserPreferences
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.ui.theme.LocalFinanceAtmosphere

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
          Icons.Outlined.Fingerprint,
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
          Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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
          imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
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
                ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                ThemeMode.LIGHT -> Icons.Outlined.LightMode
                ThemeMode.DARK -> Icons.Outlined.DarkMode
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
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalFinanceAtmosphere.current
  var expanded by remember { mutableStateOf(false) }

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
          Icon(Icons.Outlined.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column {
            Text(
              text = "Backup no Google Drive",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = prefs.connectedAccountEmail ?: "Toque para conectar ou restaurar",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Icon(
          imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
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
            text = prefs.lastBackupMillis?.let {
              "Último backup: ${DateUtils.formatDateTime(it)}"
            } ?: "Nenhum backup enviado ainda.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )

          HorizontalDivider(color = atmosphere.divider)

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Backup automático diário",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                "Envia uma cópia segura a cada 24h",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = prefs.autoBackupEnabled,
              onCheckedChange = onAutoBackupToggle,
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
              text = "Fazer backup",
              icon = Icons.Outlined.CloudUpload,
              enabled = !isDriveBusy,
              onClick = onBackupNow,
              modifier = Modifier
                .weight(1f)
                .testTag("backup_now_button"),
            )
            FinanceTonalButton(
              text = "Restaurar",
              icon = Icons.Outlined.CloudDownload,
              enabled = !isDriveBusy,
              onClick = onRequestRestore,
              modifier = Modifier
                .weight(1f)
                .testTag("restore_backup_button"),
            )
          }

          if (prefs.connectedAccountEmail == null) {
            FinanceOutlinedButton(
              text = "Conectar Google Drive",
              onClick = onConnectDrive,
              enabled = !isDriveBusy,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("connect_drive_button"),
            )
          } else {
            TextButton(onClick = onDisconnectDrive) {
              Text("Desconectar conta deste aparelho")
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
            Icons.Outlined.NotificationsActive,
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
          imageVector = if (sectionExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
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
              FinancialAppCategory.DIGITAL_BANKS -> Icons.Outlined.Smartphone
              FinancialAppCategory.TRADITIONAL_BANKS -> Icons.Outlined.AccountBalance
              FinancialAppCategory.WALLETS_AND_TERMINALS -> Icons.Outlined.Storefront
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
                  imageVector = if (isCategoryOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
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
            Icons.Outlined.Science,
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
          imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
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
