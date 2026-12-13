package com.leancelot.financeup

import com.leancelot.financeup.core.drive.DriveAuthManager
import com.leancelot.financeup.core.drive.DriveDiagnostics
import com.leancelot.financeup.core.drive.DriveFailureDetail
import com.leancelot.financeup.core.drive.DriveFailureStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveDiagnosticsTest {

  @Test
  fun `formata falha http com reason sem dados sensiveis`() {
    val detail = DriveFailureDetail(
      stage = DriveFailureStage.BACKUP,
      httpStatus = 403,
      reason = "insufficientPermissions",
      occurredAtMillis = 0L,
    ).format()
    assertTrue(detail.contains("etapa=backup"))
    assertTrue(detail.contains("HTTP 403"))
    assertTrue(detail.contains("reason=insufficientPermissions"))
  }

  @Test
  fun `formata api exception com nome conhecido`() {
    val detail = DriveFailureDetail(
      stage = DriveFailureStage.AUTHORIZE,
      apiExceptionCode = 10,
      occurredAtMillis = 0L,
    ).format()
    assertTrue(detail.contains("etapa=autorizacao"))
    assertTrue(detail.contains("ApiException 10 (DEVELOPER_ERROR)"))
    assertEquals("NETWORK_ERROR", DriveDiagnostics.apiExceptionName(7))
    assertEquals("SIGN_IN_CANCELLED", DriveDiagnostics.apiExceptionName(12501))
    assertNull(DriveDiagnostics.apiExceptionName(9999))
  }

  @Test
  fun `extrai reason do corpo de erro do google`() {
    val body = """
      {"error":{"code":403,"message":"Insufficient Permission",
      "errors":[{"domain":"global","reason":"insufficientPermissions"}]}}
    """.trimIndent()
    assertEquals("insufficientPermissions", DriveDiagnostics.parseGoogleErrorReason(body))
  }

  @Test
  fun `extrai status quando nao ha reason`() {
    val body = """{"error":{"code":403,"status":"PERMISSION_DENIED"}}"""
    assertEquals("PERMISSION_DENIED", DriveDiagnostics.parseGoogleErrorReason(body))
  }

  @Test
  fun `reason inseguro ou ausente vira null`() {
    assertNull(DriveDiagnostics.parseGoogleErrorReason(null))
    assertNull(DriveDiagnostics.parseGoogleErrorReason(""))
    assertNull(DriveDiagnostics.parseGoogleErrorReason("""{"error":{}}"""))
    // Espaços/texto livre nunca são exibidos (poderia vazar conteúdo).
    assertNull(DriveDiagnostics.sanitizeReason("token abc def"))
    assertNull(DriveDiagnostics.sanitizeReason("  "))
    assertEquals("appNotAuthorizedToFile", DriveDiagnostics.sanitizeReason("appNotAuthorizedToFile"))
  }

  @Test
  fun `reconhece escopo drive concedido`() {
    assertTrue(DriveDiagnostics.hasDriveScope(listOf(DriveAuthManager.DRIVE_FILE_SCOPE)))
    assertTrue(
      DriveDiagnostics.hasDriveScope(
        listOf("openid", "https://www.googleapis.com/auth/drive.file"),
      ),
    )
    assertFalse(DriveDiagnostics.hasDriveScope(listOf("openid", "email")))
    assertFalse(DriveDiagnostics.hasDriveScope(emptyList()))
  }
}
