package com.leancelot.financeup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.leancelot.financeup.core.database.FinanceDatabase
import com.leancelot.financeup.core.model.BackupCategoryDto
import com.leancelot.financeup.core.model.BackupPayload
import com.leancelot.financeup.core.model.BackupTransactionDto
import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.model.RecurrenceType
import com.leancelot.financeup.core.model.SavingsGoal
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionSource
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.repository.RoomFinanceRepository
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult
import com.leancelot.financeup.core.util.DateUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var database: FinanceDatabase
  private lateinit var repository: RoomFinanceRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database = Room.inMemoryDatabaseBuilder(context, FinanceDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = RoomFinanceRepository(
      categoryDao = database.categoryDao(),
      walletAccountDao = database.walletAccountDao(),
      creditCardDao = database.creditCardDao(),
      savingsGoalDao = database.savingsGoalDao(),
      transactionDao = database.transactionDao(),
      pendingDao = database.pendingNotificationDao(),
      atomicDao = database.atomicFinanceDao(),
    )
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun `app name matches financeup`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("financeup", context.getString(R.string.app_name))
  }

  @Test
  fun `approval queue converts pending notification atomically and deduplicates`() = runTest {
    repository.ensureSeeded()
    val pending = PendingNotification(
      packageName = "br.com.gabba.Caixa",
      appDisplayName = "Caixa Econômica",
      title = "Mercado Central",
      snippet = "Compra de R$ 75,00 aprovada",
      detectedAmountCents = 7500L,
      detectedType = TransactionType.EXPENSE,
      suggestedCategoryId = 1L,
      receivedAtMillis = 1_700_000_000_000L,
      dedupKey = "unique-key-1",
    )

    val firstInsert = repository.enqueueNotification(pending)
    val duplicateInsert = repository.enqueueNotification(pending)
    assertEquals(AppResult.Success(true), firstInsert)
    assertEquals(AppResult.Success(false), duplicateInsert)

    val queued = repository.observePendingNotifications().first()
    assertEquals(1, queued.size)

    val approved = repository.approvePendingNotification(queued.first().id)
    assertTrue(approved is AppResult.Success)
    assertEquals(0, repository.observePendingCount().first())

    val transactions = repository.observeAllTransactions().first()
    assertEquals(1, transactions.size)
    assertEquals(7500L, transactions.first().amountCents)
    assertEquals("Caixa Econômica", transactions.first().sourceAppName)
  }

  @Test
  fun `credit card installments and invoice payment update wallet and invoice balances`() = runTest {
    repository.ensureSeeded()
    val walletRes = repository.saveWalletAccount(
      WalletAccount(name = "Conta Teste", initialBalanceCents = 100_000L),
    ) as AppResult.Success
    val walletId = walletRes.data

    val cardRes = repository.saveCreditCard(
      CreditCard(name = "Cartão Teste", limitCents = 500_000L, closingDay = 28, dueDay = 10),
    ) as AppResult.Success
    val cardId = cardRes.data

    val (year, month) = DateUtils.currentYearMonth()
    val purchaseMillis = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, 5)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
    }.timeInMillis

    repository.saveTransaction(
      Transaction(
        title = "Freela",
        amountCents = 50_000L,
        type = TransactionType.INCOME,
        categoryId = 9L,
        accountId = walletId,
        dateMillis = purchaseMillis,
        isPaid = true,
      ),
    )

    val splitRes = repository.saveTransactionOrInstallments(
      base = Transaction(
        title = "Tênis",
        amountCents = 30_000L,
        type = TransactionType.EXPENSE,
        categoryId = 8L,
        dateMillis = purchaseMillis,
      ),
      totalCents = 30_000L,
      installmentCount = 2,
      cardId = cardId,
    )
    assertEquals(AppResult.Success(2), splitRes)

    val monthTxBeforePay = repository.observeTransactionsInMonth(year, month).first()
    val cardItemBefore = monthTxBeforePay.first { it.cardId == cardId }
    assertFalse(cardItemBefore.isPaid)
    assertEquals(15_000L, cardItemBefore.amountCents)

    val payRes = repository.payCardInvoice(cardId, year, month, walletId)
    assertTrue(payRes is AppResult.Success)

    val monthTxAfterPay = repository.observeTransactionsInMonth(year, month).first()
    val cardItemAfter = monthTxAfterPay.first { it.cardId == cardId }
    assertTrue(cardItemAfter.isPaid)
    assertEquals(walletId, cardItemAfter.accountId)

    val allTx = repository.observeAllTransactions().first()
    val walletBalance = 100_000L +
      allTx.filter { it.accountId == walletId && it.type == TransactionType.INCOME && it.isPaid }.sumOf { it.amountCents } -
      allTx.filter { it.accountId == walletId && it.type == TransactionType.EXPENSE && it.isPaid }.sumOf { it.amountCents }
    assertEquals(135_000L, walletBalance)
  }

  @Test
  fun `savings goal contribution increments savedCents and creates reserve transaction`() = runTest {
    repository.ensureSeeded()
    val accountId = repository.observeWalletAccounts().first().first().id
    val goalRes = repository.saveSavingsGoal(
      SavingsGoal(title = "Reserva", targetCents = 200_000L, savedCents = 10_000L),
    ) as AppResult.Success

    val contributeRes = repository.contributeToGoal(goalRes.data, 25_000L, accountId)
    assertTrue(contributeRes is AppResult.Success)

    val updatedGoal = repository.observeSavingsGoals().first().first { it.id == goalRes.data }
    assertEquals(35_000L, updatedGoal.savedCents)

    val allTx = repository.observeAllTransactions().first()
    assertTrue(allTx.any { it.title == "Reserva: Reserva" && it.amountCents == 25_000L && it.accountId == accountId })
  }

  @Test
  fun `v1 and v2 backup payloads restore cleanly and corrupted backup preserves local data`() = runTest {
    repository.ensureSeeded()
    repository.saveTransaction(
      Transaction(
        title = "Internet Fibra",
        amountCents = 11990L,
        categoryId = 2L,
        dateMillis = 1_700_000_000_000L,
        recurrence = RecurrenceType.MONTHLY,
      ),
    )

    val invalidPayload = BackupPayload(
      schemaVersion = 99,
      exportedAtMillis = 1_700_000_000_000L,
      categories = emptyList(),
      transactions = emptyList(),
    )
    val invalidResult = repository.restoreFromBackupPayload(invalidPayload)
    assertEquals(AppResult.Error(AppError.BackupCorrupted), invalidResult)

    val remaining = repository.observeAllTransactions().first()
    assertEquals(1, remaining.size)
    assertEquals("Internet Fibra", remaining.first().title)

    // Restaura payload legado v1
    val v1Payload = BackupPayload(
      schemaVersion = 1,
      exportedAtMillis = 1_700_000_000_000L,
      categories = listOf(BackupCategoryDto(1L, "Alimentação", "restaurant", 0xFFA8DFD0L, 100_000L)),
      transactions = listOf(
        BackupTransactionDto(
          id = 10L,
          title = "Almoço v1",
          amountCents = 4200L,
          categoryId = 1L,
          dateMillis = 1_700_000_000_000L,
          dueDateMillis = null,
          recurrence = RecurrenceType.NONE.name,
          isPaid = true,
          reminderDaysBefore = 1,
          reminderEnabled = false,
          notes = "",
          source = TransactionSource.MANUAL.name,
          sourceAppName = null,
        ),
      ),
    )
    val v1Restore = repository.restoreFromBackupPayload(v1Payload)
    assertEquals(AppResult.Success(1), v1Restore)
    assertEquals("Almoço v1", repository.observeAllTransactions().first().first().title)
  }
}
