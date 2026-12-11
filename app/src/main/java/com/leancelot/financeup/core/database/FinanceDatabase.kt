package com.leancelot.financeup.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    CategoryEntity::class,
    TransactionEntity::class,
    PendingNotificationEntity::class,
    WalletAccountEntity::class,
    CreditCardEntity::class,
    SavingsGoalEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class FinanceDatabase : RoomDatabase() {
  abstract fun categoryDao(): CategoryDao
  abstract fun transactionDao(): TransactionDao
  abstract fun pendingNotificationDao(): PendingNotificationDao
  abstract fun walletAccountDao(): WalletAccountDao
  abstract fun creditCardDao(): CreditCardDao
  abstract fun savingsGoalDao(): SavingsGoalDao
  abstract fun atomicFinanceDao(): AtomicFinanceDao

  companion object {
    private const val DB_NAME = "financeup_db"

    @Volatile
    private var instance: FinanceDatabase? = null

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `wallet_accounts` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `name` TEXT NOT NULL,
            `initialBalanceCents` INTEGER NOT NULL,
            `iconKey` TEXT NOT NULL,
            `colorHex` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `credit_cards` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `name` TEXT NOT NULL,
            `limitCents` INTEGER NOT NULL,
            `closingDay` INTEGER NOT NULL,
            `dueDay` INTEGER NOT NULL,
            `colorHex` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `savings_goals` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `title` TEXT NOT NULL,
            `targetCents` INTEGER NOT NULL,
            `savedCents` INTEGER NOT NULL,
            `deadlineMillis` INTEGER,
            `colorHex` INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `type` TEXT NOT NULL DEFAULT 'EXPENSE'")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `accountId` INTEGER")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `cardId` INTEGER")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `installmentGroupId` TEXT")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `installmentIndex` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `installmentTotal` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_cardId` ON `transactions` (`cardId`)")
        db.execSQL("ALTER TABLE `pending_notifications` ADD COLUMN `detectedType` TEXT NOT NULL DEFAULT 'EXPENSE'")
        db.execSQL(
          """
          INSERT INTO `categories` (`name`, `iconKey`, `colorHex`, `monthlyBudgetCents`)
          SELECT 'Receitas', 'payments', 4289257424, 0
          WHERE NOT EXISTS (SELECT 1 FROM `categories` WHERE `name` = 'Receitas')
          """.trimIndent(),
        )
      }
    }

    fun getInstance(context: Context): FinanceDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          FinanceDatabase::class.java,
          DB_NAME,
        )
          .addMigrations(MIGRATION_1_2)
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
      CategoryEntity(id = 9L, name = "Receitas", iconKey = "payments", colorHex = 0xFFA8DFD0, monthlyBudgetCents = 0L),
    )

    val defaultAccounts: List<WalletAccountEntity> = listOf(
      WalletAccountEntity(id = 1L, name = "Conta Principal", initialBalanceCents = 0L, iconKey = "account_balance_wallet", colorHex = 0xFFA8DFD0),
      WalletAccountEntity(id = 2L, name = "Caixa Econômica", initialBalanceCents = 0L, iconKey = "account_balance", colorHex = 0xFFA9D2F5),
      WalletAccountEntity(id = 3L, name = "Nubank", initialBalanceCents = 0L, iconKey = "savings", colorHex = 0xFFC8BFE7),
    )
  }
}
