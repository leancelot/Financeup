package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.CustomPastelColor
import com.example.core.model.DefaultMonitoredApps
import com.example.core.model.PastelPalettePreset
import com.example.core.model.ThemeMode
import com.example.core.util.DateUtils
import com.example.ui.FinanceUiState
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelOutlinedButton
import com.example.ui.components.PastelPrimaryButton
import com.example.ui.components.PastelTonalButton
import com.example.ui.theme.pastelAccentPreviewColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  state: FinanceUiState,
  onThemeModeChange: (ThemeMode) -> Unit,
  onPalettePresetChange: (PastelPalettePreset) -> Unit,
  onCustomColorChange: (CustomPastelColor) -> Unit,
  onAutoBackupToggle: (Boolean) -> Unit,
  onConnectDrive: () -> Unit,
  onBackupNow: () -> Unit,
  onRestoreBackup: () -> Unit,
  onDisconnectDrive: () -> Unit,
  onToggleMonitoredApp: (String, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val prefs = state.preferences
  var showRestoreConfirm by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Text("Ajustes e personalização", style = MaterialTheme.typography.headlineSmall)
    }

    // Tema claro / escuro & paletas pasteis + cor livre
    item {
      PastelCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Aparência em tons pastéis", style = MaterialTheme.typography.titleMedium)
          }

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
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
              )
            }
          }

          Text("Paleta pastel", style = MaterialTheme.typography.titleSmall)

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PastelPalettePreset.entries.forEach { preset ->
              val selected = prefs.palettePreset == preset
              val previewColor = pastelAccentPreviewColor(preset, prefs.customColor)
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier
                  .clickable { onPalettePresetChange(preset) }
                  .testTag("palette_${preset.name.lowercase()}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (preset == PastelPalettePreset.CUSTOM) {
                    Icon(
                      Icons.Rounded.ColorLens,
                      contentDescription = null,
                      tint = previewColor,
                      modifier = Modifier.size(18.dp),
                    )
                  } else {
                    Box(
                      modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(previewColor),
                    )
                  }
                  Text(preset.labelPt, style = MaterialTheme.typography.labelLarge)
                }
              }
            }
          }

          AnimatedVisibility(visible = prefs.palettePreset == PastelPalettePreset.CUSTOM) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("Seletor de cor pastel livre", style = MaterialTheme.typography.titleSmall)
                Box(
                  modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(pastelAccentPreviewColor(PastelPalettePreset.CUSTOM, prefs.customColor)),
                )
              }

              Text("Matiz", style = MaterialTheme.typography.labelSmall)
              Slider(
                value = prefs.customColor.hue,
                onValueChange = { onCustomColorChange(prefs.customColor.copy(hue = it)) },
                valueRange = 0f..360f,
                modifier = Modifier.testTag("custom_hue_slider"),
              )

              Text("Suavidade (Saturação)", style = MaterialTheme.typography.labelSmall)
              Slider(
                value = prefs.customColor.saturation,
                onValueChange = { onCustomColorChange(prefs.customColor.copy(saturation = it)) },
                valueRange = 0.18f..0.60f,
              )

              Text("Luminosidade", style = MaterialTheme.typography.labelSmall)
              Slider(
                value = prefs.customColor.lightness,
                onValueChange = { onCustomColorChange(prefs.customColor.copy(lightness = it)) },
                valueRange = 0.55f..0.85f,
              )
            }
          }
        }
      }
    }

    // Google Drive Backup
    item {
      PastelCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Backup automático no Google Drive", style = MaterialTheme.typography.titleMedium)
          }

          Text(
            text = if (prefs.connectedAccountEmail != null) {
              "Status: ${prefs.connectedAccountEmail}"
            } else {
              "Conecte sua conta Google para salvar automaticamente suas despesas e categorias."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Text(
            text = prefs.lastBackupMillis?.let {
              "Último backup: ${DateUtils.formatDateTime(it)}"
            } ?: "Nenhum backup enviado ainda.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Backup automático diário", style = MaterialTheme.typography.titleSmall)
              Text(
                "Envia uma cópia segura a cada 24h via Wi-Fi ou dados",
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

          if (state.isDriveBusy) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
              Text("Sincronizando com o Google Drive...", style = MaterialTheme.typography.bodySmall)
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            PastelPrimaryButton(
              text = "Fazer backup",
              icon = Icons.Rounded.CloudUpload,
              enabled = !state.isDriveBusy,
              onClick = onBackupNow,
              modifier = Modifier
                .weight(1f)
                .testTag("backup_now_button"),
            )
            PastelTonalButton(
              text = "Restaurar",
              icon = Icons.Rounded.CloudDownload,
              enabled = !state.isDriveBusy,
              onClick = { showRestoreConfirm = true },
              modifier = Modifier
                .weight(1f)
                .testTag("restore_backup_button"),
            )
          }

          if (prefs.connectedAccountEmail == null) {
            PastelOutlinedButton(
              text = "Conectar Google Drive",
              onClick = onConnectDrive,
              enabled = !state.isDriveBusy,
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

    // Apps bancarios monitorados
    item {
      PastelCard(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text("Apps financeiros monitorados", style = MaterialTheme.typography.titleMedium)
          Text(
            text = "Escolha de quais bancos e carteiras o financeup deve capturar notificações para a fila de aprovação.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          DefaultMonitoredApps.catalog.forEach { app ->
            val enabled = app.packageName in prefs.monitoredPackages
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(app.displayName, style = MaterialTheme.typography.bodyLarge)
              Switch(
                checked = enabled,
                onCheckedChange = { onToggleMonitoredApp(app.packageName, it) },
              )
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(80.dp)) }
  }

  if (showRestoreConfirm) {
    AlertDialog(
      onDismissRequest = { showRestoreConfirm = false },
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
