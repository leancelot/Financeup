package com.leancelot.financeup.core.security

/**
 * Sanitizador defensivo para entradas de usuario e textos vindos de notificacoes externas.
 */
object InputSanitizer {
  private const val MAX_TITLE_LENGTH = 80
  private const val MAX_NOTES_LENGTH = 500
  private const val MAX_NOTIFICATION_SNIPPET = 180
  private val controlCharsRegex = Regex("[\\p{Cntrl}&&[^\\n\\t]]")

  fun sanitizeTitle(raw: String): String {
    return raw
      .replace(controlCharsRegex, " ")
      .replace(Regex("\\s+"), " ")
      .trim()
      .take(MAX_TITLE_LENGTH)
  }

  fun sanitizeNotes(raw: String): String {
    return raw
      .replace(controlCharsRegex, " ")
      .trim()
      .take(MAX_NOTES_LENGTH)
  }

  fun sanitizeNotificationSnippet(raw: String): String {
    return raw
      .replace(controlCharsRegex, " ")
      .replace(Regex("\\s+"), " ")
      .trim()
      .take(MAX_NOTIFICATION_SNIPPET)
  }
}
