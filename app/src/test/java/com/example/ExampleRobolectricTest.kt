package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.FinanceDatabase
import com.example.core.model.BackupPayload
import com.example.core.model.PendingNotification
import com.example.core.model.RecurrenceType
import com.example.core.model.Transaction
import com.example.core.repository.RoomFinanceRepository
import com.example.core.result.AppError
import com.example.core.result.AppResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
  fun `corrupted backup never overwrites local transactions`() = runTest {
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
    val result = repository.restoreFromBackupPayload(invalidPayload)
    assertEquals(AppResult.Error(AppError.BackupCorrupted), result)

    val remaining = repository.observeAllTransactions().first()
    assertEquals(1, remaining.size)
    assertEquals("Internet Fibra", remaining.first().title)
  }
}
