package com.example

import com.example.core.model.DefaultMonitoredApps
import com.example.core.notifications.BankNotificationParser
import com.example.core.result.AppError
import com.example.core.result.AppResult
import com.example.core.result.safeSuspendCall
import com.example.core.security.SafeLogger
import com.example.core.util.CurrencyFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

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
  fun `bank parser extracts caixa and infinitepay purchases and filters spam`() {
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
    assertEquals("Caixa Econômica", caixa.appDisplayName)
    assertEquals(1L, caixa.suggestedCategoryId) // Alimentacao

    val infinitePay = BankNotificationParser.parse(
      packageName = "cl.infinitepay.app",
      rawTitle = "InfinitePay",
      rawText = "Pagamento aprovado via Pix no valor de R$ 1.250,00",
      rawBigText = null,
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = monitored,
    )
    assertNotNull(infinitePay)
    assertEquals(125000L, infinitePay!!.detectedAmountCents)
    assertEquals("InfinitePay", infinitePay.appDisplayName)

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
}
