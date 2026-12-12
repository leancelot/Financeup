package com.leancelot.financeup.core.notifications

import com.leancelot.financeup.core.model.PendingNotification

/** Motivo resumido de uma notificação não virar item de aprovação. */
enum class NotificationDiscardReason(val label: String) {
  NOT_MONITORED("pacote não monitorado"),
  IGNORED_KEYWORD("palavra ignorada (ex.: código/oferta)"),
  NO_AMOUNT("sem valor reconhecido"),
  NO_TEXT("formato sem texto"),
  GROUP_SUMMARY("resumo de grupo"),
}

data class NotificationParseOutcome(
  val pending: PendingNotification?,
  val discardReason: NotificationDiscardReason?,
)

/**
 * Extração pura do texto de uma notificação a partir de todos os campos
 * que os bancos usam: título/texto/big text e, como reserva, sub-texto,
 * info-texto, linhas (InboxStyle) e mensagens (MessagingStyle).
 */
object NotificationTextExtractor {

  data class Extracted(val title: String?, val body: String?)

  fun extract(
    title: String?,
    text: String?,
    bigText: String?,
    subText: String? = null,
    infoText: String? = null,
    textLines: List<String?> = emptyList(),
    messages: List<String?> = emptyList(),
  ): Extracted {
    val linesBody = textLines.cleanJoined()
    val messagesBody = messages.cleanJoined()
    // Corpo mais completo primeiro; os demais entram como complemento
    // quando o principal não traz valor (ex.: valor só no sub-texto).
    val primary = listOf(bigText, text, linesBody, messagesBody)
      .firstOrNull { !it.isNullOrBlank() }
    val complements = listOf(subText, infoText, linesBody, messagesBody, text, bigText)
      .mapNotNull { it?.trim()?.takeIf(String::isNotBlank) }
      .filter { it != primary?.trim() }
      .distinct()
    val body = listOfNotNull(primary?.trim()?.takeIf(String::isNotBlank)) + complements
    return Extracted(
      title = title?.trim()?.takeIf(String::isNotBlank),
      body = body.joinToString(" ").takeIf(String::isNotBlank),
    )
  }

  private fun List<String?>.cleanJoined(): String? =
    mapNotNull { it?.trim()?.takeIf(String::isNotBlank) }
      .distinct()
      .joinToString(" ")
      .takeIf(String::isNotBlank)
}
