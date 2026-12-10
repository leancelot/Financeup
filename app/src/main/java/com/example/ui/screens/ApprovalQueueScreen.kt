package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.PendingNotification
import com.example.core.model.TransactionType
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.ui.FinanceUiState
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelEmptyState
import com.example.ui.components.PastelOutlinedButton
import com.example.ui.components.PastelPrimaryButton
import com.example.ui.components.PastelTonalButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSunsetAtmosphere

@Composable
fun ApprovalQueueScreen(
  state: FinanceUiState,
  isListenerPermissionGranted: Boolean,
  onOpenListenerSettings: () -> Unit,
  onApprovePending: (PendingNotification) -> Unit,
  onEditBeforeApprove: (PendingNotification) -> Unit,
  onDismissPending: (PendingNotification) -> Unit,
  onSimulatePush: (packageName: String, title: String, body: String) -> Unit,
  onScanReceiptToQueue: (Uri) -> Unit = {},
  onRefinePendingWithAi: (PendingNotification) -> Unit = {},
  onClearAiError: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val atmosphere = LocalSunsetAtmosphere.current
  var showSimulator by remember { mutableStateOf(false) }
  var simText by remember { mutableStateOf("Compra de R$ 64,90 aprovada em FARMACIA SAO PAULO via Pix") }

  val receiptPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onScanReceiptToQueue(uri)
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(RoundedCornerShape(3.dp))
              .background(
                Brush.linearGradient(
                  listOf(atmosphere.orbDuskRose, atmosphere.orbTwilightLavender),
                ),
              ),
          )
          Text("Fila de aprovação", style = MaterialTheme.typography.headlineSmall)
        }
        Text(
          text = "Notificações de bancos, maquininhas e cupons escaneados por OCR/IA aparecem aqui para você revisar antes de salvar.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Status do leitor de notificacoes + atalho de leitura OCR/IA
    item {
      PastelCard(
        glowAccent = if (isListenerPermissionGranted) atmosphere.orbAccent else atmosphere.warning,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                  if (isListenerPermissionGranted) atmosphere.successContainer else atmosphere.warningContainer,
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = if (isListenerPermissionGranted) atmosphere.success else atmosphere.warning,
                modifier = Modifier.size(19.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isListenerPermissionGranted) {
                  "Captura automática ativa"
                } else {
                  "Permissão de leitura necessária"
                },
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = if (isListenerPermissionGranted) {
                  "Monitorando ${state.preferences.monitoredPackages.size} app(s) selecionado(s)."
                } else {
                  "Libere o acesso às notificações do Android para ler alertas de bancos e maquininhas."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PastelTonalButton(
              text = if (isListenerPermissionGranted) "Permissão" else "Ativar captura",
              onClick = onOpenListenerSettings,
              modifier = Modifier
                .weight(1f)
                .testTag("open_listener_settings_button"),
            )
            PastelTonalButton(
              text = "Ler cupom (IA)",
              icon = Icons.Rounded.DocumentScanner,
              enabled = !state.isAiBusy,
              onClick = {
                receiptPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
              modifier = Modifier
                .weight(1f)
                .testTag("scan_receipt_queue_button"),
            )
          }

          PastelOutlinedButton(
            text = "Testar leitor de notificações",
            icon = Icons.Rounded.Science,
            onClick = { showSimulator = !showSimulator },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("toggle_push_simulator_button"),
          )

          AnimatedVisibility(visible = state.isAiBusy) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              LinearProgressIndicator(
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(3.dp)),
              )
              Text(
                text = state.aiStatusMessage ?: "Processando leitura inteligente...",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          AnimatedVisibility(visible = state.aiErrorMessage != null) {
            state.aiErrorMessage?.let { errMsg ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(atmosphere.dangerContainer)
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = errMsg,
                  style = MaterialTheme.typography.bodySmall,
                  color = atmosphere.danger,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClearAiError) {
                  Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Fechar aviso",
                    tint = atmosphere.danger,
                  )
                }
              }
            }
          }

          AnimatedVisibility(visible = showSimulator) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                "Simular notificação bancária para validar regras:",
                style = MaterialTheme.typography.labelMedium,
              )
              OutlinedTextField(
                value = simText,
                onValueChange = { simText = it },
                label = { Text("Texto da notificação") },
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = atmosphere.glassElevated.copy(alpha = 0.65f),
                  unfocusedContainerColor = atmosphere.glassSurface.copy(alpha = 0.55f),
                  unfocusedBorderColor = atmosphere.glassBorderBottom,
                  focusedTextColor = MaterialTheme.colorScheme.onSurface,
                  unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                  focusedLabelColor = MaterialTheme.colorScheme.primary,
                  unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                  onClick = {
                    onSimulatePush("br.com.gabba.Caixa", "CAIXA • Pix enviado", simText)
                  },
                ) { Text("Caixa (Saída)") }
                TextButton(
                  onClick = {
                    onSimulatePush(
                      "cl.infinitepay.app",
                      "InfinitePay • Venda aprovada",
                      "Venda aprovada no valor de R$ 245,00 via Pix",
                    )
                  },
                ) { Text("InfinitePay (Entrada)") }
                TextButton(
                  onClick = {
                    onSimulatePush("com.nu.production", "Nubank • Compra", simText)
                  },
                ) { Text("Nubank") }
              }
            }
          }
        }
      }
    }

    if (state.pendingNotifications.isEmpty()) {
      item {
        PastelEmptyState(
          title = "Tudo revisado por aqui",
          subtitle = "Quando uma notificação chegar ou você escanear um comprovante, ela aparecerá nesta fila.",
          showIllustration = true,
        )
      }
    } else {
      items(state.pendingNotifications, key = { it.id }) { item ->
        val category = state.categories.firstOrNull { it.id == item.suggestedCategoryId }
        val isIncome = item.detectedType == TransactionType.INCOME
        val isRefiningThis = state.refiningPendingId == item.id

        PastelCard(
          glowAccent = if (isIncome) atmosphere.orbAccent else atmosphere.orbDuskRose,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_card_${item.id}"),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(
                  label = item.appDisplayName,
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                StatusPill(
                  label = item.detectedType.labelPt,
                  containerColor = if (isIncome) atmosphere.successContainer else atmosphere.warningContainer,
                  contentColor = if (isIncome) atmosphere.success else atmosphere.warning,
                )
              }
              Text(
                text = DateUtils.formatDateTime(item.receivedAtMillis),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.title,
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Categoria sugerida: ${category?.name ?: "Outros"}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Text(
                text = if (isIncome) "+ ${CurrencyFormatter.formatCents(item.detectedAmountCents)}"
                else CurrencyFormatter.formatCents(item.detectedAmountCents),
                style = MaterialTheme.typography.headlineSmall,
                color = if (isIncome) atmosphere.success else MaterialTheme.colorScheme.onSurface,
              )
            }

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(atmosphere.glassElevated.copy(alpha = 0.55f))
                .border(0.75.dp, atmosphere.glassBorderBottom, RoundedCornerShape(8.dp))
                .padding(10.dp),
            ) {
              Text(
                text = item.snippet,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              PastelPrimaryButton(
                text = "Aprovar",
                icon = Icons.Rounded.Check,
                onClick = { onApprovePending(item) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("approve_pending_${item.id}"),
              )
              PastelTonalButton(
                text = "Editar",
                icon = Icons.Rounded.Edit,
                onClick = { onEditBeforeApprove(item) },
                modifier = Modifier.testTag("edit_pending_${item.id}"),
              )
              PastelOutlinedButton(
                text = "",
                icon = Icons.Rounded.Close,
                onClick = { onDismissPending(item) },
                modifier = Modifier.testTag("dismiss_pending_${item.id}"),
              )
            }

            // Botao dedicado para refinar estabelecimento, valor e categoria usando IA
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TextButton(
                enabled = !isRefiningThis && state.refiningPendingId == null,
                onClick = { onRefinePendingWithAi(item) },
                modifier = Modifier.testTag("refine_pending_ai_${item.id}"),
              ) {
                if (isRefiningThis) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                  )
                  Spacer(Modifier.size(8.dp))
                  Text("Refinando com IA...")
                } else {
                  Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = "Refinar com IA",
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.size(6.dp))
                  Text("Refinar estabelecimento e categoria (IA)")
                }
              }
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(88.dp)) }
  }
}
