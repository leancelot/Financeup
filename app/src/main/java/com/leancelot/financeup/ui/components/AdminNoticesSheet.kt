package com.leancelot.financeup.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.leancelot.financeup.core.avisos.AdminNotice
import com.leancelot.financeup.core.avisos.AdminNoticeException
import com.leancelot.financeup.core.avisos.AdminNotices
import com.leancelot.financeup.core.avisos.AdminNoticesRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Área reservada do desenvolvedor (entrada discreta tocando 5 vezes na
 * versão, em Ajustes → Sobre): login e-mail/senha e publicação de
 * avisos do sistema sem precisar do console do Firebase. A escrita é
 * protegida pelas regras do Firestore; a senha nunca é gravada no app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminNoticesSheet(
  onDismiss: () -> Unit,
  onNoticesChanged: () -> Unit = {},
) {
  val repository = remember { AdminNoticesRepository() }
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var loggedEmail by remember { mutableStateOf(repository.currentEmail()) }
  var email by remember { mutableStateOf(loggedEmail ?: DEFAULT_ADMIN_EMAIL) }
  var password by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }
  var feedback by remember { mutableStateOf<String?>(null) }

  var title by remember { mutableStateOf("") }
  var message by remember { mutableStateOf("") }
  var notices by remember { mutableStateOf<List<AdminNotice>>(emptyList()) }
  var loadingNotices by remember { mutableStateOf(false) }

  fun reloadNotices() {
    if (loggedEmail == null) return
    loadingNotices = true
    scope.launch {
      runCatching { repository.listAll() }
        .onSuccess { notices = it }
        .onFailure { error = friendly(it) }
      loadingNotices = false
    }
  }

  LaunchedEffect(loggedEmail) {
    if (loggedEmail != null) reloadNotices()
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("admin_notices_sheet"),
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 720.dp)
        .navigationBarsPadding()
        .padding(horizontal = 22.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Campaign,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(26.dp),
          )
          Column {
            Text(
              text = "Área reservada",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Avisos do sistema para todos os usuários",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      error?.let { text ->
        item {
          Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("admin_error"),
          )
        }
      }
      feedback?.let { text ->
        item {
          Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("admin_feedback"),
          )
        }
      }

      if (loggedEmail == null) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "Entre com a conta do desenvolvedor para publicar avisos. " +
                "Usuários comuns não têm acesso a esta área.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AdminTextField(
              value = email,
              onValueChange = { email = it },
              label = "E-mail",
              testTag = "admin_email_input",
              keyboardType = KeyboardType.Email,
              enabled = !busy,
            )
            AdminTextField(
              value = password,
              onValueChange = { password = it },
              label = "Senha",
              testTag = "admin_password_input",
              keyboardType = KeyboardType.Password,
              password = true,
              enabled = !busy,
            )
            Button(
              onClick = {
                error = null
                feedback = null
                AdminNotices.validateLogin(email, password)?.let {
                  error = it
                  return@Button
                }
                busy = true
                scope.launch {
                  runCatching { repository.signIn(email, password) }
                    .onSuccess { logged ->
                      loggedEmail = logged
                      password = ""
                      feedback = "Login feito como $logged."
                    }
                    .onFailure { error = friendly(it) }
                  busy = false
                }
              },
              enabled = !busy,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_login_button"),
              shape = RoundedCornerShape(24.dp),
            ) {
              if (busy) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.Lock,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Text("  Entrar")
              }
            }
          }
        }
      } else {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Logado como $loggedEmail",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
              OutlinedButton(
                onClick = {
                  repository.signOut()
                  loggedEmail = null
                  notices = emptyList()
                  feedback = null
                  error = null
                },
                modifier = Modifier.testTag("admin_logout_button"),
                shape = RoundedCornerShape(24.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Logout,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Text("  Sair")
              }
            }

            Text(
              text = "Publicar aviso",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            AdminTextField(
              value = title,
              onValueChange = { title = it },
              label = "Título do aviso",
              testTag = "admin_title_input",
              enabled = !busy,
            )
            AdminTextField(
              value = message,
              onValueChange = { message = it },
              label = "Mensagem",
              testTag = "admin_message_input",
              singleLine = false,
              enabled = !busy,
            )
            Button(
              onClick = {
                error = null
                feedback = null
                AdminNotices.validateForm(title, message)?.let {
                  error = it
                  return@Button
                }
                busy = true
                scope.launch {
                  runCatching { repository.publish(title, message) }
                    .onSuccess {
                      title = ""
                      message = ""
                      feedback = "Aviso publicado. Ele já aparece no sino dos usuários."
                      onNoticesChanged()
                      reloadNotices()
                    }
                    .onFailure { error = friendly(it) }
                  busy = false
                }
              },
              enabled = !busy,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_publish_button"),
              shape = RoundedCornerShape(24.dp),
            ) {
              if (busy) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Text("Publicar aviso")
              }
            }
          }
        }

        item {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Avisos publicados",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (loadingNotices) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp))
            }
          }
        }

        if (!loadingNotices && notices.isEmpty()) {
          item {
            Text(
              text = "Nenhum aviso ainda. Publique o primeiro acima.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        items(notices, key = { it.id }) { notice ->
          FinanceCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_notice_${notice.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = notice.title,
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = notice.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = (if (notice.active) "Ativo" else "Inativo") +
                    formatAdminDate(notice.dateMillis),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (notice.active) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                )
              }
              Switch(
                checked = notice.active,
                enabled = !busy,
                onCheckedChange = { active ->
                  error = null
                  busy = true
                  scope.launch {
                    runCatching { repository.setActive(notice.id, active) }
                      .onSuccess {
                        feedback = if (active) {
                          "Aviso ativado."
                        } else {
                          "Aviso desativado; ele some do sino dos usuários."
                        }
                        onNoticesChanged()
                        reloadNotices()
                      }
                      .onFailure { error = friendly(it) }
                    busy = false
                  }
                },
                modifier = Modifier.testTag("admin_notice_toggle_${notice.id}"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  testTag: String,
  keyboardType: KeyboardType = KeyboardType.Text,
  password: Boolean = false,
  singleLine: Boolean = true,
  enabled: Boolean = true,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
    singleLine = singleLine,
    minLines = if (singleLine) 1 else 3,
    enabled = enabled,
    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    visualTransformation = if (password) {
      PasswordVisualTransformation()
    } else {
      androidx.compose.ui.text.input.VisualTransformation.None
    },
    shape = RoundedCornerShape(24.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    ),
  )
}

private fun friendly(error: Throwable): String =
  (error as? AdminNoticeException)?.message
    ?: AdminNotices.friendlyError(null)

private fun formatAdminDate(dateMillis: Long): String {
  if (dateMillis <= 0L) return ""
  val formatted = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
    .format(Date(dateMillis))
  return " • $formatted"
}

private const val DEFAULT_ADMIN_EMAIL = "leancelot@outlook.com"
