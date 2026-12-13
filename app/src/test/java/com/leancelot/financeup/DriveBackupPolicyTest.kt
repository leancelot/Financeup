package com.leancelot.financeup

import com.leancelot.financeup.core.drive.DriveBackupPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveBackupPolicyTest {

  private val now = 1_800_000_000_000L
  private val debounce = DriveBackupPolicy.DEBOUNCE_MILLIS

  @Test
  fun `sem conta conectada nunca envia automatico`() {
    assertFalse(
      DriveBackupPolicy.shouldRunAutoBackup(
        connected = false,
        autoBackupEnabled = true,
        lastBackupMillis = null,
        lastDataChangeMillis = now - debounce - 1,
        nowMillis = now,
      ),
    )
  }

  @Test
  fun `toggle desligado nunca envia automatico`() {
    assertFalse(
      DriveBackupPolicy.shouldRunAutoBackup(
        connected = true,
        autoBackupEnabled = false,
        lastBackupMillis = null,
        lastDataChangeMillis = now - debounce - 1,
        nowMillis = now,
      ),
    )
  }

  @Test
  fun `mudanca recente espera a janela de debounce`() {
    assertFalse(
      DriveBackupPolicy.shouldRunAutoBackup(
        connected = true,
        autoBackupEnabled = true,
        lastBackupMillis = null,
        lastDataChangeMillis = now - 60_000,
        nowMillis = now,
      ),
    )
    assertEquals(
      debounce - 60_000,
      DriveBackupPolicy.debounceDelayMillis(now - 60_000, now),
    )
  }

  @Test
  fun `mudanca antiga sem backup envia`() {
    assertTrue(
      DriveBackupPolicy.shouldRunAutoBackup(
        connected = true,
        autoBackupEnabled = true,
        lastBackupMillis = null,
        lastDataChangeMillis = now - debounce,
        nowMillis = now,
      ),
    )
    assertEquals(0L, DriveBackupPolicy.debounceDelayMillis(now - debounce, now))
  }

  @Test
  fun `mudanca ja coberta pelo ultimo backup nao reenvia`() {
    assertFalse(
      DriveBackupPolicy.shouldRunAutoBackup(
        connected = true,
        autoBackupEnabled = true,
        lastBackupMillis = now - 1_000,
        lastDataChangeMillis = now - debounce - 1_000,
        nowMillis = now,
      ),
    )
    assertFalse(DriveBackupPolicy.hasPendingChanges(now - 1_000, now - 2_000))
    assertTrue(DriveBackupPolicy.hasPendingChanges(now - 2_000, now - 1_000))
    assertTrue(DriveBackupPolicy.hasPendingChanges(null, now))
    assertFalse(DriveBackupPolicy.hasPendingChanges(now, null))
  }

  @Test
  fun `rotulo do ultimo backup`() {
    assertEquals(
      "Nenhum backup enviado ainda.",
      DriveBackupPolicy.lastBackupLabel(null),
    )
    assertTrue(DriveBackupPolicy.lastBackupLabel(now).startsWith("Último backup: "))
  }

  @Test
  fun `confirmacao do reset exige a palavra certa`() {
    assertTrue(DriveBackupPolicy.isResetConfirmationValid("RESETAR"))
    assertTrue(DriveBackupPolicy.isResetConfirmationValid(" resetar "))
    assertFalse(DriveBackupPolicy.isResetConfirmationValid("reset"))
    assertFalse(DriveBackupPolicy.isResetConfirmationValid(""))
    assertFalse(DriveBackupPolicy.isResetConfirmationValid("RESETAR AGORA"))
  }

  @Test
  fun `pos-reset aguardando restauracao nunca envia automatico`() {
    assertFalse(
      DriveBackupPolicy.shouldRunAutoBackup(
        connected = true,
        autoBackupEnabled = true,
        lastBackupMillis = null,
        lastDataChangeMillis = now - debounce - 1,
        nowMillis = now,
        awaitingRestore = true,
      ),
    )
  }

  @Test
  fun `conectar pos-reset nao liga automatico e apos restaurar liga`() {
    // Aguardando restauração: conectar é neutro, nada é agendado.
    assertFalse(DriveBackupPolicy.shouldEnableAutoBackupOnConnect(awaitingRestore = true))
    // Restauração concluída limpa a trava: conectar volta a ligar.
    assertTrue(DriveBackupPolicy.shouldEnableAutoBackupOnConnect(awaitingRestore = false))
  }

  @Test
  fun `backup manual pos-reset exige confirmacao`() {
    assertTrue(DriveBackupPolicy.requiresManualBackupConfirmation(awaitingRestore = true))
    assertFalse(DriveBackupPolicy.requiresManualBackupConfirmation(awaitingRestore = false))
  }
}
