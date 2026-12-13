package com.leancelot.financeup

import com.leancelot.financeup.core.agent.AgentConfirmation
import com.leancelot.financeup.core.model.BackupPayload
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.model.SavingsGoal
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.repository.FinanceRepository
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult
import com.leancelot.financeup.ui.FinanceUiState
import com.leancelot.financeup.ui.viewmodel.PendingNotificationActions
import com.leancelot.financeup.ui.viewmodel.PortfolioActions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes dos fluxos críticos da camada de apresentação (delegados do
 * FinanceViewModel) com repositório falso: aprovação/rejeição da fila,
 * confirmação do agente e os totais do mês exibidos na home.
 */
class ViewModelActionsTest {

  private class FakeFinanceRepository : FinanceRepository {
    val approvedIds = mutableListOf<Long>()
    val dismissedIds = mutableListOf<Long>()
    val savedInstallments = mutableListOf<Triple<Transaction, Long, Int>>()
    var approveResult: AppResult<Long> = AppResult.Success(1L)
    var dismissResult: AppResult<Unit> = AppResult.Success(Unit)

    override fun observeCategories(): Flow<List<Category>> = flowOf(emptyList())
    override fun observeWalletAccounts(): Flow<List<WalletAccount>> = flowOf(emptyList())
    override fun observeCreditCards(): Flow<List<CreditCard>> = flowOf(emptyList())
    override fun observeSavingsGoals(): Flow<List<SavingsGoal>> = flowOf(emptyList())
    override fun observeAllTransactions(): Flow<List<Transaction>> = flowOf(emptyList())
    override fun observeTransactionsInMonth(year: Int, month: Int): Flow<List<Transaction>> =
      flowOf(emptyList())
    override fun observeUpcomingDueTransactions(): Flow<List<Transaction>> = flowOf(emptyList())
    override fun observePendingNotifications(): Flow<List<PendingNotification>> =
      flowOf(emptyList())
    override fun observePendingCount(): Flow<Int> = flowOf(0)

    override suspend fun ensureSeeded(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun saveTransaction(transaction: Transaction): AppResult<Long> =
      AppResult.Success(1L)
    override suspend fun saveTransactionOrInstallments(
      base: Transaction,
      totalCents: Long,
      installmentCount: Int,
      cardId: Long?,
    ): AppResult<Int> {
      savedInstallments += Triple(base, totalCents, installmentCount)
      return AppResult.Success(installmentCount)
    }
    override suspend fun togglePaidStatus(transactionId: Long, isPaid: Boolean): AppResult<Unit> =
      AppResult.Success(Unit)
    override suspend fun deleteTransaction(transactionId: Long): AppResult<Transaction?> =
      AppResult.Success(null)
    override suspend fun restoreDeletedTransaction(transaction: Transaction): AppResult<Long> =
      AppResult.Success(1L)
    override suspend fun saveCategory(category: Category): AppResult<Long> =
      AppResult.Success(1L)
    override suspend fun updateCategoryBudget(categoryId: Long, budgetCents: Long): AppResult<Unit> =
      AppResult.Success(Unit)
    override suspend fun saveWalletAccount(account: WalletAccount): AppResult<Long> =
      AppResult.Success(1L)
    override suspend fun deleteWalletAccount(accountId: Long): AppResult<Unit> =
      AppResult.Success(Unit)
    override suspend fun saveCreditCard(card: CreditCard): AppResult<Long> =
      AppResult.Success(1L)
    override suspend fun deleteCreditCard(cardId: Long): AppResult<Unit> =
      AppResult.Success(Unit)
    override suspend fun payCardInvoice(
      cardId: Long,
      year: Int,
      month: Int,
      paidFromAccountId: Long?,
    ): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun saveSavingsGoal(goal: SavingsGoal): AppResult<Long> =
      AppResult.Success(1L)
    override suspend fun contributeToGoal(
      goalId: Long,
      amountCents: Long,
      fromAccountId: Long?,
    ): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun deleteSavingsGoal(goalId: Long): AppResult<Unit> =
      AppResult.Success(Unit)
    override suspend fun enqueueNotification(pending: PendingNotification): AppResult<Boolean> =
      AppResult.Success(true)
    override suspend fun updatePendingNotification(pending: PendingNotification): AppResult<Unit> =
      AppResult.Success(Unit)
    override suspend fun approvePendingNotification(
      pendingId: Long,
      overrideTransaction: Transaction?,
    ): AppResult<Long> {
      approvedIds += pendingId
      return approveResult
    }
    override suspend fun dismissPendingNotification(pendingId: Long): AppResult<Unit> {
      dismissedIds += pendingId
      return dismissResult
    }
    override suspend fun getActiveRemindersOnce(): List<Transaction> = emptyList()
    override suspend fun getCategoriesOnce(): List<Category> = emptyList()
    override suspend fun getTransactionsInMonthOnce(year: Int, month: Int): List<Transaction> =
      emptyList()
    override suspend fun createBackupPayload(): AppResult<BackupPayload> =
      AppResult.Error(AppError.Unknown)
    override suspend fun restoreFromBackupPayload(payload: BackupPayload): AppResult<Int> =
      AppResult.Success(0)

    override suspend fun resetAllData(): AppResult<Unit> = AppResult.Success(Unit)
  }

