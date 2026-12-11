package com.leancelot.financeup.core.agent

import java.text.Normalizer
import java.util.Calendar
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Parser determinístico de comandos em pt-BR, sem modelo.
 *
 * É o interpretador principal do agente: transforma texto livre em uma
 * [AgentAction] da lista fechada, tudo no aparelho. Entende gírias
 * ("torrei", "pingou", "caiu"), tolera erro de digitação nas palavras-chave
 * e categorias ("mercaod", "qanto gastei"), datas relativas ("ontem",
 * "sexta passada", "dia 5"), períodos ("mês passado", "em novembro") e
 * follow-ups usando o [AgentContext] da conversa ("e no mês passado?").
 *
 * Regras de valor do design:
 * - número puro = reais inteiros ("50" = R$ 50,00);
 * - "5 mil" = R$ 5.000,00 ("1,5 mil" = R$ 1.500,00);
 * - vírgula é decimal ("89,90"), ponto de milhar ("1.200" = R$ 1.200,00);
 * - sem valor claro em comando de escrita, devolve [AgentAction.MissingAmount]
 *   para o chat perguntar — nunca inventa valor. A confirmação no chat
 *   continua obrigatória mesmo com typo/gíria.
 */
object DeterministicParser {

  private val expenseVerbs = listOf(
    "gastei", "gastou", "paguei", "comprei", "saiu", "torrei",
  )
  private val incomeVerbs = listOf(
    "recebi", "entrou", "ganhei", "caiu", "pingou", "faturei", "vendi",
  )

  /** Palavra-chave (sem acento) -> categoria padrão sugerida. */
  private val categoryKeywords: List<Pair<String, String>> = listOf(
    "supermercado" to "Alimentação",
    "mercado" to "Alimentação",
    "restaurante" to "Alimentação",
    "lanche" to "Alimentação",
    "padaria" to "Alimentação",
    "ifood" to "Alimentação",
    "pizza" to "Alimentação",
    "aluguel" to "Moradia",
    "condominio" to "Moradia",
    "uber" to "Transporte",
    "onibus" to "Transporte",
    "gasolina" to "Transporte",
    "combustivel" to "Transporte",
    "estacionamento" to "Transporte",
    "farmacia" to "Saúde",
    "remedio" to "Saúde",
    "medico" to "Saúde",
    "dentista" to "Saúde",
    "cinema" to "Lazer",
    "show" to "Lazer",
    "viagem" to "Lazer",
    "jogo" to "Lazer",
    "netflix" to "Assinaturas",
    "spotify" to "Assinaturas",
    "assinatura" to "Assinaturas",
    "boleto" to "Contas e Boletos",
    "fatura" to "Contas e Boletos",
    "conta de luz" to "Contas e Boletos",
    "conta de agua" to "Contas e Boletos",
    "salario" to "Receitas",
    "freela" to "Receitas",
    "pix" to "Receitas",
  )

  private val defaultCategoryNames = listOf(
    "Alimentação", "Moradia", "Transporte", "Saúde", "Lazer",
    "Assinaturas", "Contas e Boletos", "Outros", "Receitas",
  )

  private val monthNames = listOf(
    "janeiro", "fevereiro", "marco", "abril", "maio", "junho",
    "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
  )

  /** Dia da semana (Calendar) por nome normalizado. */
  private val weekdayNames = mapOf(
    "domingo" to Calendar.SUNDAY,
    "segunda" to Calendar.MONDAY,
    "terca" to Calendar.TUESDAY,
    "quarta" to Calendar.WEDNESDAY,
    "quinta" to Calendar.THURSDAY,
    "sexta" to Calendar.FRIDAY,
    "sabado" to Calendar.SATURDAY,
  )

