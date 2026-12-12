package com.leancelot.financeup.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.leancelot.financeup.core.model.DefaultMonitoredApps
import com.leancelot.financeup.core.notifications.TestNotification
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.service.FinanceNotificationListenerService
import com.leancelot.financeup.service.ListenerDiagnosticsStore
import com.leancelot.financeup.service.TestNotificationPoster
import kotlinx.coroutines.delay

/**
 * Teste visível de notificação + diagnóstico, em destaque na seção
 * Notificações. O item de teste no sino prova o caminho interno
 * (parser + fila + tela), NÃO a leitura real — o serviço ignora as
 * notificações do próprio app. Quem diagnostica a leitura são os dois
 * estados (acesso concedido × serviço conectado) e o registro da
 * última notificação recebida.
 */
@Composable
fun NotificationTestCard(
  isListenerPermissionGranted: Boolean,
  monitoredPackages: Set<String>,
  onOpenListenerSettings: () -> Unit,
  onSimulatePush: (String, String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var listenerGranted by remember(isListenerPermissionGranted) {
    mutableStateOf(isListenerPermissionGranted)
  }
  var diagnostics by remember {
    mutableStateOf(ListenerDiagnosticsStore.snapshot(context))
  }
  var feedback by remember { mutableStateOf<String?>(null) }

  fun refresh() {
    listenerGranted = FinanceNotificationListenerService.isPermissionGranted(context)
    diagnostics = ListenerDiagnosticsStore.snapshot(context)
  }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }
  // Enquanto o cartão está na tela, reflete conexão/última notificação
  // quase em tempo real (ex.: depois de tocar em Reconectar).
  LaunchedEffect(Unit) {
    while (true) {
      delay(2_000)
      refresh()
    }
  }

  val samplePackage = when {
    TestNotification.SAMPLE_PACKAGE in monitoredPackages -> TestNotification.SAMPLE_PACKAGE
    else -> monitoredPackages.firstOrNull()
  }
  val sampleAppName = samplePackage?.let { DefaultMonitoredApps.displayNameFor(it) }

  FinanceCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("notification_test_card"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Science,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Teste de notificação",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Gera um aviso do sistema e um item de teste para aprovação no sino.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      DiagnosticStatusRow(
        label = if (listenerGranted) {
          "Acesso a notificações: concedido"
        } else {
          "Acesso a notificações: não concedido"
        },
        active = listenerGranted,
        testTag = "notification_listener_status",
      )
      DiagnosticStatusRow(
        label = buildString {
          append(
            if (diagnostics.connected) {
              "Serviço de leitura: conectado"
            } else {
              "Serviço de leitura: desconectado"
            },
          )
          if (diagnostics.lastConnectedAtMillis > 0L) {
            append(" (última conexão ${DateUtils.formatDateTime(diagnostics.lastConnectedAtMillis)})")
          }
        },
        active = diagnostics.connected,
        testTag = "notification_service_status",
      )

      Text(
        text = "Permitir notificações deixa o app mostrar avisos; o acesso a " +
          "notificações é o que deixa ele ler as compras dos bancos. E mesmo " +
          "com acesso, o serviço precisa estar conectado para receber.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (diagnostics.lastPackage != null && diagnostics.lastAtMillis > 0L) {
        Text(
          text = "Última notificação recebida: ${diagnostics.lastPackage} • " +
            "${DateUtils.formatDateTime(diagnostics.lastAtMillis)} • " +
            (diagnostics.lastResult ?: "sem resultado"),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("notification_last_received"),
        )
      } else {
        Text(
          text = "Última notificação recebida: nenhuma desde a instalação desta versão.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("notification_last_received"),
        )
      }

      if (listenerGranted && !diagnostics.connected) {
        OutlinedButton(
          onClick = {
            FinanceNotificationListenerService.requestRebind(context)
            feedback = "Reconectando o serviço de leitura… confira o estado acima em alguns segundos."
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("reconnect_notification_listener_button"),
        ) {
          Text("Reconectar leitura")
        }
      }

      Button(
        onClick = {
          val posted = TestNotificationPoster.post(context)
          feedback = when {
            samplePackage == null -> {
              "Nenhum app está ligado na lista de monitorados, então o item " +
                "de teste não foi gerado. Ligue um banco acima e tente de novo." +
                if (posted) " A notificação do sistema foi mostrada." else ""
            }
            else -> {
              onSimulatePush(
                samplePackage,
                sampleAppName ?: TestNotification.SAMPLE_TITLE,
                TestNotification.sampleText(System.currentTimeMillis().toString()),
              )
              buildString {
                append(
                  "Teste gerado simulando $sampleAppName: confira o item de " +
                    "R$ 12,34 aguardando aprovação no sino. Pode rejeitar lá. " +
                    "Isso prova o caminho interno; a leitura real é o estado " +
                    "do serviço e a última notificação acima.",
                )
                if (!posted) {
                  append(
                    " A notificação do sistema não foi mostrada: permita as " +
                      "notificações do FinanceUp.",
                  )
                }
              }
            }
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("generate_test_notification_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.NotificationsActive,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Gerar notificação de teste",
          modifier = Modifier.padding(start = 8.dp),
        )
      }

      TextButton(
        onClick = onOpenListenerSettings,
        modifier = Modifier.testTag("open_notification_listener_settings_button"),
      ) {
        Text("Abrir acesso a notificações")
      }

      feedback?.let { message ->
        Text(
          text = message,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("notification_test_feedback"),
        )
      }
    }
  }
}

@Composable
private fun DiagnosticStatusRow(
  label: String,
  active: Boolean,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier
        .weight(1f)
        .testTag(testTag),
    )
    StatusPill(
      label = if (active) "Ativo" else "Inativo",
      containerColor = if (active) {
        MaterialTheme.colorScheme.secondaryContainer
      } else {
        MaterialTheme.colorScheme.errorContainer
      },
      contentColor = if (active) {
        MaterialTheme.colorScheme.onSecondaryContainer
      } else {
        MaterialTheme.colorScheme.onErrorContainer
      },
    )
  }
}
