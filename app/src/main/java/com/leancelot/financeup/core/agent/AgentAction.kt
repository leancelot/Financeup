package com.leancelot.financeup.core.agent

/**
 * Ações fechadas do agente offline (ver protótipo em
 * workspace/goals/android-finance-app/files/prototipo-agente-offline-financeup.md).
 *
 * Nesta fase (esqueleto leve) quem produz a ação é o [DeterministicParser];
 * na fase do modelo, o JSON do Gemma será validado para esta mesma lista.
 * Nada fora desta lista executa. Ações de escrita sempre pedem confirmação
 * no chat antes de gravar.
 */
sealed interface AgentAction {
  /** Registrar despesa — exige confirmação do usuário. */
  data class AddExpense(
    val amountCents: Long,
    val categoryName: String,
    val title: String,
  ) : AgentAction

  /** Registrar receita — exige confirmação do usuário. */
  data class AddIncome(
    val amountCents: Long,
    val categoryName: String,
    val title: String,
  ) : AgentAction

  /** Gasto/receitas/saldo do mês selecionado. */
  data object ShowBalance : AgentAction

  /** Gasto do mês em uma categoria. */
  data class ShowCategorySpending(val categoryName: String) : AgentAction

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
