package com.leancelot.financeup.core.notifications

import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.DefaultMonitoredApps
import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.security.InputSanitizer
import com.leancelot.financeup.core.util.CurrencyFormatter
import java.security.MessageDigest
import java.util.Locale

/**
 * Motor deterministico e testavel de interpretacao de notificacoes bancarias brasileiras
 * (Caixa, Caixa Tem, InfinitePay, Nubank, Inter, Itau, Bradesco, Santander, PicPay, Mercado Pago,
 * Google Wallet).
 */
object BankNotificationParser {

  // Extrai valores monetarios como "R$ 150,00", "R$1.234,56", "BRL 89,90" ou "valor de 89,90"
  private val brlAmountRegex = Regex(
    """(?:(?:R\$|BRL)\s*|valor\s+de\s+(?:R\$\s*)?)([\d]{1,3}(?:\.[\d]{3})*(?:,\d{2})|\d+(?:,\d{2})?)""",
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
    "limite pré-aprovado",
    "limite pre-aprovado",
  )

  private val incomeKeywords = listOf(
    "pix recebido",
    "você recebeu",
    "voce recebeu",
    "transferência recebida",
    "transferencia recebida",
    "ted recebida",
    "doc recebido",
    "venda aprovada",
    "recebimento",
    "depósito",
    "deposito",
    "pagamento recebido",
    "reembolso",
    "estorno",
    "salário",
    "salario",
    "rendimento",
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
    "recebeu",
    "recebido",
    "recebimento",
    "depósito",
    "deposito",
    "débito automático",
    "debito automatico",
  )

  // Frases estruturais que nao sao nome de estabelecimento
  private val noiseLocations = setOf(
    "cartão",
    "cartao",
    "seu cartão",
    "seu cartao",
    "cartão de crédito",
    "cartao de credito",
    "cartão de débito",
    "cartao de debito",
    "débito",
    "debito",
    "crédito",
    "credito",
    "valor",
    "valor total",
    "conta",
    "sua conta",
    "fatura",
    "pix",
    "sua fatura",
    "app",
    "aplicativo",
  )

  private val trailingNoiseRegex = Regex(
    """\s+(?:via\s+pix|pelo\s+pix|com\s+pix|no\s+pix|na\s+(?:sua\s+)?conta|em\s+(?:sua\s+)?conta|no\s+valor(?:\s+de)?|no\s+cr[eé]dito|no\s+d[eé]bito|no\s+cart[aã]o|cart[aã]o\s+final\s*\d{4}|final\s+\d{4}|[àa]s\s+\d{1,2}[:h]\d{2}|em\s+\d{1,2}x|com\s+sucesso|aprovad[ao]|realizada?).*$""",
    RegexOption.IGNORE_CASE,
  )

  private val merchantStartRegex = Regex(
    """(?:^|\s)(?:em|na|no|para|estabelecimento:?)\s+([A-ZÀ-Úa-zà-ú0-9*][A-ZÀ-Úa-zà-ú0-9\s.*&/'-]{2,48})""",
    RegexOption.IGNORE_CASE,
  )

  private val incomingSenderRegex = Regex(
    """(?:recebido\s+de|pix\s+de|transfer[êe]ncia\s+de|enviado\s+por|pagador:?)\s+([A-ZÀ-Úa-zà-ú][A-ZÀ-Úa-zà-ú\s.&'-]{2,42})""",
    RegexOption.IGNORE_CASE,
  )

  private val corporateSuffixRegex = Regex(
    """\b(?:ltda\.?|s\.?a\.?|me|epp|eireli)\b\.?$""",
    RegexOption.IGNORE_CASE,
  )

  private val lowercasePtWords = setOf("de", "da", "do", "dos", "das", "e", "em", "na", "no")

  fun detectTransactionType(lowerText: String): TransactionType {
    return if (incomeKeywords.any { lowerText.contains(it) }) {
      TransactionType.INCOME
    } else {
      TransactionType.EXPENSE
    }
  }