  private fun pending(id: Long = 7L) = PendingNotification(
    id = id,
    packageName = "com.nu.production",
    appDisplayName = "Nubank",
    title = "Compra aprovada",
    snippet = "R$ 50,00 no mercado",
    detectedAmountCents = 5000L,
    suggestedCategoryId = 1L,
    receivedAtMillis = 1_700_000_000_000L,
    dedupKey = "chave-$id",
  )

  private fun transaction(
    amountCents: Long,
    type: TransactionType = TransactionType.EXPENSE,
    isPaid: Boolean = true,
  ) = Transaction(
    title = "Lançamento",
    amountCents = amountCents,
    type = type,
    categoryId = 1L,
    dateMillis = 1_700_000_000_000L,
    isPaid = isPaid,
  )

  @Test
  fun `aprovar pendencia grava e devolve mensagem de sucesso`() = runTest {
    val repo = FakeFinanceRepository()
    val actions = PendingNotificationActions(repo, errorMessage = { "erro" })

    val message = actions.approvePending(pending())

    assertEquals(listOf(7L), repo.approvedIds)
    assertEquals("Lançamento aprovado e salvo!", message)
  }

  @Test
  fun `aprovar com erro devolve mensagem de erro traduzida`() = runTest {
    val repo = FakeFinanceRepository().apply {
      approveResult = AppResult.Error(AppError.Unknown)
    }
    val actions = PendingNotificationActions(repo, errorMessage = { "Não foi possível salvar." })

    assertEquals("Não foi possível salvar.", actions.approvePending(pending()))
  }

  @Test
  fun `rejeitar pendencia descarta sem aprovar`() = runTest {
    val repo = FakeFinanceRepository()
    val actions = PendingNotificationActions(repo, errorMessage = { "erro" })

    val message = actions.dismissPending(pending())

    assertEquals(listOf(7L), repo.dismissedIds)
    assertTrue(repo.approvedIds.isEmpty())
    assertEquals("Notificação descartada.", message)
  }

  @Test
  fun `aprovar parcelado salva parcelas descarta pendencia e avisa`() = runTest {
    val repo = FakeFinanceRepository()
    var remindersRescheduled = false
    val actions = PendingNotificationActions(
      repo,
      errorMessage = { "erro" },
      onApprovedWithInstallments = { remindersRescheduled = true },
    )

    val message = actions.approvePendingWithOptions(
      pending = pending(),
      base = transaction(amountCents = 30000L),
      totalCents = 30000L,
      installmentCount = 3,
      cardId = 2L,
    )

    assertEquals(1, repo.savedInstallments.size)
    assertEquals(listOf(7L), repo.dismissedIds)
    assertTrue(remindersRescheduled)
    assertEquals("Lançamento aprovado e salvo em 3 parcela(s)!", message)
  }

