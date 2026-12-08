package com.example.core.notifications

import com.example.core.model.DefaultMonitoredApps
import com.example.core.model.PendingNotification
import com.example.core.security.InputSanitizer
import com.example.core.util.CurrencyFormatter
import java.security.MessageDigest

/**
 * Motor puro e testavel de interpretacao de notificacoes bancarias brasileiras
 * (Caixa, Caixa Tem, InfinitePay, Nubank, Inter, Itau, Bradesco, Santander, PicPay, Mercado Pago).
 */
object BankNotificationParser {

  // Extrai valores monetarios como "R$ 150,00", "R$1.234,56" ou "BRL 89,90"
  private val brlAmountRegex = Regex(
    """(?:R\$|BRL)\s*([\d]{1,3}(?:\.[\d]{3})*(?:,\d{2})|\d+(?:,\d{2})?)""",
    RegexOption.IGNORE_CASE,
  )

  private val ignoredKeywords = listOf(
    "código de verificação",
    "codigo de verificacao",
    "token",
    "senha",
    "oferta",
    "empréstimo pré-aprovado",
    "emprestimo pre-aprovado",
    "cashback disponível",
    "convide amigos",
    "atualize seu app",
  )

  private val transactionKeywords = listOf(
    "compra",
    "pagamento",
    "pagou",
    "pix",
    "débito",
    "debito",
    "crédito",
    "credito",
    "transferência",
    "transferencia",
    "boleto",
    "fatura",
    "venda",
    "aprovada",
    "aprovado",
    "cobrança",
    "cobranca",
    "saque",
    "recarga",
    "débito automático",
    "debito automatico",
  )

  fun parse(
    packageName: String,
    rawTitle: String?,
    rawText: String?,
    rawBigText: String?,
    receivedAtMillis: Long,
    monitoredPackages: Set<String>,
  ): PendingNotification? {
    if (packageName !in monitoredPackages) return null

    val title = InputSanitizer.sanitizeTitle(rawTitle.orEmpty())
    val bodySource = if (!rawBigText.isNullOrBlank()) rawBigText else rawText.orEmpty()
    val body = InputSanitizer.sanitizeNotificationSnippet(bodySource)
    val combined = "$title $body".trim()
    if (combined.isBlank()) return null

    val lower = combined.lowercase()
    if (ignoredKeywords.any { lower.contains(it) }) return null

    val match = brlAmountRegex.find(combined) ?: return null
    val amountCents = CurrencyFormatter.parseBrlInputToCents(match.groupValues[1]) ?: return null

    // Garante que existe contexto transacional ou valor explicito com R$
    val hasKeyword = transactionKeywords.any { lower.contains(it) }
    val hasCurrencyPrefix = combined.contains("R$", ignoreCase = true)
    if (!hasKeyword && !hasCurrencyPrefix) return null

    val appName = DefaultMonitoredApps.displayNameFor(packageName)
    val suggestedCategoryId = suggestCategoryId(lower)
    val cleanTitle = buildReadableTitle(title, body, appName)
    val timeBucket = receivedAtMillis / 60_000L // janela de 1 minuto contra re-posts do Android
    val dedupKey = sha256("$packageName|$amountCents|$cleanTitle|$timeBucket")

    return PendingNotification(
      packageName = packageName,
      appDisplayName = appName,
      title = cleanTitle,
      snippet = body.ifBlank { title },
      detectedAmountCents = amountCents,
      suggestedCategoryId = suggestedCategoryId,
      receivedAtMillis = receivedAtMillis,
      dedupKey = dedupKey,
    )
  }

  private fun buildReadableTitle(title: String, body: String, appName: String): String {
    val merchantMatch = Regex("""(?:em|para|no|na)\s+([A-ZÀ-Úa-zà-ú0-9][A-ZÀ-Úa-zà-ú0-9\s.&-]{2,32})""")
      .find(body)
      ?.groupValues
      ?.getOrNull(1)
      ?.trim()
      ?.trimEnd('.', ',', ';')

    return when {
      !merchantMatch.isNullOrBlank() -> InputSanitizer.sanitizeTitle(merchantMatch)
      title.isNotBlank() && !title.equals(appName, ignoreCase = true) -> title
      else -> "Lançamento $appName"
    }
  }

  fun suggestCategoryId(lowerText: String): Long = when {
    listOf("ifood", "restaurante", "padaria", "mercado", "supermercado", "café", "cafe", "lanche", "burger", "pizza")
      .any { lowerText.contains(it) } -> 1L // Alimentacao
    listOf("aluguel", "condomínio", "condominio", "energia", "luz", "água", "agua", "internet", "gás", "gas")
      .any { lowerText.contains(it) } -> 2L // Moradia
    listOf("uber", "99", "posto", "combustível", "combustivel", "estacionamento", "pedágio", "passagem", "metrô")
      .any { lowerText.contains(it) } -> 3L // Transporte
    listOf("farmácia", "farmacia", "drogaria", "clínica", "clinica", "hospital", "consulta", "exame")
      .any { lowerText.contains(it) } -> 4L // Saude
    listOf("cinema", "teatro", "show", "bar", "viagem", "ingresso", "lazer", "hotel")
      .any { lowerText.contains(it) } -> 5L // Lazer
    listOf("netflix", "spotify", "amazon", "prime", "disney", "youtube", "icloud", "assinatura", "mensalidade")
      .any { lowerText.contains(it) } -> 6L // Assinaturas
    listOf("boleto", "fatura", "tributo", "darf", "iptu", "ipva", "conta de", "infinitepay")
      .any { lowerText.contains(it) } -> 7L // Contas e Boletos
    else -> 8L // Outros
  }

  private fun sha256(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }
}