  fun parse(
    packageName: String,
    rawTitle: String?,
    rawText: String?,
    rawBigText: String?,
    receivedAtMillis: Long,
    monitoredPackages: Set<String>,
  ): PendingNotification? = parseWithOutcome(
    packageName = packageName,
    rawTitle = rawTitle,
    rawText = rawText,
    rawBigText = rawBigText,
    receivedAtMillis = receivedAtMillis,
    monitoredPackages = monitoredPackages,
  ).pending

  /** Como [parse], mas expõe o motivo do descarte para o diagnóstico. */
  fun parseWithOutcome(
    packageName: String,
    rawTitle: String?,
    rawText: String?,
    rawBigText: String?,
    receivedAtMillis: Long,
    monitoredPackages: Set<String>,
  ): NotificationParseOutcome {
    if (packageName !in monitoredPackages) {
      return NotificationParseOutcome(null, NotificationDiscardReason.NOT_MONITORED)
    }

    val title = InputSanitizer.sanitizeTitle(rawTitle.orEmpty())
    val bodySource = if (!rawBigText.isNullOrBlank()) rawBigText else rawText.orEmpty()
    val body = InputSanitizer.sanitizeNotificationSnippet(bodySource)
    val combined = "$title $body".trim()
    if (combined.isBlank()) {
      return NotificationParseOutcome(null, NotificationDiscardReason.NO_TEXT)
    }

    val lower = combined.lowercase(Locale("pt", "BR"))
    if (ignoredKeywords.any { lower.contains(it) }) {
      return NotificationParseOutcome(null, NotificationDiscardReason.IGNORED_KEYWORD)
    }

    val match = brlAmountRegex.find(combined)
      ?: return NotificationParseOutcome(null, NotificationDiscardReason.NO_AMOUNT)
    val amountCents = CurrencyFormatter.parseBrlInputToCents(match.groupValues[1])
      ?: return NotificationParseOutcome(null, NotificationDiscardReason.NO_AMOUNT)

    // Garante contexto transacional ou simbolo R$
    val hasKeyword = transactionKeywords.any { lower.contains(it) }
    val hasCurrencyPrefix = combined.contains("R$", ignoreCase = true)
    if (!hasKeyword && !hasCurrencyPrefix) {
      return NotificationParseOutcome(null, NotificationDiscardReason.NO_AMOUNT)
    }

    val appName = DefaultMonitoredApps.displayNameFor(packageName)
    val detectedType = detectTransactionType(lower)
    val cleanTitle = buildReadableTitle(title, body, appName, detectedType)
    val suggestedCategoryId = suggestCategoryId(
      lowerText = "${cleanTitle.lowercase(Locale("pt", "BR"))} $lower",
      detectedType = detectedType,
    )
    val timeBucket = receivedAtMillis / 60_000L // janela de 1 minuto contra re-posts do Android
    val dedupKey = sha256("$packageName|$amountCents|${detectedType.name}|$cleanTitle|$timeBucket")

    return NotificationParseOutcome(
      pending = PendingNotification(
        packageName = packageName,
        appDisplayName = appName,
        title = cleanTitle,
        snippet = body.ifBlank { title },
        detectedAmountCents = amountCents,
        detectedType = detectedType,
        suggestedCategoryId = suggestedCategoryId,
        receivedAtMillis = receivedAtMillis,
        dedupKey = dedupKey,
      ),
      discardReason = null,
    )
  }

