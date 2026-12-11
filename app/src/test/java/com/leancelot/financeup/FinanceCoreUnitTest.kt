package com.leancelot.financeup

import com.leancelot.financeup.core.export.ReportExporter
import com.leancelot.financeup.core.model.Category
import com.leancelot.financeup.core.model.CreditCard
import com.leancelot.financeup.core.model.DefaultMonitoredApps
import com.leancelot.financeup.core.model.FinancialAppCategory
import com.leancelot.financeup.core.model.Transaction
import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.model.WalletAccount
import com.leancelot.financeup.core.notifications.BankNotificationParser
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult
import com.leancelot.financeup.core.result.safeSuspendCall
import com.leancelot.financeup.core.security.SafeLogger
import com.leancelot.financeup.core.util.CurrencyFormatter
import com.leancelot.financeup.core.util.InstallmentCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.util.Calendar

class FinanceCoreUnitTest {

  @Test
  fun `currency formatter parses brazilian real inputs accurately`() {
    assertEquals(12590L, CurrencyFormatter.parseBrlInputToCents("125,90"))
    assertEquals(123456L, CurrencyFormatter.parseBrlInputToCents("R$ 1.234,56"))
    assertEquals(4900L, CurrencyFormatter.parseBrlInputToCents("49"))
    assertNull(CurrencyFormatter.parseBrlInputToCents("0,00"))
    assertNull(CurrencyFormatter.parseBrlInputToCents("-15,00"))
    assertNull(CurrencyFormatter.parseBrlInputToCents("abc"))
  }

  @Test
  fun `bank parser extracts caixa and infinitepay purchases and sales and filters spam`() {
    val monitored = DefaultMonitoredApps.defaultEnabledPackages()

    val caixa = BankNotificationParser.parse(
      packageName = "br.com.gabba.Caixa",
      rawTitle = "CAIXA • Compra aprovada",
      rawText = "Compra de R$ 148,75 aprovada em Supermercado Bom Dia",
      rawBigText = null,
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = monitored,
    )
    assertNotNull(caixa)
    assertEquals(14875L, caixa!!.detectedAmountCents)
    assertEquals(TransactionType.EXPENSE, caixa.detectedType)
    assertEquals("Caixa Econômica", caixa.appDisplayName)
    assertEquals(1L, caixa.suggestedCategoryId) // Alimentacao

    val infinitePaySale = BankNotificationParser.parse(
      packageName = "cl.infinitepay.app",
      rawTitle = "InfinitePay",
      rawText = "Venda aprovada via Pix no valor de R$ 1.250,00",
      rawBigText = null,
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = monitored,
    )
    assertNotNull(infinitePaySale)
    assertEquals(125000L, infinitePaySale!!.detectedAmountCents)
    assertEquals(TransactionType.INCOME, infinitePaySale.detectedType)
    assertEquals(9L, infinitePaySale.suggestedCategoryId) // Receitas
    assertEquals("InfinitePay", infinitePaySale.appDisplayName)

    val googleWalletPurchase = BankNotificationParser.parse(
      packageName = "com.google.android.apps.walletnfcrel",
      rawTitle = "Google Wallet",
      rawText = "Compra de R$ 32,50 em Padaria Central",
      rawBigText = null,
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = monitored,
    )
    assertNotNull(googleWalletPurchase)
    assertEquals(3250L, googleWalletPurchase!!.detectedAmountCents)
    assertEquals(TransactionType.EXPENSE, googleWalletPurchase.detectedType)
    assertEquals(1L, googleWalletPurchase.suggestedCategoryId) // Alimentacao
    assertEquals("Google Wallet", googleWalletPurchase.appDisplayName)

    val caixaPixIn = BankNotificationParser.parse(
      packageName = "br.com.gabba.Caixa",
      rawTitle = "Pix recebido",
      rawText = "Você recebeu um Pix de R$ 350,00",
      rawBigText = null,
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = monitored,
    )
    assertNotNull(caixaPixIn)
    assertEquals(TransactionType.INCOME, caixaPixIn!!.detectedType)

    val otpSpam = BankNotificationParser.parse(
      packageName = "com.nu.production",
      rawTitle = "Nubank",
      rawText = "Seu código de verificação é 123456. Oferta R$ 500,00",
      rawBigText = null,
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = monitored,
    )
    assertNull(otpSpam)
  }

