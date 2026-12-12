package com.leancelot.financeup.core.avisos

import com.google.firebase.Timestamp
import java.util.Date

/** Aviso na visão da área reservada: inclui inativos, para ativar/desativar. */
data class AdminNotice(
  val id: String,
  val title: String,
  val message: String,
  val active: Boolean,
  val dateMillis: Long,
)

/**
 * Regras puras da área reservada de avisos (validação do formulário,
 * lista administrativa e tradução de erros), sem rede — testável com
 * dados simulados. A escrita de verdade é protegida pelas regras do
 * Firestore, que só aceitam a conta do desenvolvedor autenticada.
 */
object AdminNotices {

  const val MAX_TITLE_LENGTH = 120
  const val MAX_MESSAGE_LENGTH = 1_000

  /** Erro de validação do formulário, ou null quando pode publicar. */
  fun validateForm(title: String, message: String): String? = when {
    title.isBlank() -> "Escreva um título para o aviso."
    title.trim().length > MAX_TITLE_LENGTH ->
      "O título pode ter no máximo $MAX_TITLE_LENGTH caracteres."
    message.isBlank() -> "Escreva a mensagem do aviso."
    message.trim().length > MAX_MESSAGE_LENGTH ->
      "A mensagem pode ter no máximo $MAX_MESSAGE_LENGTH caracteres."
    else -> null
  }

  fun validateLogin(email: String, password: String): String? = when {
    email.isBlank() || !email.contains("@") -> "Confira o e-mail informado."
    password.isEmpty() -> "Digite a senha."
    else -> null
  }

  /** Todos os avisos (ativos e inativos), mais recentes primeiro. */
  fun processAdmin(documents: List<Pair<String, Map<String, Any?>>>): List<AdminNotice> =
    documents
      .mapNotNull { (id, data) -> parseAdminDocument(id, data) }
      .sortedWith(compareByDescending<AdminNotice> { it.dateMillis }.thenBy { it.id })

  fun parseAdminDocument(id: String, data: Map<String, Any?>): AdminNotice? {
    val title = (data["titulo"] as? String)?.trim().orEmpty()
    val message = (data["mensagem"] as? String)?.trim().orEmpty()
    if (title.isEmpty() || message.isEmpty()) return null
    val active = when (val raw = data["ativo"]) {
      is Boolean -> raw
      is String -> raw.equals("true", ignoreCase = true)
      else -> false
    }
    return AdminNotice(
      id = id,
      title = title,
      message = message,
      active = active,
      dateMillis = parseDateMillis(data["data"]),
    )
  }

  /** Traduz códigos de erro do Firebase Auth/Firestore para pt-BR. */
  fun friendlyError(code: String?): String = when (code) {
    "ERROR_INVALID_EMAIL" -> "E-mail inválido. Confira e tente de novo."
    "ERROR_USER_NOT_FOUND", "ERROR_INVALID_CREDENTIAL" ->
      "E-mail ou senha incorretos."
    "ERROR_WRONG_PASSWORD" -> "Senha incorreta. Tente de novo."
    "ERROR_USER_DISABLED" -> "Esta conta foi desativada."
    "ERROR_TOO_MANY_REQUESTS" ->
      "Muitas tentativas. Aguarde um pouco e tente de novo."
    "ERROR_NETWORK_REQUEST_FAILED", "UNAVAILABLE" ->
      "Sem conexão. Verifique a internet e tente de novo."
    "PERMISSION_DENIED" ->
      "Sem permissão para publicar. Entre com a conta do desenvolvedor."
    "UNAUTHENTICATED" -> "Sessão expirada. Entre de novo para continuar."
    else -> "Algo deu errado. Tente de novo em instantes."
  }

  private fun parseDateMillis(raw: Any?): Long = when (raw) {
    is Timestamp -> raw.toDate().time
    is Date -> raw.time
    is Number -> {
      val value = raw.toLong()
      if (value in 1..9_999_999_999L) value * 1_000L else value
    }
    is String -> raw.trim().toLongOrNull()?.let { parseDateMillis(it) } ?: 0L
    else -> 0L
  }
}
