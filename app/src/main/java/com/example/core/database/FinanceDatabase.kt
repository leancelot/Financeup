package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    CategoryEntity::class,
    TransactionEntity::class,
    PendingNotificationEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class FinanceDatabase : RoomDatabase() {
  abstract fun categoryDao(): CategoryDao
  abstract fun transactionDao(): TransactionDao
  abstract fun pendingNotificationDao(): PendingNotificationDao
  abstract fun atomicFinanceDao(): AtomicFinanceDao

  companion object {
    private const val DB_NAME = "financeup_db"

    @Volatile
    private var instance: FinanceDatabase? = null

    fun getInstance(context: Context): FinanceDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          FinanceDatabase::class.java,
          DB_NAME,
        )
          .fallbackToDestructiveMigrationOnDowngrade(true)
          .build()
          .also { instance = it }
      }
    }

    val defaultCategories: List<CategoryEntity> = listOf(
      CategoryEntity(id = 1L, name = "Alimentação", iconKey = "restaurant", colorHex = 0xFFA8DFD0, monthlyBudgetCents = 120000L),
      CategoryEntity(id = 2L, name = "Moradia", iconKey = "home", colorHex = 0xFFC8BFE7, monthlyBudgetCents = 250000L),
      CategoryEntity(id = 3L, name = "Transporte", iconKey = "directions_car", colorHex = 0xFFA9D2F5, monthlyBudgetCents = 60000L),
      CategoryEntity(id = 4L, name = "Saúde", iconKey = "medical_services", colorHex = 0xFFF4BBD3, monthlyBudgetCents = 50000L),
      CategoryEntity(id = 5L, name = "Lazer", iconKey = "celebration", colorHex = 0xFFF7C6B3, monthlyBudgetCents = 45000L),
      CategoryEntity(id = 6L, name = "Assinaturas", iconKey = "subscriptions", colorHex = 0xFFD2C7F2, monthlyBudgetCents = 25000L),
      CategoryEntity(id = 7L, name = "Contas e Boletos", iconKey = "receipt_long", colorHex = 0xFFE6D5B8, monthlyBudgetCents = 90000L),
      CategoryEntity(id = 8L, name = "Outros", iconKey = "category", colorHex = 0xFFBFE3DB, monthlyBudgetCents = 40000L),
    )
  }
}
