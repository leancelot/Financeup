package com.leancelot.financeup

import com.google.firebase.Timestamp
import com.leancelot.financeup.core.avisos.AdminNotices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminNoticesTest {

  private fun doc(
    titulo: Any? = "Novidade",
    mensagem: Any? = "Texto do aviso",
    ativo: Any? = true,
    data: Any? = Timestamp(1_700_000_000L, 0),
  ): Map<String, Any?> = mapOf(
    "titulo" to titulo,
    "mensagem" to mensagem,
    "ativo" to ativo,
    "data" to data,
  )

  @Test
  fun `formulario valido nao tem erro`() {
    assertNull(AdminNotices.validateForm("Título", "Mensagem"))
    assertNull(AdminNotices.validateForm("  Título  ", "  Mensagem  "))
  }

  @Test
  fun `formulario exige titulo e mensagem`() {
    assertNotNull(AdminNotices.validateForm("", "Mensagem"))
    assertNotNull(AdminNotices.validateForm("   ", "Mensagem"))
    assertNotNull(AdminNotices.validateForm("Título", ""))
    assertNotNull(AdminNotices.validateForm("Título", "   "))
  }

  @Test
  fun `formulario limita tamanho de titulo e mensagem`() {
    assertNotNull(
      AdminNotices.validateForm("a".repeat(AdminNotices.MAX_TITLE_LENGTH + 1), "Mensagem"),
    )
    assertNotNull(
      AdminNotices.validateForm("Título", "a".repeat(AdminNotices.MAX_MESSAGE_LENGTH + 1)),
    )
    assertNull(
      AdminNotices.validateForm(
        "a".repeat(AdminNotices.MAX_TITLE_LENGTH),
        "a".repeat(AdminNotices.MAX_MESSAGE_LENGTH),
      ),
    )
  }

  @Test
  fun `login exige email e senha`() {
    assertNull(AdminNotices.validateLogin("leancelot@outlook.com", "segredo"))
    assertNotNull(AdminNotices.validateLogin("", "segredo"))
    assertNotNull(AdminNotices.validateLogin("sem-arroba", "segredo"))
    assertNotNull(AdminNotices.validateLogin("leancelot@outlook.com", ""))
  }

  @Test
  fun `lista admin inclui inativos ordenada do mais novo`() {
    val notices = AdminNotices.processAdmin(
      listOf(
        "velho" to doc(data = Timestamp(1_600_000_000L, 0)),
        "novo-inativo" to doc(ativo = false, data = Timestamp(1_800_000_000L, 0)),
        "meio" to doc(data = Timestamp(1_700_000_000L, 0)),
        "invalido" to doc(titulo = ""),
      ),
    )
    assertEquals(listOf("novo-inativo", "meio", "velho"), notices.map { it.id })
    assertEquals(false, notices.first().active)
    assertTrue(notices[1].active)
  }

  @Test
  fun `ativo ausente conta como inativo na lista admin`() {
    val notice = AdminNotices.parseAdminDocument("a", doc(ativo = null))
    assertEquals(false, notice?.active)
  }

  @Test
  fun `erros de login viram mensagens amigaveis`() {
    assertTrue(AdminNotices.friendlyError("ERROR_WRONG_PASSWORD").contains("Senha"))
    assertTrue(AdminNotices.friendlyError("ERROR_USER_NOT_FOUND").contains("incorretos"))
    assertTrue(AdminNotices.friendlyError("ERROR_INVALID_EMAIL").contains("E-mail"))
    assertTrue(
      AdminNotices.friendlyError("ERROR_NETWORK_REQUEST_FAILED").contains("conexão"),
    )
    assertTrue(AdminNotices.friendlyError("PERMISSION_DENIED").contains("permissão"))
    assertTrue(AdminNotices.friendlyError("UNAVAILABLE").contains("conexão"))
    assertTrue(AdminNotices.friendlyError(null).isNotBlank())
    assertTrue(AdminNotices.friendlyError("CODIGO_DESCONHECIDO").isNotBlank())
  }
}