  @Test
  fun `bank parser produces identical dedupKey within same minute`() {
    val monitored = DefaultMonitoredApps.defaultEnabledPackages()
    val first = BankNotificationParser.parse(
      packageName = "com.nu.production",
      rawTitle = "Compra",
      rawText = "Compra de R$ 32,50 em Padaria Central",
      rawBigText = null,
      receivedAtMillis = 1_700_000_010_000L,
      monitoredPackages = monitored,
    )
    val second = BankNotificationParser.parse(
      packageName = "com.nu.production",
      rawTitle = "Compra",
      rawText = "Compra de R$ 32,50 em Padaria Central",
      rawBigText = null,
      receivedAtMillis = 1_700_000_025_000L,
      monitoredPackages = monitored,
    )
    assertNotNull(first)
    assertNotNull(second)
    assertEquals(first!!.dedupKey, second!!.dedupKey)
  }

  @Test
  fun `bank parser extracts true merchant and skips card noise and gateway prefixes`() {
    val monitored = DefaultMonitoredApps.defaultEnabledPackages()

    val cardPurchase = BankNotificationParser.parse(
      packageName = "com.nu.production",
      rawTitle = "Compra aprovada",
      rawText = "Compra no cartão de crédito de R$ 89,90 em FARMACIA SAO PAULO LTDA via Pix",
      rawBigText = null,
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = monitored,
    )
    assertNotNull(cardPurchase)
    assertEquals(8990L, cardPurchase!!.detectedAmountCents)
    assertEquals("Farmacia Sao Paulo", cardPurchase.title)
    assertEquals(4L, cardPurchase.suggestedCategoryId) // Saude

    val pixReceived = BankNotificationParser.parse(
      packageName = "br.com.gabba.Caixa",
      rawTitle = "Pix recebido",
      rawText = "Você recebeu um Pix de Maria Oliveira no valor de R$ 350,00 na sua conta",
      rawBigText = null,
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = monitored,
    )
    assertNotNull(pixReceived)
    assertEquals(TransactionType.INCOME, pixReceived!!.detectedType)
    assertEquals("Maria Oliveira", pixReceived.title)
    assertEquals(35000L, pixReceived.detectedAmountCents)

    val gateway = BankNotificationParser.parse(
      packageName = "com.itau",
      rawTitle = "Itaú • Compra aprovada",
      rawText = "Compra aprovada no valor de R$ 45,90 em IFD*BURGER KING final 4321",
      rawBigText = null,
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = monitored,
    )
    assertNotNull(gateway)
    assertTrue(gateway!!.title.contains("iFood", ignoreCase = true))
    assertEquals(1L, gateway.suggestedCategoryId) // Alimentacao
  }

