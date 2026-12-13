package com.leancelot.financeup.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
  @Query("SELECT * FROM categories ORDER BY id ASC")
  fun observeAll(): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM categories ORDER BY id ASC")
  suspend fun getAllOnce(): List<CategoryEntity>

  @Query("SELECT COUNT(*) FROM categories")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(categories: List<CategoryEntity>): List<Long>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(category: CategoryEntity): Long

  @Query("UPDATE categories SET monthlyBudgetCents = :budgetCents WHERE id = :id")
  suspend fun updateMonthlyBudget(id: Long, budgetCents: Long)

  @Query("DELETE FROM categories")
  suspend fun deleteAll()
}

@Dao
interface WalletAccountDao {
  @Query("SELECT * FROM wallet_accounts ORDER BY id ASC")
  fun observeAll(): Flow<List<WalletAccountEntity>>

  @Query("SELECT * FROM wallet_accounts ORDER BY id ASC")
  suspend fun getAllOnce(): List<WalletAccountEntity>

  @Query("SELECT COUNT(*) FROM wallet_accounts")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: WalletAccountEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entities: List<WalletAccountEntity>): List<Long>

  @Query("DELETE FROM wallet_accounts WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM wallet_accounts")
  suspend fun deleteAll()
}

@Dao
interface CreditCardDao {
  @Query("SELECT * FROM credit_cards ORDER BY id ASC")
  fun observeAll(): Flow<List<CreditCardEntity>>

  @Query("SELECT * FROM credit_cards ORDER BY id ASC")
  suspend fun getAllOnce(): List<CreditCardEntity>

  @Query("SELECT * FROM credit_cards WHERE id = :id LIMIT 1")
  suspend fun getByIdOnce(id: Long): CreditCardEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: CreditCardEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entities: List<CreditCardEntity>): List<Long>

  @Query("DELETE FROM credit_cards WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM credit_cards")
  suspend fun deleteAll()
}

@Dao
interface SavingsGoalDao {
  @Query("SELECT * FROM savings_goals ORDER BY id ASC")
  fun observeAll(): Flow<List<SavingsGoalEntity>>

  @Query("SELECT * FROM savings_goals ORDER BY id ASC")
  suspend fun getAllOnce(): List<SavingsGoalEntity>

  @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
  suspend fun getByIdOnce(id: Long): SavingsGoalEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: SavingsGoalEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entities: List<SavingsGoalEntity>): List<Long>

  @Query("UPDATE savings_goals SET savedCents = savedCents + :deltaCents WHERE id = :goalId")
  suspend fun addContribution(goalId: Long, deltaCents: Long)

  @Query("DELETE FROM savings_goals WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM savings_goals")
  suspend fun deleteAll()
}

@Dao
interface TransactionDao {
  @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
  fun observeAll(): Flow<List<TransactionEntity>>

  @Query(
    "SELECT * FROM transactions WHERE dateMillis BETWEEN :startMillis AND :endMillis ORDER BY dateMillis DESC, id DESC"
  )
  fun observeInRange(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>

  @Query(
    "SELECT * FROM transactions WHERE dateMillis BETWEEN :startMillis AND :endMillis ORDER BY dateMillis DESC, id DESC"
  )
  suspend fun getInRangeOnce(startMillis: Long, endMillis: Long): List<TransactionEntity>

  @Query(
    "SELECT * FROM transactions WHERE isPaid = 0 AND dueDateMillis IS NOT NULL ORDER BY dueDateMillis ASC"
  )
  fun observeUpcomingDue(): Flow<List<TransactionEntity>>

  @Query(
    "SELECT * FROM transactions WHERE isPaid = 0 AND reminderEnabled = 1 AND dueDateMillis IS NOT NULL"
  )
  suspend fun getActiveRemindersOnce(): List<TransactionEntity>

  @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
  suspend fun getAllOnce(): List<TransactionEntity>

  @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
  suspend fun getByIdOnce(id: Long): TransactionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: TransactionEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entities: List<TransactionEntity>): List<Long>

  @Update
  suspend fun update(entity: TransactionEntity)

