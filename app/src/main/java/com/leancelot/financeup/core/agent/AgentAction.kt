package com.leancelot.financeup.core.agent

/**
 * Ações fechadas do agente (ver protótipo em
 * workspace/goals/android-finance-app/files/prototipo-agente-offline-financeup.md).
 *
 * Quem produz a ação é o [DeterministicParser] (regras, no aparelho) ou,
 * só quando ele não entende e o usuário permite, a reserva na nuvem —
 * cuja resposta JSON é validada para esta mesma lista antes de executar.
 * Nada fora desta lista executa. Ações de escrita sempre pedem confirmação
 * no chat antes de gravar.
 */

/** Mês/ano de uma consulta. `null` na ação = mês selecionado no app. */
data class AgentPeriod(val year: Int, val month: Int)

/** Última consulta da sessão do chat, para follow-ups ("e no mês passado?"). */
sealed interface AgentLastQuery {
  data class Balance(val period: AgentPeriod) : AgentLastQuery
  data class Category(val categoryName: String, val period: AgentPeriod) : AgentLastQuery
}

/** Contexto da conversa mantido pelo chat entre comandos. */
data class AgentContext(val lastQuery: AgentLastQuery? = null)

sealed interface AgentAction {
  /**
   * Registrar despesa — exige confirmação do usuário.
   * [dateMillis] `null` = hoje; preenchido quando o comando cita uma data
   * ("ontem", "sexta passada", "dia 5").
   */
  data class AddExpense(
    val amountCents: Long,
    val categoryName: String,
    val title: String,
    val dateMillis: Long? = null,
  ) : AgentAction

  /** Registrar receita — exige confirmação do usuário. */
  data class AddIncome(
    val amountCents: Long,
    val categoryName: String,
    val title: String,
    val dateMillis: Long? = null,
  ) : AgentAction

  /** Gasto/receitas/saldo de um mês ([period] `null` = mês selecionado). */
  data class ShowBalance(val period: AgentPeriod? = null) : AgentAction

  /** Gasto de uma categoria em um mês ([period] `null` = mês selecionado). */
  data class ShowCategorySpending(
    val categoryName: String,
    val period: AgentPeriod? = null,
  ) : AgentAction

  /** Situação das metas de poupança. */
  data object ShowGoals : AgentAction

  /** Últimos lançamentos. */
  data object ShowHistory : AgentAction

  /** Orçamentos estourados ou perto do limite. */
  data object ShowBudgetAlerts : AgentAction

  /** Pedido de ajuda / exemplos do que o agente sabe fazer. */
  data object Help : AgentAction

  /** Comando de escrita sem valor claro — o agente pergunta, nunca inventa. */
  data class MissingAmount(val isIncome: Boolean) : AgentAction

  /** Comando não reconhecido. */
  data object Unknown : AgentAction
}
