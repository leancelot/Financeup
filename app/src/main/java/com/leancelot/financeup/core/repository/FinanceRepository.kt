package com.leancelot.financeup.core.repository

import com.leancelot.financeup.core.database.AtomicFinanceDao
import com.leancelot.financeup.core.database.CategoryDao
import com.leancelot.financeup.core.database.CreditCardDao
import com.leancelot.financeup.core.database.FinanceDatabase
import com.leancelot.financeup.core.database.PendingNotificationDao
import com.leancelot.financeup.core.database.SavingsGoalDao
import com.leancelot.financeup.core.database.TransactionDao
import com.leancelot.financeup.core.database.WalletAccountDao
import com.leancelot.financeup.core.database.toEntity
import com.leancelot.financeup.core.model.BackupAccountDto
import com.leancelot.financeup.core.model.BackupCardDto
import com.leancelot.financeup.core.model.BackupCategoryDto
import com.leancelot.financeup.core.model.BackupGoalDto
import com.leancelot.financeup.core.model.BackupPayload
import com.leancelot.financeup.core.model.BackupTransactionDto
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.PendingNotification
import com.leancelot.financeup.core.model.RecurrenceType
import com.leancelot.financeup.core.model.SavingsGoal
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionSource
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult
import com.leancelot.financeup.core.result.ValidationField
import com.leancelot.financeup.core.result.safeSuspendCall
import com.leancelot.financeup.core.security.InputSanitizer
import com.leancelot.financeup.core.security.SafeLogger
import com.leancelot.financeup.core.util.DateUtils
import com.leancelot.financeup.core.util.InstallmentCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface FinanceRepository {
  fun observeCategories(): Flow<List<Category>>
  fun observeWalletAccounts(): Flow<List<WalletAccount>>
  fun observeCreditCards(): Flow<List<CreditCard>>
  fun observeSavingsGoals(): Flow<List<SavingsGoal>>
  fun observeAllTransactions(): Flow<List<Transaction>>
  fun observeTransactionsInMonth(year: Int, month: Int): Flow<List<Transaction>>
  fun observeUpcomingDueTransactions(): Flow<List<Transaction>>
  fun observePendingNotifications(): Flow<List<PendingNotification>>
  fun observePendingCount(): Flow<Int>

  suspend fun ensureSeeded(): AppResult<Unit>
  suspend fun saveTransaction(transaction: Transaction): AppResult<Long>
  suspend fun saveTransactionOrInstallments(
    base: Transaction,
    totalCents: Long,
    installmentCount: Int,
    cardId: Long?,
  ): AppResult<Int>
  suspend fun togglePaidStatus(transactionId: Long, isPaid: Boolean): AppResult<Unit>
  suspend fun deleteTransaction(transactionId: Long): AppResult<Transaction?>
  suspend fun restoreDeletedTransaction(transaction: Transaction): AppResult<Long>

  suspend fun saveCategory(category: Category): AppResult<Long>
  suspend fun updateCategoryBudget(categoryId: Long, budgetCents: Long): AppResult<Unit>

  suspend fun saveWalletAccount(account: WalletAccount): AppResult<Long>
  suspend fun deleteWalletAccount(accountId: Long): AppResult<Unit>

  suspend fun saveCreditCard(card: CreditCard): AppResult<Long>
  suspend fun deleteCreditCard(cardId: Long): AppResult<Unit>
  suspend fun payCardInvoice(
    cardId: Long,
    year: Int,
    month: Int,
    paidFromAccountId: Long?,
  ): AppResult<Unit>

  suspend fun saveSavingsGoal(goal: SavingsGoal): AppResult<Long>
  suspend fun contributeToGoal(
    goalId: Long,
    amountCents: Long,
    fromAccountId: Long? = null,
  ): AppResult<Unit>
  suspend fun deleteSavingsGoal(goalId: Long): AppResult<Unit>

  suspend fun enqueueNotification(pending: PendingNotification): AppResult<Boolean>
  suspend fun updatePendingNotification(pending: PendingNotification): AppResult<Unit>
  suspend fun approvePendingNotification(
    pendingId: Long,
    overrideTransaction: Transaction? = null,
  ): AppResult<Long>
  suspend fun dismissPendingNotification(pendingId: Long): AppResult<Unit>

  suspend fun getActiveRemindersOnce(): List<Transaction>
  suspend fun getCategoriesOnce(): List<Category>
  suspend fun getTransactionsInMonthOnce(year: Int, month: Int): List<Transaction>

  suspend fun createBackupPayload(): AppResult<BackupPayload>
  suspend fun restoreFromBackupPayload(payload: BackupPayload): AppResult<Int>

  /** Apaga todos os dados locais e volta ao seed de instalação nova. */
  suspend fun resetAllData(): AppResult<Unit>
}

