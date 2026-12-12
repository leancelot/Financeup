package com.leancelot.financeup.core.agent

import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.WalletAccount

/**
 * Regra de ouro do agente: comando de escrita só vira lançamento depois
 * da confirmação explícita do usuário. Esta função pura concentra essa
 * decisão (antes espalhada no chat) para poder ser testada:
 * - não confirmado → `null` (nada é gravado);
 * - confirmado sem categoria resolvível → `null`;
 * - confirmado → [Transaction] pronta para salvar.
 */
object AgentConfirmation {

  fun buildTransaction(
    confirmed: Boolean,
    isIncome: Boolean,
    amountCents: Long,
    categoryName: String,
    title: String,
    dateMillis: Long?,
    categories: List<Category>,
    accounts: List<WalletAccount>,
    nowMillis: Long = System.currentTimeMillis(),
  ): Transaction? {
    if (!confirmed) return null
    val categoryId = categories.firstOrNull { it.name == categoryName }?.id
      ?: categories.firstOrNull { it.name == "Outros" }?.id
      ?: categories.firstOrNull()?.id
      ?: return null
    return Transaction(
      title = title,
      amountCents = amountCents,
      type = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE,
      categoryId = categoryId,
      accountId = accounts.firstOrNull()?.id,
      dateMillis = dateMillis ?: nowMillis,
      isPaid = true,
      notes = "Lançado pelo assistente",
    )
  }
}
