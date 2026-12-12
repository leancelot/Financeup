package com.leancelot.financeup.ui.viewmodel

import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.notifications.BankNotificationParser
import com.leancelot.financeup.core.repository.FinanceRepository
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult

/**
 * Ações da fila de aprovação de notificações, extraídas do
 * FinanceViewModel. Devolve a mensagem para a UI exibir.
 * [onApprovedWithInstallments] roda após aprovação parcelada/com cartão
 * (ex.: reagendar lembretes), mantendo o efeito fora desta classe.
 */
class PendingNotificationActions(
  private val financeRepo: FinanceRepository,
  private val errorMessage: (AppError) -> String,
  private val onApprovedWithInstallments: () -> Unit = {},
) {

  suspend fun approvePending(
    pending: PendingNotification,
    editedTransaction: Transaction? = null,
  ): String =
    when (val result = financeRepo.approvePendingNotification(pending.id, editedTransaction)) {
      is AppResult.Success -> "Lançamento aprovado e salvo!"
      is AppResult.Error -> errorMessage(result.error)
    }

  suspend fun approvePendingWithOptions(
    pending: PendingNotification,
    base: Transaction,
    totalCents: Long,
    installmentCount: Int,
    cardId: Long?,
  ): String {
    if (installmentCount <= 1 && cardId == null) {
      return approvePending(pending, base.copy(amountCents = totalCents))
    }
    return when (
      val saveRes = financeRepo.saveTransactionOrInstallments(
        base,
        totalCents,
        installmentCount,
        cardId,
      )
    ) {
      is AppResult.Success -> {
        financeRepo.dismissPendingNotification(pending.id)
        onApprovedWithInstallments()
        "Lançamento aprovado e salvo em ${saveRes.data} parcela(s)!"
      }
      is AppResult.Error -> errorMessage(saveRes.error)
    }
  }

  suspend fun dismissPending(pending: PendingNotification): String =
    when (val result = financeRepo.dismissPendingNotification(pending.id)) {
      is AppResult.Success -> "Notificação descartada."
      is AppResult.Error -> errorMessage(result.error)
    }

  suspend fun simulateBankNotification(
    packageName: String,
    title: String,
    text: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val parsed = BankNotificationParser.parse(
      packageName = packageName,
      rawTitle = title,
      rawText = text,
      rawBigText = text,
      receivedAtMillis = nowMillis,
      monitoredPackages = setOf(packageName),
    ) ?: return "Não foi possível identificar um valor em R$ nessa notificação."
    return when (val res = financeRepo.enqueueNotification(parsed)) {
      is AppResult.Success -> if (res.data) {
        "Notificação de ${parsed.appDisplayName} enviada para aprovação."
      } else {
        "Notificação duplicada ignorada automaticamente."
      }
      is AppResult.Error -> errorMessage(res.error)
    }
  }
}