  @Query("UPDATE transactions SET isPaid = :isPaid WHERE id = :id")
  suspend fun updatePaidStatus(id: Long, isPaid: Boolean)

  @Query(
    "UPDATE transactions SET isPaid = 1, accountId = :paidFromAccountId WHERE cardId = :cardId AND dateMillis BETWEEN :startMillis AND :endMillis AND isPaid = 0"
  )
  suspend fun markCardInvoicePaid(
    cardId: Long,
    startMillis: Long,
    endMillis: Long,
    paidFromAccountId: Long?,
  )

  @Query("UPDATE transactions SET accountId = NULL WHERE accountId = :accountId")
  suspend fun clearAccountReference(accountId: Long)

  @Query("UPDATE transactions SET cardId = NULL WHERE cardId = :cardId")
  suspend fun clearCardReference(cardId: Long)

  @Query("DELETE FROM transactions WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM transactions")
  suspend fun deleteAll()
}

@Dao
interface PendingNotificationDao {
  @Query("SELECT * FROM pending_notifications ORDER BY receivedAtMillis DESC, id DESC")
  fun observeAll(): Flow<List<PendingNotificationEntity>>

  @Query("SELECT COUNT(*) FROM pending_notifications")
  fun observeCount(): Flow<Int>

  @Query("SELECT * FROM pending_notifications WHERE id = :id LIMIT 1")
  suspend fun getByIdOnce(id: Long): PendingNotificationEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIfUnique(entity: PendingNotificationEntity): Long

  @Update
  suspend fun update(entity: PendingNotificationEntity)

  @Query("DELETE FROM pending_notifications WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM pending_notifications")
  suspend fun clearAll()
}

@Dao
interface AtomicFinanceDao {
  @Transaction
  suspend fun approvePendingToTransaction(
    pendingId: Long,
    transaction: TransactionEntity,
    transactionDao: TransactionDao,
    pendingDao: PendingNotificationDao,
  ): Long {
    val insertedId = transactionDao.insert(transaction)
    pendingDao.deleteById(pendingId)
    return insertedId
  }

  @Transaction
  suspend fun replaceAllFromBackupV2(
    categories: List<CategoryEntity>,
    accounts: List<WalletAccountEntity>,
    cards: List<CreditCardEntity>,
    goals: List<SavingsGoalEntity>,
    transactions: List<TransactionEntity>,
    categoryDao: CategoryDao,
    accountDao: WalletAccountDao,
    cardDao: CreditCardDao,
    goalDao: SavingsGoalDao,
    transactionDao: TransactionDao,
  ) {
    transactionDao.deleteAll()
    goalDao.deleteAll()
    cardDao.deleteAll()
    accountDao.deleteAll()
    categoryDao.insertAll(categories)
    accountDao.insertAll(accounts)
    cardDao.insertAll(cards)
    goalDao.insertAll(goals)
    transactionDao.insertAll(transactions)
  }

  /**
   * Reset completo: apaga todos os dados do usuário e recria o seed
   * padrão (categorias e contas) na mesma transação.
   */
  @Transaction
  suspend fun resetAllToSeed(
    defaultCategories: List<CategoryEntity>,
    defaultAccounts: List<WalletAccountEntity>,
    categoryDao: CategoryDao,
    accountDao: WalletAccountDao,
    cardDao: CreditCardDao,
    goalDao: SavingsGoalDao,
    transactionDao: TransactionDao,
    pendingDao: PendingNotificationDao,
  ) {
    transactionDao.deleteAll()
    pendingDao.clearAll()
    goalDao.deleteAll()
    cardDao.deleteAll()
    accountDao.deleteAll()
    categoryDao.deleteAll()
    categoryDao.insertAll(defaultCategories)
    accountDao.insertAll(defaultAccounts)
  }

  @Transaction
  suspend fun contributeToGoalAtomically(
    goalId: Long,
    amountCents: Long,
    goalDao: SavingsGoalDao,
    reserveExpenseTx: TransactionEntity?,
    transactionDao: TransactionDao,
  ) {
    goalDao.addContribution(goalId, amountCents)
    if (reserveExpenseTx != null) {
      transactionDao.insert(reserveExpenseTx)
    }
  }
}
