package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.core.model.PendingNotification
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.ui.FinanceUiState
import com.example.ui.components.PastelCard
import com.example.ui.components.PastelEmptyState
import com.example.ui.components.PastelOutlinedButton
import com.example.ui.components.PastelPrimaryButton
import com.example.ui.components.PastelTonalButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.PastelTokens

@Composable
fun ApprovalQueueScreen(
  state: FinanceUiState,
  isListenerPermissionGranted: Boolean,
  onOpenListenerSettings: () -> Unit,
  onApprovePending: (PendingNotification) -> Unit,
  onEditBeforeApprove: (PendingNotification) -> Unit,
  onDismissPending: (PendingNotification) -> Unit,
  onSimulatePush: (packageName: String, title: String, body: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showSimulator by remember { mutableStateOf(false) }
  var simText by remember { mutableStateOf("Compra de R$ 64,90 aprovada em Mercado Central via Pix") }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Fila de aprovação", style = MaterialTheme.typography.headlineSmall)
        Text(
          text = "Notificações de bancos e maquininhas aparecem aqui para você revisar antes de salvar nos gastos.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Status do leitor de notificacoes
    item {
      PastelCard(
        containerColor = if (isListenerPermissionGranted) {
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
          PastelTokens.WarningContainerLight
        },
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
            Icon(
              Icons.Rounded.NotificationsActive,
              contentDescription = null,
              tint = if (isListenerPermissionGranted) PastelTokens.SuccessPastel else PastelTokens.WarningPastel,
            )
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
                  "Libere o acesso às notificações do Android para ler alertas da Caixa, InfinitePay e outros bancos."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PastelTonalButton(
              text = if (isListenerPermissionGranted) "Gerenciar permissão" else "Ativar captura",
              onClick = onOpenListenerSettings,
              modifier = Modifier
                .weight(1f)
                .testTag("open_listener_settings_button"),
            )
            PastelOutlinedButton(
              text = "Testar leitor",
              icon = Icons.Rounded.Science,
              onClick = { showSimulator = !showSimulator },
              modifier = Modifier.testTag("toggle_push_simulator_button"),
            )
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
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                  onClick = {
                    onSimulatePush("br.com.gabba.Caixa", "CAIXA • Pix enviado", simText)
                  },
                ) { Text("Testar Caixa") }
                TextButton(
                  onClick = {
                    onSimulatePush("cl.infinitepay.app", "InfinitePay • Pagamento", simText)
                  },
                ) { Text("Testar InfinitePay") }
                TextButton(
                  onClick = {
                    onSimulatePush("com.nu.production", "Nubank • Compra", simText)
                  },
                ) { Text("Testar Nubank") }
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
          subtitle = "Quando uma notificação de compra ou pagamento chegar de um app habilitado, ela aparecerá nesta fila.",
          showIllustration = true,
        )
      }
    } else {
      items(state.pendingNotifications, key = { it.id }) { item ->
        val category = state.categories.firstOrNull { it.id == item.suggestedCategoryId }
        PastelCard(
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
              StatusPill(
                label = item.appDisplayName,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
              )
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
                text = CurrencyFormatter.formatCents(item.detectedAmountCents),
                style = MaterialTheme.typography.headlineSmall,
              )
            }

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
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
          }
        }
      }
    }

    item { Spacer(Modifier.height(80.dp)) }
  }
}
