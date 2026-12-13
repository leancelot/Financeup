package com.leancelot.financeup.core.drive

import com.leancelot.financeup.core.util.DateUtils

/**
 * Regras puras do backup automático e do reset, sem rede nem Android,
 * para poder testar a decisão isolada.
 *
 * O automático combina duas redes de segurança:
 * - debounce: após uma mudança nos dados, espera alguns minutos agrupando
 *   alterações seguidas antes de enviar (sem enviar a cada toque);
 * - periódico diário (WorkManager), que cobre o app fechado.
 */
object DriveBackupPolicy {

  /** Janela de agrupamento das alterações antes do envio automático. */
  const val DEBOUNCE_MILLIS: Long = 5 * 60 * 1000L

  /** Palavra que a pessoa digita para confirmar o reset. */
  const val RESET_CONFIRMATION_WORD: String = "RESETAR"

  /**
   * Deve enviar o backup automático agora?
   * Só com conta conectada, toggle ligado, mudança posterior ao último
   * backup e janela de debounce já vencida.
   */
  fun shouldRunAutoBackup(
    connected: Boolean,
    autoBackupEnabled: Boolean,
    lastBackupMillis: Long?,
    lastDataChangeMillis: Long?,
    nowMillis: Long,
    awaitingRestore: Boolean = false,
  ): Boolean {
    // Pós-reset aguardando restauração: nunca enviar automaticamente,
    // para não sobrescrever o backup bom do Drive com o banco vazio.
    if (awaitingRestore) return false
    if (!connected || !autoBackupEnabled) return false
    val lastChange = lastDataChangeMillis ?: return false
    if (lastBackupMillis != null && lastChange <= lastBackupMillis) return false
    return nowMillis - lastChange >= DEBOUNCE_MILLIS
  }

  /**
   * Quanto esperar, a partir de agora, para a janela de debounce vencer.
   * Zero quando já venceu ou não há mudança pendente.
   */
  fun debounceDelayMillis(lastDataChangeMillis: Long?, nowMillis: Long): Long {
    val lastChange = lastDataChangeMillis ?: return 0L
    val remaining = DEBOUNCE_MILLIS - (nowMillis - lastChange)
    return remaining.coerceAtLeast(0L)
  }

  /** Há mudança ainda não coberta pelo último backup? */
  fun hasPendingChanges(lastBackupMillis: Long?, lastDataChangeMillis: Long?): Boolean {
    val lastChange = lastDataChangeMillis ?: return false
    return lastBackupMillis == null || lastChange > lastBackupMillis
  }

  /** Texto do estado do último backup para a tela de ajustes. */
  fun lastBackupLabel(lastBackupMillis: Long?): String =
    lastBackupMillis?.let { "Último backup: ${DateUtils.formatDateTime(it)}" }
      ?: "Nenhum backup enviado ainda."

  /**
   * Conectar a conta pode ligar o automático sozinho?
   * Não enquanto aguarda restauração pós-reset: conectar é neutro e
   * nada é agendado até restaurar ou o usuário ligar o toggle.
   */
  fun shouldEnableAutoBackupOnConnect(awaitingRestore: Boolean): Boolean =
    !awaitingRestore

  /** Backup manual enquanto aguarda restauração exige confirmação. */
  fun requiresManualBackupConfirmation(awaitingRestore: Boolean): Boolean =
    awaitingRestore

  /** A confirmação digitada do reset está correta? (ignora caixa/espaços) */
  fun isResetConfirmationValid(typed: String): Boolean =
    typed.trim().equals(RESET_CONFIRMATION_WORD, ignoreCase = true)
}