  /**
   * Interpreta [rawText]. [categoryNames] são as categorias reais do
   * usuário (do Room); a ação devolve sempre um nome dessa lista quando
   * ela não está vazia. [context] traz a última consulta da conversa para
   * follow-ups. [todayMillis] é injetável para testes de data/período.
   */
  fun parse(
    rawText: String,
    categoryNames: List<String>,
    context: AgentContext = AgentContext(),
    todayMillis: Long = System.currentTimeMillis(),
  ): AgentAction {
    val text = normalize(rawText)
    if (text.isBlank()) return AgentAction.Unknown
    val categories = categoryNames.ifEmpty { defaultCategoryNames }
    val tokens = tokensOf(text)

    // Follow-ups curtos reusam a última consulta: "e no mês passado?",
    // "e em lazer?", "e esse mês?".
    followUpAction(text, tokens, categories, context, todayMillis)?.let { return it }

    // Consultas primeiro: pergunta nunca vira lançamento.
    if (fuzzyContains(tokens, "meta") || fuzzyContains(tokens, "metas")) {
      return AgentAction.ShowGoals
    }
    if (
      fuzzyContains(tokens, "orcamento") || fuzzyContains(tokens, "estourei") ||
      fuzzyContains(tokens, "alerta") || fuzzyContains(tokens, "alertas")
    ) {
      return AgentAction.ShowBudgetAlerts
    }
    if (
      fuzzyContains(tokens, "historico") ||
      text.contains("ultimos lancamentos") ||
      text.contains("ultimas compras") ||
      text.contains("lancamentos recentes")
    ) {
      return AgentAction.ShowHistory
    }
    if (
      text == "ajuda" || text.contains("o que voce faz") ||
      text.contains("o que voce sabe") || text == "oi" || text == "ola"
    ) {
      return AgentAction.Help
    }

    val period = extractPeriod(text, tokens, todayMillis)
    val isQuestion = fuzzyContains(tokens, "quanto") || tokens.contains("qual") ||
      text.contains("como estou") || fuzzyContains(tokens, "resumo")
    if (isQuestion) {
      val category = detectCategory(text, tokens, categories)
      val mentionsSpending = fuzzyContains(tokens, "gastei") ||
        fuzzyContains(tokens, "gasto") || fuzzyContains(tokens, "gastou")
      val mentionsIncome = fuzzyContains(tokens, "recebi") ||
        fuzzyContains(tokens, "ganhei") || fuzzyContains(tokens, "entrou")
      // "quanto recebi/ganhei esse mês?" é consulta, não lançamento:
      // ShowBalance já responde gasto, receitas e saldo do mês.
      if (mentionsIncome && !mentionsSpending) {
        return AgentAction.ShowBalance(period)
      }
      if (category != null && (mentionsSpending || fuzzyContains(tokens, "quanto"))) {
        return AgentAction.ShowCategorySpending(category, period)
      }
      if (
        mentionsSpending || fuzzyContains(tokens, "saldo") ||
        text.contains("como estou") || fuzzyContains(tokens, "resumo")
      ) {
        return AgentAction.ShowBalance(period)
      }
    }
    if (fuzzyContains(tokens, "saldo")) return AgentAction.ShowBalance(period)

    // Escrita: data relativa sai do texto antes de extrair o valor
    // (senão "dia 5 gastei 50" leria 5 como valor).
    val (dateMillis, cleanedText) = extractRelativeDate(text, todayMillis)
    val cleanedTokens = tokensOf(cleanedText)

    // O verbo que aparece primeiro decide despesa ou receita.
    val expenseAt = verbPosition(cleanedText, cleanedTokens, expenseVerbs, "despesa de")
    val incomeAt = verbPosition(cleanedText, cleanedTokens, incomeVerbs, "receita de")
    val isIncome = when {
      expenseAt < 0 && incomeAt < 0 -> return AgentAction.Unknown
      incomeAt < 0 -> false
      expenseAt < 0 -> true
      else -> incomeAt < expenseAt
    }

    val amountCents = extractAmountCents(cleanedText)
      ?: return AgentAction.MissingAmount(isIncome = isIncome)

    val category = detectCategory(cleanedText, cleanedTokens, categories)
      ?: resolveCategory(if (isIncome) "Receitas" else "Outros", categories)
    val title = extractTitle(rawText)
      ?: keywordTitle(cleanedTokens)
      ?: category

    return if (isIncome) {
      AgentAction.AddIncome(amountCents, category, title, dateMillis)
    } else {
      AgentAction.AddExpense(amountCents, category, title, dateMillis)
    }
  }

