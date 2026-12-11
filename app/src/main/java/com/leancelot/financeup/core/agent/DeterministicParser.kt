package com.leancelot.financeup.core.agent

import java.text.Normalizer
import kotlin.math.roundToLong

/**
 * Parser determinístico de comandos em pt-BR, sem modelo.
 *
 * É o fallback do design do agente offline e, nesta fase (esqueleto leve),
 * o único interpretador: transforma texto livre em uma [AgentAction] da
 * lista fechada. Regras de valor do design:
 * - número puro = reais inteiros ("50" = R$ 50,00);
 * - "5 mil" = R$ 5.000,00 ("1,5 mil" = R$ 1.500,00);
 * - vírgula é decimal ("89,90"), ponto de milhar ("1.200" = R$ 1.200,00);
 * - sem valor claro em comando de escrita, devolve [AgentAction.MissingAmount]
 *   para o chat perguntar — nunca inventa valor.
 */
object DeterministicParser {

  private val expenseVerbs = listOf(
    "gastei", "paguei", "comprei", "despesa de", "saiu", "torrei",
  )
  private val incomeVerbs = listOf(
    "recebi", "entrou", "ganhei", "receita de", "caiu", "faturei",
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

  /**
   * Interpreta [rawText]. [categoryNames] são as categorias reais do
   * usuário (do Room); a ação devolve sempre um nome dessa lista quando
   * ela não está vazia.
   */
  fun parse(rawText: String, categoryNames: List<String>): AgentAction {
    val text = normalize(rawText)
    if (text.isBlank()) return AgentAction.Unknown
    val categories = categoryNames.ifEmpty { defaultCategoryNames }

    // Consultas primeiro: pergunta nunca vira lançamento.
    if (text.contains("meta")) return AgentAction.ShowGoals
    if (
      text.contains("orcamento") || text.contains("estourei") ||
      text.contains("alerta")
    ) {
      return AgentAction.ShowBudgetAlerts
    }
    if (
      text.contains("historico") || text.contains("ultimos lancamentos") ||
      text.contains("ultimas compras") || text.contains("lancamentos recentes")
    ) {
      return AgentAction.ShowHistory
    }
    if (
      text == "ajuda" || text.contains("o que voce faz") ||
      text.contains("o que voce sabe") || text == "oi" || text == "ola"
    ) {
      return AgentAction.Help
    }

    val isQuestion = text.contains("quanto") || text.contains("qual") ||
      text.contains("como estou") || text.contains("resumo")
    if (isQuestion) {
      val category = detectCategory(text, categories)
      val mentionsSpending = text.contains("gastei") || text.contains("gasto")
      if (mentionsSpending && category != null) {
        return AgentAction.ShowCategorySpending(category)
      }
      if (
        mentionsSpending || text.contains("saldo") ||
        text.contains("como estou") || text.contains("resumo")
      ) {
        return AgentAction.ShowBalance
      }
    }
    if (text.contains("saldo")) return AgentAction.ShowBalance

    // Escrita: o verbo que aparece primeiro decide despesa ou receita.
    val expenseAt = firstIndexOfAny(text, expenseVerbs)
    val incomeAt = firstIndexOfAny(text, incomeVerbs)
    val isIncome = when {
      expenseAt < 0 && incomeAt < 0 -> return AgentAction.Unknown
      incomeAt < 0 -> false
      expenseAt < 0 -> true
      else -> incomeAt < expenseAt
    }

    val amountCents = extractAmountCents(text)
      ?: return AgentAction.MissingAmount(isIncome = isIncome)

    val category = detectCategory(text, categories)
      ?: resolveCategory(if (isIncome) "Receitas" else "Outros", categories)
    val title = extractTitle(rawText, text)
      ?: category

    return if (isIncome) {
      AgentAction.AddIncome(amountCents, category, title)
    } else {
      AgentAction.AddExpense(amountCents, category, title)
    }
  }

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

    val token = Regex("""\d[\d.,]*\d|\d""").find(normalizedText)?.value
      ?: return null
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

  private fun detectCategory(normalizedText: String, categories: List<String>): String? {
    // Nome explícito da categoria (o mais longo primeiro, ex.: "Contas e Boletos").
    val explicit = categories
      .sortedByDescending { it.length }
      .firstOrNull { normalizedText.contains(normalize(it)) }
    if (explicit != null) return explicit

    val keyword = categoryKeywords.firstOrNull { (word, _) ->
      Regex("""\b${Regex.escape(word)}\b""").containsMatchIn(normalizedText)
    } ?: return null
    return resolveCategory(keyword.second, categories)
  }

  /** Resolve um nome sugerido para a categoria real do usuário, se existir. */
  private fun resolveCategory(suggested: String, categories: List<String>): String =
    categories.firstOrNull { normalize(it) == normalize(suggested) }
      ?: categories.firstOrNull { normalize(it) == "outros" }
      ?: categories.first()

  /**
   * Título a partir do texto original (preserva acentos):
   * "gastei 50 no mercado" -> "Mercado";
   * "comprei um lanche de 25" -> "Lanche";
   * "entrou meu salário de 5 mil" -> "Salário".
   */
  private fun extractTitle(rawText: String, normalizedText: String): String? {
    val original = rawText.trim().trimEnd('.', '!', '?')

    // Objeto antes do valor: "comprei um lanche de 25", "entrou meu salário de 5 mil"
    val beforeAmount = Regex(
      """(?i)\b(?:comprei|paguei|gastei|recebi|entrou|ganhei)\s+(?:um|uma|o|a|meu|minha)?\s*([\p{L}][\p{L}\s]{1,30}?)\s+de\s+(?:r\$\s*)?\d""",
    ).find(original)?.groupValues?.get(1)

    // Lugar/origem depois do valor: "gastei 50 no mercado", "recebi 2000 de salário"
    val afterAmount = Regex(
      """(?i)\d[\d.,]*\s*(?:mil|milhões|milhão|reais)?\s+(?:no|na|em|de|do|da|com)\s+(?:o|a|um|uma)?\s*([\p{L}][\p{L}\s]{0,30})$""",
    ).find(original)?.groupValues?.get(1)

    val candidate = (afterAmount ?: beforeAmount)
      ?.trim()
      ?.replace(Regex("""(?i)\s+(hoje|ontem)$"""), "")
      ?.trim()
      ?.takeIf { it.isNotBlank() && normalize(it) !in setOf("reais", "real") }
      ?: return null

    return candidate.replaceFirstChar { it.uppercase() }.take(40)
  }

  private fun firstIndexOfAny(text: String, needles: List<String>): Int =
    needles.map { text.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: -1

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
