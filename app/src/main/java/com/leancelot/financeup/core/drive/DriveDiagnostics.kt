package com.leancelot.financeup.core.drive

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Etapa do fluxo do Drive onde a falha aconteceu (para diagnóstico). */
enum class DriveFailureStage(val label: String) {
  AUTHORIZE("autorizacao"),
  CONSENT("consentimento"),
  BACKUP("backup"),
  RESTORE("restaurar"),
  DELETE("apagar_backup"),
}

/**
 * Detalhe técnico seguro da última falha do Drive: só etapa, códigos e o
 * "reason" do erro do Google. Nunca contém token, e-mail ou dados do usuário.
 */
data class DriveFailureDetail(
  val stage: DriveFailureStage,
  val apiExceptionCode: Int? = null,
  val httpStatus: Int? = null,
  val reason: String? = null,
  val occurredAtMillis: Long = System.currentTimeMillis(),
) {
  fun format(): String {
    val parts = mutableListOf("etapa=${stage.label}")
    apiExceptionCode?.let { code ->
      val name = DriveDiagnostics.apiExceptionName(code)
      parts += if (name != null) "ApiException $code ($name)" else "ApiException $code"
    }
    httpStatus?.let { parts += "HTTP $it" }
    DriveDiagnostics.sanitizeReason(reason)?.let { parts += "reason=$it" }
    val time = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))
      .format(Date(occurredAtMillis))
    parts += time
    return parts.joinToString(" · ")
  }
}

object DriveDiagnostics {

  /** Nome conhecido do código da ApiException do Play Services, se houver. */
  fun apiExceptionName(code: Int): String? = when (code) {
    4 -> "SIGN_IN_REQUIRED"
    5 -> "INVALID_ACCOUNT"
    6 -> "RESOLUTION_REQUIRED"
    7 -> "NETWORK_ERROR"
    8 -> "INTERNAL_ERROR"
    10 -> "DEVELOPER_ERROR"
    13 -> "ERROR"
    15 -> "TIMEOUT"
    12500 -> "SIGN_IN_FAILED"
    12501 -> "SIGN_IN_CANCELLED"
    12502 -> "SIGN_IN_IN_PROGRESS"
    else -> null
  }

  /**
   * Extrai o "reason" (ou "status") do corpo de erro JSON do Google, ex.
   * {"error":{"errors":[{"reason":"insufficientPermissions"}]}}.
   * Retorna null se não encontrar algo seguro para exibir.
   */
  fun parseGoogleErrorReason(errorBody: String?): String? {
    if (errorBody.isNullOrBlank()) return null
    val body = errorBody.take(4096)
    val reason = Regex(""""reason"\s*:\s*"([^"]+)"""").find(body)?.groupValues?.get(1)
      ?: Regex(""""status"\s*:\s*"([^"]+)"""").find(body)?.groupValues?.get(1)
    return sanitizeReason(reason)
  }

  /** Só deixa passar códigos curtos [A-Za-z0-9_.-]; qualquer outra coisa some. */
  fun sanitizeReason(reason: String?): String? {
    val clean = reason?.trim()?.take(64) ?: return null
    if (clean.isEmpty()) return null
    return clean.takeIf { it.all { c -> c.isLetterOrDigit() || c == '_' || c == '.' || c == '-' } }
  }

  /** O escopo drive.file foi realmente concedido nesta autorização? */
  fun hasDriveScope(grantedScopeUris: Collection<String>): Boolean =
    grantedScopeUris.any {
      it == DriveAuthManager.DRIVE_FILE_SCOPE || it.endsWith("/auth/drive.file")
    }
}