  /**
   * Sugere uma categoria real do usuário a partir de texto livre
   * (nome explícito ou palavra-chave). Usado para mapear a categoria
   * sugerida pela reserva na nuvem; `null` se nada casar.
   */
  internal fun suggestCategory(text: String, categoryNames: List<String>): String? {
    val categories = categoryNames.ifEmpty { defaultCategoryNames }
    val normalized = normalize(text)
    return detectCategory(normalized, tokensOf(normalized), categories)
  }

  // ------------------------------------------------------------------
  // Follow-ups e períodos
  // ------------------------------------------------------------------

  private fun followUpAction(
    text: String,
    tokens: List<String>,
    categories: List<String>,
    context: AgentContext,
    todayMillis: Long,
  ): AgentAction? {
    if (tokens.size > 5) return null
    val startsWithE = tokens.firstOrNull() == "e"
    val hasAmount = tokens.any { token -> token.any { it.isDigit() } }
    val hasWriteVerb = verbPosition(text, tokens, expenseVerbs, "despesa de") >= 0 ||
      verbPosition(text, tokens, incomeVerbs, "receita de") >= 0
    if (hasAmount || hasWriteVerb) return null
    val isBareFollowUp = startsWithE ||
      (tokens.size <= 3 && !fuzzyContains(tokens, "quanto") &&
        !fuzzyContains(tokens, "gastei") && !fuzzyContains(tokens, "saldo"))
    if (!isBareFollowUp) return null
    val period = extractPeriod(text, tokens, todayMillis)
    val category = detectCategory(text, tokens, categories)
    val last = context.lastQuery

    // "e no mês passado?" / "e esse mês?" / "e em novembro?"
    if (period != null && category == null) {
      return when (last) {
        is AgentLastQuery.Category ->
          AgentAction.ShowCategorySpending(last.categoryName, period)
        else -> AgentAction.ShowBalance(period)
      }
    }
    // "e em lazer?" / "e alimentação?"
    if (category != null) {
      val effectivePeriod = period ?: when (last) {
        is AgentLastQuery.Category -> last.period
        is AgentLastQuery.Balance -> last.period
        null -> null
      }
      return AgentAction.ShowCategorySpending(category, effectivePeriod)
    }
    return null
  }

  /**
   * Período citado no texto: "mês passado", "esse mês", nome do mês
   * ("em novembro" = novembro mais recente). `null` se não citar.
   */
  internal fun extractPeriod(
    normalizedText: String,
    tokens: List<String>,
    todayMillis: Long,
  ): AgentPeriod? {
    val today = Calendar.getInstance().apply { timeInMillis = todayMillis }
    val currentYear = today.get(Calendar.YEAR)
    val currentMonth = today.get(Calendar.MONTH) + 1

    if (normalizedText.contains("mes passado")) {
      return shiftPeriod(currentYear, currentMonth, -1)
    }
    if (
      normalizedText.contains("esse mes") || normalizedText.contains("este mes") ||
      normalizedText.contains("mes atual")
    ) {
      return AgentPeriod(currentYear, currentMonth)
    }
    val monthIndex = monthNames.indexOfFirst { tokens.contains(it) }
    if (monthIndex >= 0) {
      val month = monthIndex + 1
      val year = if (month <= currentMonth) currentYear else currentYear - 1
      return AgentPeriod(year, month)
    }
    return null
  }

