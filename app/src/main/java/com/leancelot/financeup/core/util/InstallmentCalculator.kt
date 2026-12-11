package com.leancelot.financeup.core.util

import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.Transaction
import java.util.Calendar
import java.util.UUID

/**
 * Calculadora deterministica de compras parceladas e alocacao de fatura de cartao.
 * Opera exclusivamente em centavos (Long) para evitar erros de ponto flutuante.
 */
object InstallmentCalculator {

  fun splitAmountCents(totalCents: Long, installmentCount: Int): List<Long> {
    if (totalCents <= 0L) return emptyList()
    val safeCount = installmentCount.coerceIn(1, 48)
    val base = totalCents / safeCount
    val remainder = (totalCents % safeCount).toInt()
    return List(safeCount) { index ->
      base + if (index < remainder) 1L else 0L
    }
  }

  fun invoiceYearMonthForPurchase(purchaseMillis: Long, closingDay: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply { timeInMillis = purchaseMillis }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val safeClosing = closingDay.coerceIn(1, 28)
    return if (day > safeClosing) {
      DateUtils.shiftYearMonth(year, month, 1)
    } else {
      year to month
    }
  }

  fun buildTransactions(
    base: Transaction,
    totalCents: Long,
    installmentCount: Int,
    card: CreditCard?,
  ): List<Transaction> {
    val safeCount = installmentCount.coerceIn(1, 48)
    val amounts = splitAmountCents(totalCents, safeCount)
    if (amounts.isEmpty()) return emptyList()

    val groupId = if (safeCount > 1) UUID.randomUUID().toString() else null
    val purchaseCal = Calendar.getInstance().apply { timeInMillis = base.dateMillis }
    val baseYear = purchaseCal.get(Calendar.YEAR)
    val baseMonth = purchaseCal.get(Calendar.MONTH) + 1
    val baseDay = purchaseCal.get(Calendar.DAY_OF_MONTH)
    val hour = purchaseCal.get(Calendar.HOUR_OF_DAY)
    val minute = purchaseCal.get(Calendar.MINUTE)

    val monthOffset = if (card != null && baseDay > card.closingDay.coerceIn(1, 28)) 1 else 0

    return amounts.mapIndexed { index, installmentAmount ->
      val totalShift = monthOffset + index
      val (targetYear, targetMonth) = DateUtils.shiftYearMonth(baseYear, baseMonth, totalShift)
      val maxDay = DateUtils.daysInMonth(targetYear, targetMonth)

      val txDateMillis = if (totalShift == 0) {
        base.dateMillis
      } else {
        Calendar.getInstance().apply {
          set(Calendar.YEAR, targetYear)
          set(Calendar.MONTH, targetMonth - 1)
          set(Calendar.DAY_OF_MONTH, baseDay.coerceAtMost(maxDay))
          set(Calendar.HOUR_OF_DAY, hour)
          set(Calendar.MINUTE, minute)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }.timeInMillis
      }

      val txDueDateMillis = when {
        card != null -> {
          val clampedDueDay = card.dueDay.coerceIn(1, 28).coerceAtMost(maxDay)
          Calendar.getInstance().apply {
            set(Calendar.YEAR, targetYear)
            set(Calendar.MONTH, targetMonth - 1)
            set(Calendar.DAY_OF_MONTH, clampedDueDay)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
          }.timeInMillis
        }
        base.dueDateMillis != null -> {
          Calendar.getInstance().apply {
            timeInMillis = base.dueDateMillis
            add(Calendar.MONTH, index)
          }.timeInMillis
        }
        else -> null
      }

      base.copy(
        id = if (index == 0 && safeCount == 1) base.id else 0L,
        amountCents = installmentAmount,
        accountId = if (card != null) null else base.accountId,
        cardId = card?.id,
        dateMillis = txDateMillis,
        dueDateMillis = txDueDateMillis,
        isPaid = if (card != null) false else base.isPaid,
        installmentGroupId = groupId,
        installmentIndex = index + 1,
        installmentTotal = safeCount,
      )
    }
  }
}