  @Test
  fun `installment calculator splits cents without rounding loss and shifts invoice after closing day`() {
    val split = InstallmentCalculator.splitAmountCents(10_000L, 3)
    assertEquals(listOf(3334L, 3333L, 3333L), split)
    assertEquals(10_000L, split.sum())

    val card = CreditCard(id = 7L, name = "Nubank", limitCents = 500_000L, closingDay = 10, dueDay = 17)
    val afterClosing = Calendar.getInstance().apply {
      set(2026, Calendar.DECEMBER, 20, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val (invYear, invMonth) = InstallmentCalculator.invoiceYearMonthForPurchase(afterClosing, card.closingDay)
    assertEquals(2027, invYear)
    assertEquals(1, invMonth)

    val baseTx = Transaction(
      title = "Notebook",
      amountCents = 10_000L,
      type = TransactionType.EXPENSE,
      categoryId = 8L,
      dateMillis = afterClosing,
    )
    val generated = InstallmentCalculator.buildTransactions(baseTx, 10_000L, 3, card)
    assertEquals(3, generated.size)
    assertEquals(10_000L, generated.sumOf { it.amountCents })
    assertFalse(generated.first().isPaid)
    assertEquals(7L, generated.first().cardId)
    assertNull(generated.first().accountId)
    assertEquals(1, generated[0].installmentIndex)
    assertEquals(3, generated[0].installmentTotal)
    assertEquals(3, generated[2].installmentIndex)

    val firstDueCal = Calendar.getInstance().apply { timeInMillis = generated[0].dueDateMillis!! }
    assertEquals(2027, firstDueCal.get(Calendar.YEAR))
    assertEquals(Calendar.JANUARY, firstDueCal.get(Calendar.MONTH))
    assertEquals(17, firstDueCal.get(Calendar.DAY_OF_MONTH))
  }

  @Test
  fun `report exporter neutralizes spreadsheet formulas and outputs utf8 bom csv`() {
    assertEquals("\"'=SUM(A1)\"", ReportExporter.csvEscape("=SUM(A1)"))
    val csv = ReportExporter.buildCsvContent(
      monthLabel = "Dezembro 2026",
      transactions = listOf(
        Transaction(
          id = 1L,
          title = "Salário",
          amountCents = 500_000L,
          type = TransactionType.INCOME,
          categoryId = 9L,
          accountId = 1L,
          dateMillis = 1_700_000_000_000L,
        ),
        Transaction(
          id = 2L,
          title = "Mercado",
          amountCents = 15_000L,
          type = TransactionType.EXPENSE,
          categoryId = 1L,
          accountId = 1L,
          dateMillis = 1_700_000_000_000L,
        ),
      ),
      categories = listOf(
        Category(1L, "Alimentação", "restaurant", 0xFFA8DFD0),
        Category(9L, "Receitas", "payments", 0xFFA8DFD0),
      ),
      accounts = listOf(WalletAccount(1L, "Conta Principal")),
      cards = emptyList(),
    )
    assertTrue(csv.startsWith("\uFEFF"))
    assertTrue(csv.contains("Receitas"))
    assertTrue(csv.contains("Despesas"))
    assertTrue(csv.contains("Saldo líquido"))
  }

  @Test
  fun `safe logger redacts bearer tokens emails and currency`() {
    val raw = "Auth Bearer ya29.abcXYZ-123_token user=teste@example.com valor=R$ 990,00"
    val sanitized = SafeLogger.redact(raw)
    assertTrue(!sanitized.contains("ya29.abcXYZ"))
    assertTrue(!sanitized.contains("teste@example.com"))
    assertTrue(!sanitized.contains("990,00"))
    assertTrue(sanitized.contains("[REDACTED]"))
    assertTrue(sanitized.contains("[EMAIL_REDACTED]"))
  }

  @Test
  fun `safeSuspendCall maps network and auth errors and rethrows cancellation`() = runTest {
    val networkResult = safeSuspendCall<Unit> { throw IOException("timeout") }
    assertEquals(AppResult.Error(AppError.NetworkUnavailable), networkResult)

    val http401 = Response.error<String>(401, "unauthorized".toResponseBody("text/plain".toMediaType()))
    val authResult = safeSuspendCall<Unit> { throw HttpException(http401) }
    assertEquals(AppResult.Error(AppError.AuthExpired), authResult)

    var cancelled = false
    try {
      safeSuspendCall<Unit> { throw CancellationException("cancelled") }
    } catch (_: CancellationException) {
      cancelled = true
    }
    assertTrue(cancelled)
  }

  @Test
  fun `monitored financial apps catalog covers all collapsible categories cleanly`() {
    val catalog = DefaultMonitoredApps.catalog
    assertEquals(catalog.size, catalog.map { it.packageName }.distinct().size)
    FinancialAppCategory.entries.forEach { category ->
      assertTrue(
        "Category ${category.labelPt} should have at least one app",
        catalog.any { it.category == category },
      )
    }
  }
}