  private fun shiftPeriod(year: Int, month: Int, deltaMonths: Int): AgentPeriod {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, 1)
      add(Calendar.MONTH, deltaMonths)
    }
    return AgentPeriod(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
  }

  // ------------------------------------------------------------------
  // Datas relativas
  // ------------------------------------------------------------------

  /**
   * Extrai data relativa ("hoje", "ontem", "anteontem", "semana passada",
   * "sexta passada", "dia 5") e devolve a data (meio-dia local) junto do
   * texto sem a expressão de data. Sem data citada, devolve `null` (= hoje)
   * e o texto intacto.
   */
  internal fun extractRelativeDate(
    normalizedText: String,
    todayMillis: Long,
  ): Pair<Long?, String> {
    val today = Calendar.getInstance().apply { timeInMillis = todayMillis }

    fun daysAgo(days: Int): Long = (today.clone() as Calendar).apply {
      add(Calendar.DAY_OF_YEAR, -days)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun strip(phrase: String): String =
      normalizedText.replace(phrase, " ").replace(Regex("""\s+"""), " ").trim()

    when {
      normalizedText.contains("anteontem") ->
        return daysAgo(2) to strip("anteontem")
      normalizedText.contains("ontem") ->
        return daysAgo(1) to strip("ontem")
      normalizedText.contains("semana passada") ->
        return daysAgo(7) to strip("semana passada")
    }

    val weekday = Regex(
      """\b(domingo|segunda|terca|quarta|quinta|sexta|sabado)(?:-feira)?\s+(?:passada|passado)\b""",
    ).find(normalizedText)
    if (weekday != null) {
      val target = weekdayNames.getValue(weekday.groupValues[1])
      var diff = (today.get(Calendar.DAY_OF_WEEK) - target + 7) % 7
      if (diff == 0) diff = 7
      return daysAgo(diff) to strip(weekday.value)
    }

    val dayOfMonth = Regex("""\bdia\s+(\d{1,2})\b""").find(normalizedText)
    if (dayOfMonth != null) {
      val day = dayOfMonth.groupValues[1].toIntOrNull()
      if (day != null && day in 1..31) {
        val cal = (today.clone() as Calendar).apply {
          if (day > get(Calendar.DAY_OF_MONTH)) add(Calendar.MONTH, -1)
          set(Calendar.DAY_OF_MONTH, min(day, getActualMaximum(Calendar.DAY_OF_MONTH)))
          set(Calendar.HOUR_OF_DAY, 12)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis to strip(dayOfMonth.value)
      }
    }

    if (normalizedText.contains("hoje")) {
      return null to strip("hoje")
    }
    return null to normalizedText
  }

  // ------------------------------------------------------------------
  // Valor
  // ------------------------------------------------------------------

  /** Extrai o primeiro valor monetário do texto normalizado, em centavos. */
  internal fun extractAmountCents(normalizedText: String): Long? {
    val multiplier = Regex("""(\d+(?:[.,]\d+)?)\s*(milhoes|milhao|mil)\b""")
      .find(normalizedText)
    if (multiplier != null) {
      val base = multiplier.groupValues[1].replace(',', '.').toDoubleOrNull()
        ?: return null
      val factor = if (multiplier.groupValues[2] == "mil") 1_000.0 else 1_000_000.0
      val cents = (base * factor * 100).roundToLong()
      return cents.takeIf { it > 0L }
    }

    // Quantidade não é valor: "comprei 2 pizzas por 80 reais" vale 80,
    // "paguei 3 parcelas de 100" vale 100. Prefere o número após
    // "por"/"de", com "R$" antes ou "reais/conto" depois.
    val candidates = Regex("""\d[\d.,]*\d|\d""").findAll(normalizedText).toList()
    if (candidates.isEmpty()) return null
    fun score(match: MatchResult): Int {
      val before = normalizedText.substring(0, match.range.first).trimEnd()
      val after = normalizedText.substring(match.range.last + 1).trimStart()
      var points = 0
      if (before.endsWith("r$")) points += 2
      val wordBefore = before.substringAfterLast(' ')
      if (wordBefore == "por" || wordBefore == "de") points += 2
      val wordAfter = after.substringBefore(' ').trim(',', ';', ':')
      if (wordAfter in setOf("reais", "real", "conto", "contos")) points += 2
      return points
    }
    val token = candidates.maxByOrNull { score(it) }?.value ?: return null
    val value = parseNumberToken(token) ?: return null
    val cents = (value * 100).roundToLong()
    return cents.takeIf { it > 0L }
  }

  private fun parseNumberToken(token: String): Double? {
    val cleaned = token.trim('.', ',')
    if (cleaned.isEmpty()) return null
    val normalized = when {
      // Milhar com ponto: 1.200 / 1.234.567,89
      Regex("""\d{1,3}(\.\d{3})+(,\d{1,2})?""").matches(cleaned) ->
        cleaned.replace(".", "").replace(',', '.')
      // Decimal com vírgula: 89,90 / 1.234,56
      cleaned.contains(',') -> cleaned.replace(".", "").replace(',', '.')
      // Decimal com ponto ou inteiro: 89.90 / 50
      else -> cleaned
    }
    return normalized.toDoubleOrNull()
  }

  // ------------------------------------------------------------------
  // Categoria, título e verbos (com tolerância a typo)
  // ------------------------------------------------------------------

  private fun detectCategory(
    normalizedText: String,
    tokens: List<String>,
    categories: List<String>,
  ): String? {
    // Nome explícito da categoria (o mais longo primeiro, ex.: "Contas e Boletos"),
    // aceitando typo em nomes de uma palavra ("alimentasao").
    val explicit = categories
      .sortedByDescending { it.length }
      .firstOrNull { category ->
        val normalizedCategory = normalize(category)
        normalizedText.contains(normalizedCategory) ||
          (!normalizedCategory.contains(' ') && fuzzyContains(tokens, normalizedCategory))
      }
    if (explicit != null) return explicit

    val keyword = categoryKeywords.firstOrNull { (word, _) ->
      if (word.contains(' ')) {
        normalizedText.contains(word)
      } else {
        fuzzyContains(tokens, word)
      }
    } ?: return null
    return resolveCategory(keyword.second, categories)
  }

  /** Resolve um nome sugerido para a categoria real do usuário, se existir. */
  private fun resolveCategory(suggested: String, categories: List<String>): String =
    categories.firstOrNull { normalize(it) == normalize(suggested) }
      ?: categories.firstOrNull { normalize(it) == "outros" }
      ?: categories.first()

  /** Título pela palavra-chave detectada: "saiu uma grana do mercado, 120" -> "Mercado". */
  private fun keywordTitle(tokens: List<String>): String? {
    val keyword = categoryKeywords.firstOrNull { (word, _) ->
      !word.contains(' ') && fuzzyContains(tokens, word)
    }?.first ?: return null
    return keyword.replaceFirstChar { it.uppercase() }
  }

  /**
   * Título a partir do texto original (preserva acentos):
   * "gastei 50 no mercado" -> "Mercado";
   * "comprei um lanche de 25" -> "Lanche";
   * "entrou meu salário de 5 mil" -> "Salário".
   */
  private fun extractTitle(rawText: String): String? {
    val original = rawText.trim().trimEnd('.', '!', '?')
      .replace(
        Regex(
          """(?i)\b(hoje|ontem|anteontem|semana passada|""" +
            """(segunda|terça|quarta|quinta|sexta|sábado|domingo)(-feira)?\s+(passada|passado)|""" +
            """dia\s+\d{1,2})\b""",
        ),
        " ",
      )
      .replace(Regex("""\s+"""), " ")
      .trim()
      .trimEnd(',', ' ')

    // Objeto antes do valor: "comprei um lanche de 25", "entrou meu salário de 5 mil"
    val beforeAmount = Regex(
      """(?i)\b(?:comprei|paguei|gastei|recebi|entrou|ganhei|torrei|pingou|caiu|saiu|vendi)\s+(?:um|uma|o|a|meu|minha)?\s*([\p{L}][\p{L}\s]{1,30}?)\s+(?:de|por)\s+(?:r\$\s*)?\d""",
    ).find(original)?.groupValues?.get(1)

    // Lugar/origem depois do valor: "gastei 50 no mercado", "recebi 2000 de salário"
    val afterAmount = Regex(
      """(?i)\d[\d.,]*\s*(?:mil|milhões|milhão|reais|conto|contos)?\s+(?:no|na|em|de|do|da|com)\s+(?:o|a|um|uma)?\s*([\p{L}][\p{L}\s]{0,30})$""",
    ).find(original)?.groupValues?.get(1)

    val candidate = (afterAmount ?: beforeAmount)
      ?.trim()
      ?.trimEnd(',', ' ')
      ?.takeIf { it.isNotBlank() && normalize(it) !in setOf("reais", "real", "conto", "contos") }
      ?: return null

    return candidate.replaceFirstChar { it.uppercase() }.take(40)
  }

  /**
   * Posição (índice de token) do primeiro verbo da lista, aceitando typo
   * em verbos longos. Verbos curtos confusíveis ("saiu"/"caiu") só exatos.
   * [phrase] ("despesa de") casa como texto e vira posição aproximada.
   */
  private fun verbPosition(
    text: String,
    tokens: List<String>,
    verbs: List<String>,
    phrase: String,
  ): Int {
    var best = -1
    tokens.forEachIndexed { index, token ->
      if (best >= 0) return@forEachIndexed
      if (verbs.any { verb -> token == verb || (verb.length >= 5 && fuzzyEquals(token, verb)) }) {
        best = index
      }
    }
    val phraseAt = text.indexOf(phrase)
    if (phraseAt >= 0) {
      val phraseTokenIndex = tokensOf(text.substring(0, phraseAt)).size
      if (best < 0 || phraseTokenIndex < best) best = phraseTokenIndex
    }
    return best
  }

  // ------------------------------------------------------------------
  // Fuzzy matching (typos)
  // ------------------------------------------------------------------

  private fun tokensOf(normalizedText: String): List<String> =
    normalizedText.split(' ')
      .map { it.trim(',', ';', ':', '(', ')') }
      .filter { it.isNotBlank() }

  /** Algum token casa com [word], exato ou com typo pequeno. */
  internal fun fuzzyContains(tokens: List<String>, word: String): Boolean =
    tokens.any { it == word || fuzzyEquals(it, word) }

  /**
   * Igualdade tolerante a typo: distância de edição (com transposição de
   * letras vizinhas custando 1, ex.: "mercaod") até 1, ou 2 em palavras
   * longas. Palavras curtas (< 5) só casam exatas, para não confundir
   * "saiu" com "caiu" nem "pix" com outra coisa.
   */
  internal fun fuzzyEquals(a: String, b: String): Boolean {
    if (a == b) return true
    if (min(a.length, b.length) < 5) return false
    val threshold = if (maxOf(a.length, b.length) >= 9) 2 else 1
    if (kotlin.math.abs(a.length - b.length) > threshold) return false
    return editDistance(a, b) <= threshold
  }

  /** Distância de Damerau-Levenshtein (transposição vizinha = 1). */
  private fun editDistance(a: String, b: String): Int {
    val rows = a.length + 1
    val cols = b.length + 1
    val dist = Array(rows) { IntArray(cols) }
    for (i in 0 until rows) dist[i][0] = i
    for (j in 0 until cols) dist[0][j] = j
    for (i in 1 until rows) {
      for (j in 1 until cols) {
        val cost = if (a[i - 1] == b[j - 1]) 0 else 1
        var best = min(
          min(dist[i - 1][j] + 1, dist[i][j - 1] + 1),
          dist[i - 1][j - 1] + cost,
        )
        if (
          i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]
        ) {
          best = min(best, dist[i - 2][j - 2] + 1)
        }
        dist[i][j] = best
      }
    }
    return dist[a.length][b.length]
  }

  /** Minúsculas, sem acentos, espaços colapsados. */
  internal fun normalize(text: String): String {
    val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
    return decomposed
      .replace(Regex("""\p{Mn}+"""), "")
      .replace(Regex("""\s+"""), " ")
      .trim()
      .trimEnd('.', '!', '?')
  }
}