  internal fun buildReadableTitle(
    title: String,
    body: String,
    appName: String,
    detectedType: TransactionType = TransactionType.EXPENSE,
  ): String {
    val sanitizedBodyForSearch = body
      .replace(Regex("""(?:no|na|em)\s+(?:seu\s+)?cart[aã]o(?:\s+de\s+(?:cr[eé]dito|d[eé]bito))?(?:\s+final\s*\d{4})?""", RegexOption.IGNORE_CASE), " ")
      .replace(Regex("""(?:na|em)\s+(?:sua\s+)?conta(?:\s+corrente|\s+poupan[cç]a)?\b""", RegexOption.IGNORE_CASE), " ")
      .replace(Regex("""(?:no|em)\s+(?:d[eé]bito|cr[eé]dito)\b""", RegexOption.IGNORE_CASE), " ")
      .replace(Regex("""no\s+valor(?:\s+total)?\s+de\s+(?:R\$\s*)?[\d.,]+""", RegexOption.IGNORE_CASE), " ")
      .replace(Regex("""\b(?:R\$|BRL)\s*[\d.,]+""", RegexOption.IGNORE_CASE), " ")

    if (detectedType == TransactionType.INCOME) {
      val sender = incomingSenderRegex.find(sanitizedBodyForSearch)
        ?.groupValues
        ?.getOrNull(1)
        ?.let(::cleanMerchantName)
      if (!sender.isNullOrBlank() && !isNoiseLocation(sender)) {
        return InputSanitizer.sanitizeTitle(sender)
      }
    }

    val candidates = merchantStartRegex.findAll(sanitizedBodyForSearch)
      .mapNotNull { it.groupValues.getOrNull(1) }
      .map(::cleanMerchantName)
      .filter { it.length >= 2 && !isNoiseLocation(it) }
      .toList()

    if (candidates.isNotEmpty()) {
      return InputSanitizer.sanitizeTitle(candidates.last())
    }

    // Verifica se o titulo ja traz um estabelecimento util (ex.: "Nubank • Padaria Real")
    val cleanedTitle = title
      .replace(appName, "", ignoreCase = true)
      .trim(' ', '•', '-', ':', '|')
    if (cleanedTitle.isNotBlank() && !isGenericActionTitle(cleanedTitle)) {
      return InputSanitizer.sanitizeTitle(cleanMerchantName(cleanedTitle))
    }

    return when {
      title.isNotBlank() && !title.equals(appName, ignoreCase = true) -> title
      else -> "Lançamento $appName"
    }
  }

