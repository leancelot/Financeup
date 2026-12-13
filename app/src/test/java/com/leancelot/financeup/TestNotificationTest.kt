package com.leancelot.financeup

import com.leancelot.financeup.core.model.TransactionType
import com.leancelot.financeup.core.notifications.BankNotificationParser
import com.leancelot.financeup.core.notifications.TestNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestNotificationTest {

  @Test
  fun `sample text is recognized by the bank parser as a test expense`() {
    val parsed = BankNotificationParser.parse(
      packageName = TestNotification.SAMPLE_PACKAGE,
      rawTitle = TestNotification.SAMPLE_TITLE,
      rawText = TestNotification.sampleText("123456"),
      rawBigText = TestNotification.sampleText("123456"),
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = setOf(TestNotification.SAMPLE_PACKAGE),
    )

    assertNotNull(parsed)
    assertEquals(TestNotification.SAMPLE_AMOUNT_CENTS, parsed!!.detectedAmountCents)
    assertEquals(TransactionType.EXPENSE, parsed.detectedType)
    assertTrue(parsed.title.contains("Teste Financeup", ignoreCase = true))
  }

  @Test
  fun `different suffixes produce different dedup keys within the same minute`() {
    fun parseWith(suffix: String) = BankNotificationParser.parse(
      packageName = TestNotification.SAMPLE_PACKAGE,
      rawTitle = TestNotification.SAMPLE_TITLE,
      rawText = TestNotification.sampleText(suffix),
      rawBigText = null,
      receivedAtMillis = 1_700_000_010_000L,
      monitoredPackages = setOf(TestNotification.SAMPLE_PACKAGE),
    )

    val first = parseWith("111111")
    val second = parseWith("222222")
    assertNotNull(first)
    assertNotNull(second)
    assertNotEquals(first!!.dedupKey, second!!.dedupKey)
  }
}
