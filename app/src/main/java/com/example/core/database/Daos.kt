package com.example.core.database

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
  suspend fun insertAll(entities: List<TransactionEntity>)

  @Update
  suspend fun update(entity: TransactionEntity)

  @Query("UPDATE transactions SET isPaid = :isPaid WHERE id = :id")
  suspend fun updatePaidStatus(id: Long, isPaid: Boolean)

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
  suspend fun replaceAllFromBackup(
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity>,
    categoryDao: CategoryDao,
    transactionDao: TransactionDao,
  ) {
    transactionDao.deleteAll()
    categoryDao.insertAll(categories)
    transactionDao.insertAll(transactions)
  }
}