  fun cleanMerchantName(raw: String): String {
    var name = raw
      .replace(trailingNoiseRegex, "")
      .trim(' ', '.', ',', ';', ':', '-', '/', '*')

    // Normaliza prefixos de adquirentes e aplicativos brasileiros
    val lower = name.lowercase(Locale("pt", "BR"))
    name = when {
      lower.startsWith("ifd*") -> "iFood - ${name.drop(4).trim()}"
      lower.startsWith("uber *eats") || lower.startsWith("ubereats") -> "Uber Eats"
      lower.startsWith("uber *trip") || lower.startsWith("uber*") -> "Uber"
      lower.startsWith("99*") || lower.startsWith("99app*") -> "99"
      lower.startsWith("pag*") -> name.drop(4).trim()
      lower.startsWith("mp *") || lower.startsWith("mp*") -> name.substringAfter('*').trim()
      lower.startsWith("mercadopago*") -> name.substringAfter('*').trim()
      else -> name
    }

    name = name
      .replace(corporateSuffixRegex, "")
      .replace(Regex("""\s+"""), " ")
      .trim(' ', '.', ',', ';', '-', '/')

    if (name.isBlank()) return ""

    // Converte ALL CAPS para Title Case elegante em portugues
    val letters = name.filter { it.isLetter() }
    val mostlyUppercase = letters.isNotEmpty() && letters.count { it.isUpperCase() } >= (letters.length * 0.8f)
    return if (mostlyUppercase) {
      toPortugueseTitleCase(name)
    } else {
      name.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("pt", "BR")) else it.toString() }
    }
  }

  private fun toPortugueseTitleCase(input: String): String {
    val locale = Locale("pt", "BR")
    val words = input.lowercase(locale).split(" ").filter { it.isNotBlank() }
    return words.mapIndexed { idx, word ->
      if (idx > 0 && word in lowercasePtWords) {
        word
      } else {
        word.replaceFirstChar { ch ->
          if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
      }
    }.joinToString(" ")
  }

  private fun isNoiseLocation(candidate: String): Boolean {
    val lower = candidate.lowercase(Locale("pt", "BR")).trim()
    return lower in noiseLocations ||
      lower.startsWith("r$") ||
      lower.all { it.isDigit() || it == '.' || it == ',' }
  }

  private fun isGenericActionTitle(title: String): Boolean {
    val lower = title.lowercase(Locale("pt", "BR"))
    return lower in setOf(
      "compra",
      "compra aprovada",
      "pix enviado",
      "pix recebido",
      "venda aprovada",
      "transferência",
      "transferencia",
      "pagamento",
      "pagamento aprovado",
      "notificação",
      "alerta",
    )
  }

  fun suggestCategoryId(
    lowerText: String,
    detectedType: TransactionType = TransactionType.EXPENSE,
    categories: List<Category> = emptyList(),
  ): Long {
    if (detectedType == TransactionType.INCOME) {
      return categories.firstOrNull { it.name.equals("Receitas", ignoreCase = true) }?.id ?: 9L
    }

    // Tenta correspondencia direta com categorias personalizadas do usuario primeiro
    if (categories.isNotEmpty()) {
      categories.firstOrNull { cat ->
        !cat.name.equals("Outros", ignoreCase = true) &&
          !cat.name.equals("Receitas", ignoreCase = true) &&
          lowerText.contains(cat.name.lowercase(Locale("pt", "BR")))
      }?.let { return it.id }
    }

    return when {
      listOf(
        "ifood", "ifd*", "rappi", "restaurante", "padaria", "mercado", "supermercado",
        "atacadão", "atacadao", "assai", "assaí", "carrefour", "pão de açúcar", "pao de acucar",
        "hortifruti", "açougue", "acougue", "café", "cafe", "cafeteria", "lanche", "lanchonete",
        "burger", "hamburguer", "pizza", "pizzaria", "sorveteria", "ubereats", "uber eats",
        "mcdonald", "starbucks",
      ).any { lowerText.contains(it) } -> 1L // Alimentacao

      listOf(
        "aluguel", "condomínio", "condominio", "energia", "luz", "enel", "cemig", "copel",
        "cpfl", "equatorial", "água", "agua", "sabesp", "sanepar", "cedae", "internet",
        "vivo fibra", "gás", "gas", "ultragaz",
      ).any { lowerText.contains(it) } -> 2L // Moradia

      listOf(
        "uber", "99", "indrive", "posto", "combustível", "combustivel", "gasolina", "etanol",
        "shell", "ipiranga", "petrobras", "estacionamento", "estapar", "sem parar", "semparar",
        "pedágio", "pedagio", "passagem", "metrô", "metro", "cptm", "bilhete único", "bilhete unico",
      ).any { lowerText.contains(it) } -> 3L // Transporte

      listOf(
        "farmácia", "farmacia", "drogaria", "droga raia", "drogasil", "pague menos", "panvel",
        "clínica", "clinica", "hospital", "consulta", "exame", "laboratório", "laboratorio",
        "unimed", "odonto", "dentista", "médico", "medico",
      ).any { lowerText.contains(it) } -> 4L // Saude

      listOf(
        "cinema", "cinemark", "kinoplex", "teatro", "show", "balada", "viagem", "ingresso",
        "sympla", "lazer", "hotel", "airbnb", "booking", "steam", "playstation", "xbox",
      ).any { lowerText.contains(it) } -> 5L // Lazer

      listOf(
        "netflix", "spotify", "amazon", "prime", "disney", "globoplay", "icloud", "google one",
        "youtube", "deezer", "chatgpt", "assinatura", "mensalidade", "smartfit", "smart fit",
        "academia", "wellhub",
      ).any { lowerText.contains(it) } -> 6L // Assinaturas

      listOf(
        "boleto", "fatura", "tributo", "darf", "iptu", "ipva", "conta de", "infinitepay",
        "recarga", "seguro",
      ).any { lowerText.contains(it) } -> 7L // Contas e Boletos

      else -> 8L // Outros
    }
  }

  private fun sha256(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }
}
