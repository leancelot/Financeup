package com.leancelot.financeup.core.avisos

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Aviso do sistema publicado pelo desenvolvedor (coleção `avisos` do
 * Firestore) e exibido na seção "Mensagens do app" da central de
 * notificações. Somente leitura: nenhum dado do usuário é enviado.
 */
data class SystemNotice(
  val id: String,
  val title: String,
  val message: String,
  val dateMillis: Long,
)

/**
 * Parsing defensivo dos documentos de avisos e regras puras (ordenação,
 * filtro de ativos, não lidos e cache local), sem rede — testável em
 * testes unitários com dados simulados.
 */
object SystemNoticeParser {

  const val MAX_NOTICES = 20

  /**
   * Converte um documento bruto em aviso, ou null quando inativo/inválido.
   * Campos esperados: titulo (string), mensagem (string), ativo (boolean)
   * e data (timestamp). Qualquer desvio de tipo não quebra: o documento é
   * apenas ignorado (ou a data vira 0, indo para o fim da lista).
   */
  fun parseDocument(id: String, data: Map<String, Any?>): SystemNotice? {
    val active = when (val raw = data["ativo"]) {
      is Boolean -> raw
      is String -> raw.equals("true", ignoreCase = true)
      else -> false
    }
    if (!active) return null

    val title = (data["titulo"] as? String)?.trim().orEmpty()
    val message = (data["mensagem"] as? String)?.trim().orEmpty()
    if (title.isEmpty() || message.isEmpty()) return null

    return SystemNotice(
      id = id,
      title = title,
      message = message,
      dateMillis = parseDateMillis(data["data"]),
    )
  }

  /** Filtra ativos/válidos, ordena do mais novo para o mais antigo e limita. */
  fun process(documents: List<Pair<String, Map<String, Any?>>>): List<SystemNotice> =
    documents
      .mapNotNull { (id, data) -> parseDocument(id, data) }
      .sortedWith(compareByDescending<SystemNotice> { it.dateMillis }.thenBy { it.id })
      .take(MAX_NOTICES)

  fun unreadCount(notices: List<SystemNotice>, lastSeenMillis: Long): Int =
    notices.count { it.dateMillis > lastSeenMillis }

  fun hasUnread(notices: List<SystemNotice>, lastSeenMillis: Long): Boolean =
    unreadCount(notices, lastSeenMillis) > 0

  private fun parseDateMillis(raw: Any?): Long = when (raw) {
    is Timestamp -> raw.toDate().time
    is Date -> raw.time
    is Number -> {
      val value = raw.toLong()
      // Aceita segundos ou milissegundos desde a epoch.
      if (value in 1..9_999_999_999L) value * 1_000L else value
    }
    is String -> parseIsoDateMillis(raw.trim())
    else -> 0L
  }

  private fun parseIsoDateMillis(value: String): Long {
    if (value.isEmpty()) return 0L
    value.toLongOrNull()?.let { return parseDateMillis(it) }
    val patterns = listOf(
      "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
      "yyyy-MM-dd HH:mm:ss",
      "yyyy-MM-dd",
    )
    for (pattern in patterns) {
      val parsed = runCatching {
        SimpleDateFormat(pattern, Locale.US).apply {
          isLenient = false
          if (pattern.endsWith("'Z'")) timeZone = TimeZone.getTimeZone("UTC")
        }.parse(value)?.time
      }.getOrNull()
      if (parsed != null) return parsed
    }
    return 0L
  }

  // Cache local simples com campos prefixados pelo tamanho, para funcionar
  // offline sem depender de serialização de plataforma nos testes.
  fun encodeCache(notices: List<SystemNotice>): String {
    val builder = StringBuilder()
    notices.take(MAX_NOTICES).forEach { notice ->
      appendField(builder, notice.id)
      appendField(builder, notice.title)
      appendField(builder, notice.message)
      appendField(builder, notice.dateMillis.toString())
    }
    return builder.toString()
  }

  fun decodeCache(raw: String?): List<SystemNotice> {
    if (raw.isNullOrEmpty()) return emptyList()
    val fields = mutableListOf<String>()
    var index = 0
    while (index < raw.length) {
      val separator = raw.indexOf(':', index)
      if (separator < 0) return emptyList()
      val length = raw.substring(index, separator).toIntOrNull() ?: return emptyList()
      val start = separator + 1
      val end = start + length
      if (length < 0 || end > raw.length) return emptyList()
      fields += raw.substring(start, end)
      index = end
    }
    if (fields.size % 4 != 0) return emptyList()
    return fields.chunked(4).mapNotNull { (id, title, message, date) ->
      val dateMillis = date.toLongOrNull() ?: return@mapNotNull null
      if (id.isBlank() || title.isBlank() || message.isBlank()) {
        null
      } else {
        SystemNotice(id = id, title = title, message = message, dateMillis = dateMillis)
      }
    }.sortedWith(compareByDescending<SystemNotice> { it.dateMillis }.thenBy { it.id })
      .take(MAX_NOTICES)
  }

  private fun appendField(builder: StringBuilder, value: String) {
    builder.append(value.length).append(':').append(value)
  }
}
