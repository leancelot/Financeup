package com.example.core.repository

import com.example.core.database.AtomicFinanceDao
import com.example.core.database.CategoryDao
import com.example.core.database.FinanceDatabase
import com.example.core.database.PendingNotificationDao
import com.example.core.database.TransactionDao
import com.example.core.database.toEntity
import com.example.core.model.BackupCategoryDto
import com.example.core.model.BackupPayload
import com.example.core.model.BackupTransactionDto
import com.example.core.model.Category
import com.example.core.model.PendingNotification
import com.example.core.model.RecurrenceType
import com.example.core.model.Transaction
import com.example.core.model.TransactionSource
import com.example.core.result.AppError
import com.example.core.result.AppResult
import com.example.core.result.ValidationField
import com.example.core.result.safeSuspendCall
import com.example.core.security.InputSanitizer
import com.example.core.security.SafeLogger
import com.example.core.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface FinanceRepository {
  fun observeCategories(): Flow<List<Category>>
  fun observeAllTransactions(): Flow<List<Transaction>>
  fun observeTransactionsInMonth(year: Int, month: Int): Flow<List<Transaction>>
  fun observeUpcomingDueTransactions(): Flow<List<Transaction>>
  fun observePendingNotifications(): Flow<List<PendingNotification>>
  fun observePendingCount(): Flow<Int>

  suspend fun ensureSeeded(): AppResult<Unit>
  suspend fun saveTransaction(transaction: Transaction): AppResult<Long>
  suspend fun togglePaidStatus(transactionId: Long, isPaid: Boolean): AppResult<Unit>
  suspend fun deleteTransaction(transactionId: Long): AppResult<Transaction?>
  suspend fun restoreDeletedTransaction(transaction: Transaction): AppResult<Long>
  suspend fun saveCategory(category: Category): AppResult<Long>

  suspend fun enqueueNotification(pending: PendingNotification): AppResult<Boolean>
  suspend fun approvePendingNotification(
    pendingId: Long,
    overrideTransaction: Transaction? = null,
  ): AppResult<Long>
  suspend fun dismissPendingNotification(pendingId: Long): AppResult<Unit>

  suspend fun getActiveRemindersOnce(): List<Transaction>
  suspend fun createBackupPayload(): AppResult<BackupPayload>
  suspend fun restoreFromBackupPayload(payload: BackupPayload): AppResult<Int>
}

class RoomFinanceRepository(
  private val categoryDao: CategoryDao,
  private val transactionDao: TransactionDao,
  private val pendingDao: PendingNotificationDao,
  private val atomicDao: AtomicFinanceDao,
) : FinanceRepository {

  private val seedMutex = Mutex()

  override fun observeCategories(): Flow<List<Category>> =
    categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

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
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Falha ao inicializar categorias.", it) }) {
      seedMutex.withLock {
        if (categoryDao.count() == 0) {
          categoryDao.insertAll(FinanceDatabase.defaultCategories)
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

  override suspend fun enqueueNotification(pending: PendingNotification): AppResult<Boolean> =
    safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao enfileirar notificacao.", it) }) {
      ensureSeeded()
      val rowId = pendingDao.insertIfUnique(pending.toEntity())
      rowId != -1L
    }

  override suspend fun approvePendingNotification(
    pendingId: Long,
    overrideTransaction: Transaction?,
  ): AppResult<Long> {
    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro ao aprovar notificacao.", it) }) {
      ensureSeeded()
      val pending = pendingDao.getByIdOnce(pendingId)
        ?: throw IllegalStateException("Pending item not found")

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
        Transaction(
          id = 0L,
          title = InputSanitizer.sanitizeTitle(pending.title).ifBlank { "Compra ${pending.appDisplayName}" },
          amountCents = pending.detectedAmountCents,
          categoryId = pending.suggestedCategoryId,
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
      val transactions = transactionDao.getAllOnce().map {
        BackupTransactionDto(
          id = it.id,
          title = it.title,
          amountCents = it.amountCents,
          categoryId = it.categoryId,
          dateMillis = it.dateMillis,
          dueDateMillis = it.dueDateMillis,
          recurrence = it.recurrence,
          isPaid = it.isPaid,
          reminderDaysBefore = it.reminderDaysBefore,
          reminderEnabled = it.reminderEnabled,
          notes = it.notes,
          source = it.source,
          sourceAppName = it.sourceAppName,
        )
      }
      BackupPayload(
        schemaVersion = 1,
        exportedAtMillis = System.currentTimeMillis(),
        categories = categories,
        transactions = transactions,
      )
    }

  override suspend fun restoreFromBackupPayload(payload: BackupPayload): AppResult<Int> {
    if (payload.schemaVersion != 1 || payload.categories.isEmpty()) {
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

    val validTransactions = payload.transactions
      .filter { it.amountCents > 0L && it.title.isNotBlank() }
      .map { dto ->
        Transaction(
          id = dto.id,
          title = InputSanitizer.sanitizeTitle(dto.title),
          amountCents = dto.amountCents,
          categoryId = if (dto.categoryId in categoryIds) dto.categoryId else fallbackCategoryId,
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
        ).toEntity()
      }

    return safeSuspendCall(onErrorLog = { SafeLogger.e("FinanceRepo", "Erro na restauracao atomica.", it) }) {
      atomicDao.replaceAllFromBackup(
        categories = validCategories,
        transactions = validTransactions,
        categoryDao = categoryDao,
        transactionDao = transactionDao,
      )
      validTransactions.size
    }
  }
}
