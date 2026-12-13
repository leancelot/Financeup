package com.leancelot.financeup.ui.viewmodel

import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.SavingsGoal
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.repository.FinanceRepository
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult

/**
 * Ações de contas, cartões e metas, extraídas do FinanceViewModel.
 * Cada ação devolve a mensagem para a UI exibir (sucesso ou erro já
 * traduzido por [errorMessage]); quem chama decide como mostrar.
 */
class PortfolioActions(
  private val financeRepo: FinanceRepository,
  private val errorMessage: (AppError) -> String,
) {

  suspend fun saveWalletAccount(account: WalletAccount): String =
    when (val result = financeRepo.saveWalletAccount(account)) {
      is AppResult.Success -> "Conta \"${account.name}\" salva."
      is AppResult.Error -> errorMessage(result.error)
    }

  suspend fun deleteWalletAccount(accountId: Long): String =
    when (val result = financeRepo.deleteWalletAccount(accountId)) {
      is AppResult.Success -> "Conta removida."
      is AppResult.Error -> errorMessage(result.error)
    }

  suspend fun saveCreditCard(card: CreditCard): String =
    when (val result = financeRepo.saveCreditCard(card)) {
      is AppResult.Success -> "Cartão \"${card.name}\" salvo."
      is AppResult.Error -> errorMessage(result.error)
    }

  suspend fun deleteCreditCard(cardId: Long): String =
    when (val result = financeRepo.deleteCreditCard(cardId)) {
      is AppResult.Success -> "Cartão removido."
      is AppResult.Error -> errorMessage(result.error)
    }

  suspend fun payCardInvoice(
    cardId: Long,
    year: Int,
    month: Int,
    paidFromAccountId: Long?,
  ): String =
    when (val result = financeRepo.payCardInvoice(cardId, year, month, paidFromAccountId)) {
      is AppResult.Success -> "Fatura do mês marcada como paga!"
      is AppResult.Error -> errorMessage(result.error)
    }

  suspend fun saveSavingsGoal(goal: SavingsGoal): String =
    when (val result = financeRepo.saveSavingsGoal(goal)) {
      is AppResult.Success -> "Meta \"${goal.title}\" salva."
      is AppResult.Error -> errorMessage(result.error)
    }

  suspend fun contributeToGoal(goalId: Long, amountCents: Long, fromAccountId: Long?): String =
    when (val result = financeRepo.contributeToGoal(goalId, amountCents, fromAccountId)) {
      is AppResult.Success -> "Aporte registrado na meta!"
      is AppResult.Error -> errorMessage(result.error)
    }

  suspend fun deleteSavingsGoal(goalId: Long): String =
    when (val result = financeRepo.deleteSavingsGoal(goalId)) {
      is AppResult.Success -> "Meta removida."
      is AppResult.Error -> errorMessage(result.error)
    }
}
