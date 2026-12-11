package com.leancelot.financeup.core.agent

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Valida a resposta JSON da reserva na nuvem (Gemini) para a lista fechada
 * de [AgentAction]. Qualquer saída fora do esperado devolve `null` e o chat
 * responde "não entendi" — nada executa pela metade.
 *
 * Regras:
 * - ação precisa ser uma das conhecidas;
 * - escrita exige valor em centavos > 0 e plausível (até R$ 1.000.000,00);
 * - categoria precisa existir nas categorias do usuário ou ser mapeável
 *   para uma delas (nome aproximado/palavra-chave); senão, inválido;
 * - data inválida ou futura é ignorada (vale hoje, visível na confirmação);
 * - período precisa ter mês 1–12 e ano razoável.
 *
 * Recebe um mapa já extraído do JSON para ser testável sem rede nem Android.
 */
object CloudActionValidator {

  /** Teto de plausibilidade para valor vindo da nuvem: R$ 1.000.000,00. */
  internal const val MAX_AMOUNT_CENTS = 100_000_000L

  fun validate(
    fields: Map<String, Any?>,
    categoryNames: List<String>,
    todayMillis: Long = System.currentTimeMillis(),
  ): AgentAction? {
    val action = (fields["action"] as? String)?.trim()?.lowercase(Locale.US)
      ?: return null
    return when (action) {
      "add_expense" -> validateWrite(fields, categoryNames, todayMillis, isIncome = false)
      "add_income" -> validateWrite(fields, categoryNames, todayMillis, isIncome = true)
      "show_balance" -> validatePeriod(fields)?.let { (valid, period) ->
        if (valid) AgentAction.ShowBalance(period) else null
      }
      "show_category_spending" -> {
        val category = resolveCategory(fields, categoryNames) ?: return null
        val (valid, period) = validatePeriod(fields) ?: return null
        if (valid) AgentAction.ShowCategorySpending(category, period) else null
      }
      "show_goals" -> AgentAction.ShowGoals
      "show_history" -> AgentAction.ShowHistory
      "show_budget_alerts" -> AgentAction.ShowBudgetAlerts
      "help" -> AgentAction.Help
      else -> null
    }
  }

  private fun validateWrite(
    fields: Map<String, Any?>,
    categoryNames: List<String>,
    todayMillis: Long,
    isIncome: Boolean,
  ): AgentAction? {
    val amountCents = (fields["amountCents"] as? Number)?.toLong() ?: return null
    if (amountCents <= 0L || amountCents > MAX_AMOUNT_CENTS) return null

    val category = resolveCategory(fields, categoryNames) ?: return null
    val title = (fields["title"] as? String)
      ?.replace(Regex("""\s+"""), " ")
      ?.trim()
      ?.take(40)
      ?.ifBlank { null }
      ?: category
    val dateMillis = parseDateIso(fields["dateIso"] as? String, todayMillis)

    return if (isIncome) {
      AgentAction.AddIncome(amountCents, category, title, dateMillis)
    } else {
      AgentAction.AddExpense(amountCents, category, title, dateMillis)
    }
  }

  /**
   * Categoria da resposta: precisa casar com uma categoria real do usuário
   * (exato, sem acento/caixa, ou typo pequeno) ou ser mapeável por
   * palavra-chave do título/categoria sugerida. Sem casamento, `null`.
   */
  private fun resolveCategory(
    fields: Map<String, Any?>,
    categoryNames: List<String>,
  ): String? {
    if (categoryNames.isEmpty()) return null
    val suggested = (fields["category"] as? String)?.trim().orEmpty()
    if (suggested.isNotEmpty()) {
      DeterministicParser.suggestCategory(suggested, categoryNames)?.let { return it }
    }
    val title = (fields["title"] as? String)?.trim().orEmpty()
    if (title.isNotEmpty()) {
      DeterministicParser.suggestCategory(title, categoryNames)?.let { return it }
    }
    return null
  }

  /** `valid=false` quando ano/mês vieram preenchidos mas fora do razoável. */
  private fun validatePeriod(fields: Map<String, Any?>): Pair<Boolean, AgentPeriod?>? {
    val year = (fields["periodYear"] as? Number)?.toInt()
    val month = (fields["periodMonth"] as? Number)?.toInt()
    if (year == null && month == null) return true to null
    if (year == null || month == null) return false to null
    if (month !in 1..12 || year !in 2000..2100) return false to null
    return true to AgentPeriod(year, month)
  }

  /** Data ISO válida e não futura vira meio-dia local; senão `null` (hoje). */
  private fun parseDateIso(raw: String?, todayMillis: Long): Long? {
    val clean = raw?.trim().orEmpty()
    if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(clean)) return null
    return runCatching {
      val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
      val parsed = fmt.parse(clean) ?: return null
      val cal = Calendar.getInstance().apply {
        time = parsed
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
      val today = Calendar.getInstance().apply { timeInMillis = todayMillis }
      val sameDayOrBefore =
        cal.get(Calendar.YEAR) < today.get(Calendar.YEAR) ||
          (cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) <= today.get(Calendar.DAY_OF_YEAR))
      if (sameDayOrBefore) cal.timeInMillis else null
    }.getOrNull()
  }
}
