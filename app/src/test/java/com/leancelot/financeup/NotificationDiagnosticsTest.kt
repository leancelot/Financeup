package com.leancelot.financeup

import com.leancelot.financeup.core.notifications.BankNotificationParser
import com.leancelot.financeup.core.notifications.NotificationDiscardReason
import com.leancelot.financeup.core.notifications.NotificationTextExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationDiagnosticsTest {

  private val monitored = setOf("com.nu.production")

  @Test
  fun `extractor falls back to text lines and messages when text is empty`() {
    val fromLines = NotificationTextExtractor.extract(
      title = "Nubank",
      text = null,
      bigText = null,
      textLines = listOf("Compra aprovada", "R$ 45,90 em Padaria Central"),
    )
    assertTrue(fromLines.body!!.contains("R$ 45,90"))

    val fromMessages = NotificationTextExtractor.extract(
      title = null,
      text = "",
      bigText = null,
      messages = listOf("Você recebeu um Pix de R$ 100,00"),
    )
    assertTrue(fromMessages.body!!.contains("R$ 100,00"))
  }

  @Test
  fun `extractor complements body with sub text carrying the amount`() {
    val extracted = NotificationTextExtractor.extract(
      title = "Compra aprovada",
      text = "Compra no cartão em Padaria Central",
      bigText = null,
      subText = "R$ 32,50",
    )
    val outcome = BankNotificationParser.parseWithOutcome(
      packageName = "com.nu.production",
      rawTitle = extracted.title,
      rawText = extracted.body,
      rawBigText = extracted.body,
      receivedAtMillis = 1_700_000_000_000L,
      monitoredPackages = monitored,
    )
    assertNotNull(outcome.pending)
    assertEquals(3250L, outcome.pending!!.detectedAmountCents)
    assertNull(outcome.discardReason)
  }

  @Test
  fun `discard reasons distinguish the silent drops`() {
    fun outcome(pkg: String, title: String?, text: String?) =
      BankNotificationParser.parseWithOutcome(
        packageName = pkg,
        rawTitle = title,
        rawText = text,
        rawBigText = null,
        receivedAtMillis = 1_700_000_000_000L,
        monitoredPackages = monitored,
      )

    assertEquals(
      NotificationDiscardReason.NOT_MONITORED,
      outcome("com.outro.app", "Compra", "Compra de R$ 10,00").discardReason,
    )
    assertEquals(
      NotificationDiscardReason.NO_TEXT,
      outcome("com.nu.production", null, null).discardReason,
    )
    assertEquals(
      NotificationDiscardReason.IGNORED_KEYWORD,
      outcome("com.nu.production", "Nubank", "Seu código de verificação é 123456").discardReason,
    )
    assertEquals(
      NotificationDiscardReason.NO_AMOUNT,
      outcome("com.nu.production", "Nubank", "Compra aprovada no cartão").discardReason,
    )
  }
}
