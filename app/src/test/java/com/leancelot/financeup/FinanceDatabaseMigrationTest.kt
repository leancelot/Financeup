package com.leancelot.financeup

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.leancelot.financeup.core.database.FinanceDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Rede de segurança da migração 1→2: cria o banco no formato da versão 1
 * (categorias, transações e pendências sem as colunas novas), popula com
 * dados reais e roda a migração de produção, conferindo que nada se perde
 * e que as tabelas/colunas novas nascem com os padrões esperados.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinanceDatabaseMigrationTest {

  private lateinit var context: Context
  private val helpers = mutableListOf<SupportSQLiteOpenHelper>()

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    context.deleteDatabase(DB_NAME)
  }

  @After
  fun tearDown() {
    helpers.forEach { it.close() }
    context.deleteDatabase(DB_NAME)
  }

  private fun openHelper(version: Int): SupportSQLiteOpenHelper {
    val callback = object : SupportSQLiteOpenHelper.Callback(version) {
      override fun onCreate(db: SupportSQLiteDatabase) {
        if (version == 1) createVersion1Schema(db)
      }

      override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion == 1 && newVersion == 2) {
          FinanceDatabase.MIGRATION_1_2.migrate(db)
        }
      }
    }
    val config = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(DB_NAME)
      .callback(callback)
      .build()
    return FrameworkSQLiteOpenHelperFactory().create(config).also { helpers += it }
  }

  private fun createVersion1Schema(db: SupportSQLiteDatabase) {
    db.execSQL(
      "CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`name` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `colorHex` INTEGER NOT NULL, " +
        "`monthlyBudgetCents` INTEGER NOT NULL)",
    )
    db.execSQL(
      "CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`title` TEXT NOT NULL, `amountCents` INTEGER NOT NULL, `categoryId` INTEGER NOT NULL, " +
        "`dateMillis` INTEGER NOT NULL, `dueDateMillis` INTEGER, `recurrence` TEXT NOT NULL, " +
        "`isPaid` INTEGER NOT NULL, `reminderDaysBefore` INTEGER NOT NULL, " +
        "`reminderEnabled` INTEGER NOT NULL, `notes` TEXT NOT NULL, `source` TEXT NOT NULL, " +
        "`sourceAppName` TEXT, FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) " +
        "ON UPDATE NO ACTION ON DELETE RESTRICT )",
    )
    db.execSQL(
      "CREATE TABLE IF NOT EXISTS `pending_notifications` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "`packageName` TEXT NOT NULL, `appDisplayName` TEXT NOT NULL, `title` TEXT NOT NULL, " +
        "`snippet` TEXT NOT NULL, `detectedAmountCents` INTEGER NOT NULL, " +
        "`suggestedCategoryId` INTEGER NOT NULL, `receivedAtMillis` INTEGER NOT NULL, " +
        "`dedupKey` TEXT NOT NULL)",
    )
    db.execSQL(
      "CREATE UNIQUE INDEX IF NOT EXISTS `index_pending_notifications_dedupKey` " +
        "ON `pending_notifications` (`dedupKey`)",
    )
  }

  private fun SupportSQLiteDatabase.queryStrings(sql: String): List<String> {
    val values = mutableListOf<String>()
    query(sql).use { cursor ->
      while (cursor.moveToNext()) values += cursor.getString(0) ?: "null"
    }
    return values
  }

  @Test
  fun `migracao 1 para 2 preserva dados e cria tabelas e colunas novas`() {
    // Banco v1 com dados do usuário.
    val v1 = openHelper(1).writableDatabase
    v1.execSQL(
      "INSERT INTO categories (id, name, iconKey, colorHex, monthlyBudgetCents) " +
        "VALUES (1, 'Alimentação', 'restaurant', 4289257424, 120000)",
    )
    v1.execSQL(
      "INSERT INTO transactions (id, title, amountCents, categoryId, dateMillis, dueDateMillis, " +
        "recurrence, isPaid, reminderDaysBefore, reminderEnabled, notes, source, sourceAppName) " +
        "VALUES (1, 'Mercado', 15000, 1, 1700000000000, NULL, 'NONE', 1, 1, 0, '', 'MANUAL', NULL)",
    )
    v1.execSQL(
      "INSERT INTO pending_notifications (id, packageName, appDisplayName, title, snippet, " +
        "detectedAmountCents, suggestedCategoryId, receivedAtMillis, dedupKey) " +
        "VALUES (1, 'com.nu.production', 'Nubank', 'Compra', 'R$ 50,00', 5000, 1, 1700000000000, 'chave-1')",
    )
    helpers.forEach { it.close() }
    helpers.clear()

    // Reabrir como v2 dispara a migração de produção.
    val v2 = openHelper(2).writableDatabase

    // Dados antigos preservados, com padrões nas colunas novas.
    assertEquals(listOf("Mercado"), v2.queryStrings("SELECT title FROM transactions WHERE id = 1"))
    assertEquals(listOf("15000"), v2.queryStrings("SELECT amountCents FROM transactions WHERE id = 1"))
    assertEquals(listOf("EXPENSE"), v2.queryStrings("SELECT type FROM transactions WHERE id = 1"))
    assertEquals(listOf("null"), v2.queryStrings("SELECT accountId FROM transactions WHERE id = 1"))
    assertEquals(listOf("null"), v2.queryStrings("SELECT cardId FROM transactions WHERE id = 1"))
    assertEquals(listOf("1"), v2.queryStrings("SELECT installmentIndex FROM transactions WHERE id = 1"))
    assertEquals(listOf("1"), v2.queryStrings("SELECT installmentTotal FROM transactions WHERE id = 1"))
    assertEquals(
      listOf("EXPENSE"),
      v2.queryStrings("SELECT detectedType FROM pending_notifications WHERE id = 1"),
    )

    // Tabelas novas existem e aceitam escrita.
    val tables = v2.queryStrings(
      "SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name",
    )
    assertTrue(tables.containsAll(listOf("wallet_accounts", "credit_cards", "savings_goals")))
    v2.execSQL(
      "INSERT INTO wallet_accounts (name, initialBalanceCents, iconKey, colorHex) " +
        "VALUES ('Conta Principal', 0, 'account_balance_wallet', 4289257424)",
    )
    v2.execSQL(
      "INSERT INTO credit_cards (name, limitCents, closingDay, dueDay, colorHex) " +
        "VALUES ('Cartão', 100000, 5, 12, 4289257424)",
    )
    v2.execSQL(
      "INSERT INTO savings_goals (title, targetCents, savedCents, deadlineMillis, colorHex) " +
        "VALUES ('Viagem', 500000, 0, NULL, 4289257424)",
    )

    // Índices novos e categoria Receitas criados pela migração.
    val indices = v2.queryStrings(
      "SELECT name FROM sqlite_master WHERE type = 'index'",
    )
    assertTrue(indices.containsAll(listOf("index_transactions_accountId", "index_transactions_cardId")))
    assertEquals(
      listOf("Receitas"),
      v2.queryStrings("SELECT name FROM categories WHERE name = 'Receitas'"),
    )
  }

  @Test
  fun `migracao nao duplica categoria Receitas se ja existir`() {
    val v1 = openHelper(1).writableDatabase
    v1.execSQL(
      "INSERT INTO categories (id, name, iconKey, colorHex, monthlyBudgetCents) " +
        "VALUES (9, 'Receitas', 'payments', 4289257424, 0)",
    )
    helpers.forEach { it.close() }
    helpers.clear()

    val v2 = openHelper(2).writableDatabase
    assertEquals(
      listOf("1"),
      v2.queryStrings("SELECT COUNT(*) FROM categories WHERE name = 'Receitas'"),
    )
  }

  private companion object {
    const val DB_NAME = "financeup-migration-test.db"
  }
}