  @Test
  fun `aprovar a vista sem cartao usa aprovacao simples`() = runTest {
    val repo = FakeFinanceRepository()
    val actions = PendingNotificationActions(repo, errorMessage = { "erro" })

    actions.approvePendingWithOptions(
      pending = pending(),
      base = transaction(amountCents = 5000L),
      totalCents = 5000L,
      installmentCount = 1,
      cardId = null,
    )

    assertEquals(listOf(7L), repo.approvedIds)
    assertTrue(repo.savedInstallments.isEmpty())
  }

  @Test
  fun `agente nao grava nada sem confirmacao`() {
    val categories = listOf(Category(1L, "Alimentação", "restaurant", 0L))
    val result = AgentConfirmation.buildTransaction(
      confirmed = false,
      isIncome = false,
      amountCents = 5000L,
      categoryName = "Alimentação",
      title = "Mercado",
      dateMillis = null,
      categories = categories,
      accounts = listOf(WalletAccount(id = 1L, name = "Conta Principal")),
      nowMillis = 1_700_000_000_000L,
    )
    assertNull(result)
  }

  @Test
  fun `agente confirmado monta lancamento na categoria e conta certas`() {
    val categories = listOf(
      Category(1L, "Alimentação", "restaurant", 0L),
      Category(8L, "Outros", "category", 0L),
    )
    val result = AgentConfirmation.buildTransaction(
      confirmed = true,
      isIncome = false,
      amountCents = 5000L,
      categoryName = "Alimentação",
      title = "Mercado",
      dateMillis = null,
      categories = categories,
      accounts = listOf(WalletAccount(id = 3L, name = "Nubank")),
      nowMillis = 1_700_000_000_000L,
    )
    assertEquals(1L, result?.categoryId)
    assertEquals(3L, result?.accountId)
    assertEquals(5000L, result?.amountCents)
    assertEquals(TransactionType.EXPENSE, result?.type)
    assertEquals(1_700_000_000_000L, result?.dateMillis)
  }

  @Test
  fun `agente confirmado com categoria desconhecida cai para Outros`() {
    val categories = listOf(
      Category(1L, "Alimentação", "restaurant", 0L),
      Category(8L, "Outros", "category", 0L),
    )
    val result = AgentConfirmation.buildTransaction(
      confirmed = true,
      isIncome = true,
      amountCents = 200000L,
      categoryName = "Categoria Inventada",
      title = "Salário",
      dateMillis = 1_700_000_000_000L,
      categories = categories,
      accounts = emptyList(),
    )
    assertEquals(8L, result?.categoryId)
    assertEquals(TransactionType.INCOME, result?.type)
    assertNull(result?.accountId)
  }

  @Test
  fun `gasto mensal soma so despesas e saldo do mes desconta do recebido`() {
    val state = FinanceUiState(
      monthTransactions = listOf(
        transaction(amountCents = 5000L),
        transaction(amountCents = 3000L, isPaid = false),
        transaction(amountCents = 200000L, type = TransactionType.INCOME),
      ),
    )
    assertEquals(8000L, state.monthExpenseCents)
    assertEquals(8000L, state.monthTotalCents)
    assertEquals(5000L, state.monthPaidExpenseCents)
    assertEquals(3000L, state.monthUnpaidCents)
    assertEquals(200000L, state.monthIncomeCents)
    assertEquals(192000L, state.monthNetBalanceCents)
  }

  @Test
  fun `acoes de carteira devolvem mensagens de sucesso`() = runTest {
    val repo = FakeFinanceRepository()
    val actions = PortfolioActions(repo, errorMessage = { "erro" })

    assertEquals(
      "Conta \"Nubank\" salva.",
      actions.saveWalletAccount(WalletAccount(name = "Nubank")),
    )
    assertEquals("Meta removida.", actions.deleteSavingsGoal(1L))
    assertEquals(
      "Fatura do mês marcada como paga!",
      actions.payCardInvoice(cardId = 1L, year = 2026, month = 12, paidFromAccountId = 1L),
    )
  }
}
