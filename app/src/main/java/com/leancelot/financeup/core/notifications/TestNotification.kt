package com.leancelot.financeup.core.notifications

/**
 * Texto bancário de exemplo do teste de notificação dos ajustes.
 *
 * Usa o formato de compra no cartão já coberto pelos testes do
 * [BankNotificationParser], com um sufixo único por toque para o item de
 * teste não cair na deduplicação de 1 minuto ao gerar vários testes.
 */
object TestNotification {
  const val SAMPLE_PACKAGE = "com.nu.production"
  const val SAMPLE_TITLE = "Nubank"
  const val SAMPLE_AMOUNT_CENTS = 1234L
  const val SYSTEM_TITLE = "FinanceUp — teste"
  const val SYSTEM_TEXT = "Compra aprovada de R$ 12,34 no cartão (teste)"

  fun sampleText(uniqueSuffix: String): String {
    val suffix = uniqueSuffix.filter { it.isDigit() }.takeLast(6)
    val merchant = if (suffix.isBlank()) "TESTE FINANCEUP" else "TESTE FINANCEUP $suffix"
    return "Compra no cartão de crédito de R$ 12,34 em $merchant"
  }
}