class RoomFinanceRepository(
  private val categoryDao: CategoryDao,
  private val walletAccountDao: WalletAccountDao,
  private val creditCardDao: CreditCardDao,
  private val savingsGoalDao: SavingsGoalDao,
  private val transactionDao: TransactionDao,
  private val pendingDao: PendingNotificationDao,
  private val atomicDao: AtomicFinanceDao,
) : FinanceRepository {

  private val seedMutex = Mutex()

  override fun observeCategories(): Flow<List<Category>> =
    categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

  override fun observeWalletAccounts(): Flow<List<WalletAccount>> =
    walletAccountDao.observeAll().map { list -> list.map { it.toDomain() } }

  override fun observeCreditCards(): Flow<List<CreditCard>> =
    creditCardDao.observeAll().map { list -> list.map { it.toDomain() } }

  override fun observeSavingsGoals(): Flow<List<SavingsGoal>> =
    savingsGoalDao.observeAll().map { list -> list.map { it.toDomain() } }

  override fun observeAllTransactions(): Flow<List<Transaction>> =
    transactionDao.observeAll().map { list -> list.map { it.toDomain() } }

  override fun observeTransactionsInMonth(year: Int, month: Int): Flow<List<Transaction>> {
    val (start, end) = DateUtils.monthBoundsMillis(year, month)
    return transactionDao.observeInRange(start, end).map { list -> list.map { it.toDomain() } }
  }

  override fun observeUpcomingDueTransactions(): Flow<List<Transaction>> =
    transactionDao.observeUpcomingDue().map { list -> list.map { it.toDomain() } }

  override fun observePendingNotifications(): Flow<List<PendingNotification>> =
    pendingDao.observeAll().map { list -> list.map { it.toDomain() } }

  override fun observePendingCount(): Flow<Int> = pendingDao.observeCount()

  override suspend fun ensureSeeded(): AppResult<Unit> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Falha ao inicializar dados padrao.", it) }) {
      seedMutex.withLock {
        if (categoryDao.count() == 0) {
          categoryDao.insertAll(FinanceDatabase.defaultCategories)
        }
        if (walletAccountDao.count() == 0) {
          walletAccountDao.insertAll(FinanceDatabase.defaultAccounts)
        }
      }
    }

  override suspend fun saveTransaction(transaction: Transaction): AppResult<Long> {
    val cleanTitle = InputSanitizer.sanitizeTitle(transaction.title)
    if (cleanTitle.isBlank()) {
      return AppResult.Error(AppError.Validation(ValidationField.TITLE))
    }
    if (transaction.amountCents <= 0L) {
      return AppResult.Error(AppError.Validation(ValidationField.AMOUNT))
    }

    ensureSeeded()
    val sanitized = transaction.copy(
      title = cleanTitle,
      notes = InputSanitizer.sanitizeNotes(transaction.notes),
      reminderDaysBefore = transaction.reminderDaysBefore.coerceIn(0, 30),
    )

    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao salvar transacao.", it) }) {
      transactionDao.insert(sanitized.toEntity())
    }
  }

  override suspend fun saveTransactionOrInstallments(
    base: Transaction,
    totalCents: Long,
    installmentCount: Int,
    cardId: Long?,
  ): AppResult<Int> {
    val cleanTitle = InputSanitizer.sanitizeTitle(base.title)
    if (cleanTitle.isBlank()) {
      return AppResult.Error(AppError.Validation(ValidationField.TITLE))
    }
    if (totalCents <= 0L) {
      return AppResult.Error(AppError.Validation(ValidationField.AMOUNT))
    }

    ensureSeeded()
    val sanitizedBase = base.copy(
      title = cleanTitle,
      notes = InputSanitizer.sanitizeNotes(base.notes),
      reminderDaysBefore = base.reminderDaysBefore.coerceIn(0, 30),
    )

    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao salvar parcelamento.", it) }) {
      val card = if (sanitizedBase.type == TransactionType.EXPENSE && cardId != null) {
        creditCardDao.getByIdOnce(cardId)?.toDomain()
      } else {
        null
      }

      val isSingleEditableNoCardSplit = installmentCount <= 1 && card == null
      if (isSingleEditableNoCardSplit) {
        transactionDao.insert(sanitizedBase.copy(amountCents = totalCents, cardId = null).toEntity())
        1
      } else {
        val items = InstallmentCalculator.buildTransactions(
          base = sanitizedBase,
          totalCents = totalCents,
          installmentCount = installmentCount,
          card = card,
        )
        transactionDao.insertAll(items.map { it.toEntity() }).size
      }
    }
  }

  override suspend fun togglePaidStatus(transactionId: Long, isPaid: Boolean): AppResult<Unit> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao atualizar pagamento.", it) }) {
      transactionDao.updatePaidStatus(transactionId, isPaid)
    }

  override suspend fun deleteTransaction(transactionId: Long): AppResult<Transaction?> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao excluir transacao.", it) }) {
      val existing = transactionDao.getByIdOnce(transactionId)?.toDomain()
      transactionDao.deleteById(transactionId)
      existing
    }

  override suspend fun restoreDeletedTransaction(transaction: Transaction): AppResult<Long> =
    saveTransaction(transaction.copy(id = 0L))

  override suspend fun saveCategory(category: Category): AppResult<Long> {
    val cleanName = InputSanitizer.sanitizeTitle(category.name)
    if (cleanName.isBlank()) {
      return AppResult.Error(AppError.Validation(ValidationField.TITLE))
    }
    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao salvar categoria.", it) }) {
      categoryDao.upsert(category.copy(name = cleanName).toEntity())
    }
  }

  override suspend fun updateCategoryBudget(categoryId: Long, budgetCents: Long): AppResult<Unit> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao atualizar orcamento.", it) }) {
      categoryDao.updateMonthlyBudget(categoryId, budgetCents.coerceAtLeast(0L))
    }

  override suspend fun saveWalletAccount(account: WalletAccount): AppResult<Long> {
    val cleanName = InputSanitizer.sanitizeTitle(account.name)
    if (cleanName.isBlank()) {
      return AppResult.Error(AppError.Validation(ValidationField.TITLE))
    }
    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao salvar conta.", it) }) {
      walletAccountDao.insert(account.copy(name = cleanName).toEntity())
    }
  }

  override suspend fun deleteWalletAccount(accountId: Long): AppResult<Unit> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao excluir conta.", it) }) {
      transactionDao.clearAccountReference(accountId)
      walletAccountDao.deleteById(accountId)
    }

  override suspend fun saveCreditCard(card: CreditCard): AppResult<Long> {
    val cleanName = InputSanitizer.sanitizeTitle(card.name)
    if (cleanName.isBlank()) {
      return AppResult.Error(AppError.Validation(ValidationField.TITLE))
    }
    if (card.limitCents <= 0L) {
      return AppResult.Error(AppError.Validation(ValidationField.AMOUNT))
    }
    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao salvar cartao.", it) }) {
      creditCardDao.insert(
        card.copy(
          name = cleanName,
          closingDay = card.closingDay.coerceIn(1, 28),
          dueDay = card.dueDay.coerceIn(1, 28),
        ).toEntity(),
      )
    }
  }

  override suspend fun deleteCreditCard(cardId: Long): AppResult<Unit> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao excluir cartao.", it) }) {
      transactionDao.clearCardReference(cardId)
      creditCardDao.deleteById(cardId)
    }

  override suspend fun payCardInvoice(
    cardId: Long,
    year: Int,
    month: Int,
    paidFromAccountId: Long?,
  ): AppResult<Unit> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao pagar fatura do cartao.", it) }) {
      val (start, end) = DateUtils.monthBoundsMillis(year, month)
      transactionDao.markCardInvoicePaid(cardId, start, end, paidFromAccountId)
    }

  override suspend fun saveSavingsGoal(goal: SavingsGoal): AppResult<Long> {
    val cleanTitle = InputSanitizer.sanitizeTitle(goal.title)
    if (cleanTitle.isBlank()) {
      return AppResult.Error(AppError.Validation(ValidationField.TITLE))
    }
    if (goal.targetCents <= 0L) {
      return AppResult.Error(AppError.Validation(ValidationField.AMOUNT))
    }
    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao salvar meta.", it) }) {
      savingsGoalDao.insert(
        goal.copy(
          title = cleanTitle,
          savedCents = goal.savedCents.coerceAtLeast(0L),
        ).toEntity(),
      )
    }
  }

  override suspend fun contributeToGoal(
    goalId: Long,
    amountCents: Long,
    fromAccountId: Long?,
  ): AppResult<Unit> {
    if (amountCents <= 0L) {
      return AppResult.Error(AppError.Validation(ValidationField.AMOUNT))
    }
    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao registrar aporte na meta.", it) }) {
      ensureSeeded()
      val goal = savingsGoalDao.getByIdOnce(goalId)
        ?: throw IllegalStateException("Goal not found")
      val reserveTx = if (fromAccountId != null) {
        val fallbackCatId = categoryDao.getAllOnce().firstOrNull()?.id ?: 8L
        Transaction(
          title = InputSanitizer.sanitizeTitle("Reserva: ${goal.title}"),
          amountCents = amountCents,
          type = TransactionType.EXPENSE,
          categoryId = fallbackCatId,
          accountId = fromAccountId,
          dateMillis = System.currentTimeMillis(),
          isPaid = true,
          notes = "Aporte para meta financeira",
        ).toEntity()
      } else {
        null
      }
      atomicDao.contributeToGoalAtomically(
        goalId = goalId,
        amountCents = amountCents,
        goalDao = savingsGoalDao,
        reserveExpenseTx = reserveTx,
        transactionDao = transactionDao,
      )
    }
  }

  override suspend fun deleteSavingsGoal(goalId: Long): AppResult<Unit> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao excluir meta.", it) }) {
      savingsGoalDao.deleteById(goalId)
    }

  override suspend fun enqueueNotification(pending: PendingNotification): AppResult<Boolean> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao enfileirar notificacao.", it) }) {
      ensureSeeded()
      val rowId = pendingDao.insertIfUnique(pending.toEntity())
      rowId != -1L
    }

  override suspend fun updatePendingNotification(pending: PendingNotification): AppResult<Unit> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao atualizar notificacao pendente.", it) }) {
      val cleanTitle = InputSanitizer.sanitizeTitle(pending.title).ifBlank { "Lançamento ${pending.appDisplayName}" }
      val cleanSnippet = InputSanitizer.sanitizeNotificationSnippet(pending.snippet)
      pendingDao.update(
        pending.copy(
          title = cleanTitle,
          snippet = cleanSnippet,
        ).toEntity(),
      )
    }

  override suspend fun approvePendingNotification(
    pendingId: Long,
    overrideTransaction: Transaction?,
  ): AppResult<Long> {
    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao aprovar notificacao.", it) }) {
      ensureSeeded()
      val pending = pendingDao.getByIdOnce(pendingId)
        ?: throw IllegalStateException("Pending item not found")

      val defaultAccountId = walletAccountDao.getAllOnce().firstOrNull()?.id
      val txToInsert = if (overrideTransaction != null) {
        val cleanTitle = InputSanitizer.sanitizeTitle(overrideTransaction.title)
        if (cleanTitle.isBlank() || overrideTransaction.amountCents <= 0L) {
          throw IllegalArgumentException("Invalid override transaction")
        }
        overrideTransaction.copy(
          id = 0L,
          title = cleanTitle,
          notes = InputSanitizer.sanitizeNotes(overrideTransaction.notes),
          source = TransactionSource.NOTIFICATION,
          sourceAppName = pending.appDisplayName,
        )
      } else {
        val detectedType = runCatching {
          TransactionType.valueOf(pending.detectedType)
        }.getOrDefault(TransactionType.EXPENSE)
        Transaction(
          id = 0L,
          title = InputSanitizer.sanitizeTitle(pending.title).ifBlank { "Lançamento ${pending.appDisplayName}" },
          amountCents = pending.detectedAmountCents,
          type = detectedType,
          categoryId = pending.suggestedCategoryId,
          accountId = defaultAccountId,
          dateMillis = pending.receivedAtMillis,
          dueDateMillis = null,
          recurrence = RecurrenceType.NONE,
          isPaid = true,
          reminderEnabled = false,
          notes = InputSanitizer.sanitizeNotes(pending.snippet),
          source = TransactionSource.NOTIFICATION,
          sourceAppName = pending.appDisplayName,
        )
      }

      atomicDao.approvePendingToTransaction(
        pendingId = pendingId,
        transaction = txToInsert.toEntity(),
        transactionDao = transactionDao,
        pendingDao = pendingDao,
      )
    }
  }

  override suspend fun dismissPendingNotification(pendingId: Long): AppResult<Unit> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao descartar notificacao.", it) }) {
      pendingDao.deleteById(pendingId)
    }

  override suspend fun getActiveRemindersOnce(): List<Transaction> =
    runCatching { transactionDao.getActiveRemindersOnce().map { it.toDomain() } }
      .getOrElse {
        SafeLogger.w("FinanceRepo", "Falha ao consultar lembretes ativos.", it)
        emptyList()
      }

  override suspend fun getCategoriesOnce(): List<Category> =
    runCatching { categoryDao.getAllOnce().map { it.toDomain() } }
      .getOrElse { emptyList() }

  override suspend fun getTransactionsInMonthOnce(year: Int, month: Int): List<Transaction> =
    runCatching {
      val (start, end) = DateUtils.monthBoundsMillis(year, month)
      transactionDao.getInRangeOnce(start, end).map { it.toDomain() }
    }.getOrElse { emptyList() }

  override suspend fun createBackupPayload(): AppResult<BackupPayload> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao montar backup.", it) }) {
      ensureSeeded()
      val categories = categoryDao.getAllOnce().map {
        BackupCategoryDto(
          id = it.id,
          name = it.name,
          iconKey = it.iconKey,
          colorHex = it.colorHex,
          monthlyBudgetCents = it.monthlyBudgetCents,
        )
      }
      val accounts = walletAccountDao.getAllOnce().map {
        BackupAccountDto(
          id = it.id,
          name = it.name,
          initialBalanceCents = it.initialBalanceCents,
          iconKey = it.iconKey,
          colorHex = it.colorHex,
        )
      }
      val cards = creditCardDao.getAllOnce().map {
        BackupCardDto(
          id = it.id,
          name = it.name,
          limitCents = it.limitCents,
          closingDay = it.closingDay,
          dueDay = it.dueDay,
          colorHex = it.colorHex,
        )
      }
      val goals = savingsGoalDao.getAllOnce().map {
        BackupGoalDto(
          id = it.id,
          title = it.title,
          targetCents = it.targetCents,
          savedCents = it.savedCents,
          deadlineMillis = it.deadlineMillis,
          colorHex = it.colorHex,
        )
      }
      val transactions = transactionDao.getAllOnce().map {
        BackupTransactionDto(
          id = it.id,
          title = it.title,
          amountCents = it.amountCents,
          type = it.type,
          categoryId = it.categoryId,
          accountId = it.accountId,
          cardId = it.cardId,
          dateMillis = it.dateMillis,
          dueDateMillis = it.dueDateMillis,
          recurrence = it.recurrence,
          isPaid = it.isPaid,
          reminderDaysBefore = it.reminderDaysBefore,
          reminderEnabled = it.reminderEnabled,
          notes = it.notes,
          source = it.source,
          sourceAppName = it.sourceAppName,
          installmentGroupId = it.installmentGroupId,
          installmentIndex = it.installmentIndex,
          installmentTotal = it.installmentTotal,
        )
      }
      BackupPayload(
        schemaVersion = 2,
        exportedAtMillis = System.currentTimeMillis(),
        categories = categories,
        transactions = transactions,
        accounts = accounts,
        cards = cards,
        goals = goals,
      )
    }

  override suspend fun restoreFromBackupPayload(payload: BackupPayload): AppResult<Int> {
    if (payload.schemaVersion !in 1..2 || payload.categories.isEmpty()) {
      return AppResult.Error(AppError.BackupCorrupted)
    }

    val categoryIds = payload.categories.map { it.id }.toSet()
    val validCategories = payload.categories.map { dto ->
      Category(
        id = dto.id,
        name = InputSanitizer.sanitizeTitle(dto.name).ifBlank { "Categoria" },
        iconKey = dto.iconKey,
        colorHex = dto.colorHex,
        monthlyBudgetCents = dto.monthlyBudgetCents.coerceAtLeast(0L),
      ).toEntity()
    }
    val fallbackCategoryId = validCategories.first().id

    val validAccounts = if (payload.accounts.isNotEmpty()) {
      payload.accounts.map { dto ->
        WalletAccount(
          id = dto.id,
          name = InputSanitizer.sanitizeTitle(dto.name).ifBlank { "Conta" },
          initialBalanceCents = dto.initialBalanceCents,
          iconKey = dto.iconKey,
          colorHex = dto.colorHex,
        ).toEntity()
      }
    } else {
      FinanceDatabase.defaultAccounts
    }
    val accountIds = validAccounts.map { it.id }.toSet()

    val validCards = payload.cards
      .filter { it.limitCents > 0L && it.name.isNotBlank() }
      .map { dto ->
        CreditCard(
          id = dto.id,
          name = InputSanitizer.sanitizeTitle(dto.name),
          limitCents = dto.limitCents,
          closingDay = dto.closingDay.coerceIn(1, 28),
          dueDay = dto.dueDay.coerceIn(1, 28),
          colorHex = dto.colorHex,
        ).toEntity()
      }
    val cardIds = validCards.map { it.id }.toSet()

    val validGoals = payload.goals
      .filter { it.targetCents > 0L && it.title.isNotBlank() }
      .map { dto ->
        SavingsGoal(
          id = dto.id,
          title = InputSanitizer.sanitizeTitle(dto.title),
          targetCents = dto.targetCents,
          savedCents = dto.savedCents.coerceAtLeast(0L),
          deadlineMillis = dto.deadlineMillis,
          colorHex = dto.colorHex,
        ).toEntity()
      }

    val validTransactions = payload.transactions
      .filter { it.amountCents > 0L && it.title.isNotBlank() }
      .map { dto ->
        Transaction(
          id = dto.id,
          title = InputSanitizer.sanitizeTitle(dto.title),
          amountCents = dto.amountCents,
          type = runCatching { TransactionType.valueOf(dto.type) }.getOrDefault(TransactionType.EXPENSE),
          categoryId = if (dto.categoryId in categoryIds) dto.categoryId else fallbackCategoryId,
          accountId = dto.accountId?.takeIf { it in accountIds },
          cardId = dto.cardId?.takeIf { it in cardIds },
          dateMillis = dto.dateMillis,
          dueDateMillis = dto.dueDateMillis,
          recurrence = runCatching { RecurrenceType.valueOf(dto.recurrence) }
            .getOrDefault(RecurrenceType.NONE),
          isPaid = dto.isPaid,
          reminderDaysBefore = dto.reminderDaysBefore.coerceIn(0, 30),
          reminderEnabled = dto.reminderEnabled,
          notes = InputSanitizer.sanitizeNotes(dto.notes),
          source = runCatching { TransactionSource.valueOf(dto.source) }
            .getOrDefault(TransactionSource.MANUAL),
          sourceAppName = dto.sourceAppName,
          installmentGroupId = dto.installmentGroupId,
          installmentIndex = dto.installmentIndex.coerceAtLeast(1),
          installmentTotal = dto.installmentTotal.coerceAtLeast(1),
        ).toEntity()
      }

    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro na restauracao atomica.", it) }) {
      atomicDao.replaceAllFromBackupV2(
        categories = validCategories,
        accounts = validAccounts,
        cards = validCards,
        goals = validGoals,
        transactions = validTransactions,
        categoryDao = categoryDao,
        accountDao = walletAccountDao,
        cardDao = creditCardDao,
        goalDao = savingsGoalDao,
        transactionDao = transactionDao,
      )
      validTransactions.size
    }
  }

  override suspend fun resetAllData(): AppResult<Unit> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao resetar dados locais.", it) }) {
      seedMutex.withLock {
        atomicDao.resetAllToSeed(
          defaultCategories = FinanceDatabase.defaultCategories,
          defaultAccounts = FinanceDatabase.defaultAccounts,
          categoryDao = categoryDao,
          accountDao = walletAccountDao,
          cardDao = creditCardDao,
          goalDao = savingsGoalDao,
          transactionDao = transactionDao,
          pendingDao = pendingDao,
        )
      }
    }
}
