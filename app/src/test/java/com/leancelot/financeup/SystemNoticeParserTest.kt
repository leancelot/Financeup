package com.leancelot.financeup

import com.google.firebase.Timestamp
import com.leancelot.financeup.core.avisos.SystemNotice
import com.leancelot.financeup.core.avisos.SystemNoticeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class SystemNoticeParserTest {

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
  fun `documento valido vira aviso`() {
    val notice = SystemNoticeParser.parseDocument("abc", doc())
    assertEquals("abc", notice?.id)
    assertEquals("Novidade", notice?.title)
    assertEquals("Texto do aviso", notice?.message)
    assertEquals(1_700_000_000_000L, notice?.dateMillis)
  }

  @Test
  fun `inativo ou sem ativo e ignorado`() {
    assertNull(SystemNoticeParser.parseDocument("a", doc(ativo = false)))
    assertNull(SystemNoticeParser.parseDocument("a", doc(ativo = null)))
    assertNull(SystemNoticeParser.parseDocument("a", doc(ativo = "sim")))
  }

  @Test
  fun `titulo ou mensagem invalidos sao ignorados`() {
    assertNull(SystemNoticeParser.parseDocument("a", doc(titulo = "")))
    assertNull(SystemNoticeParser.parseDocument("a", doc(titulo = 42)))
    assertNull(SystemNoticeParser.parseDocument("a", doc(mensagem = "   ")))
    assertNull(SystemNoticeParser.parseDocument("a", doc(mensagem = null)))
  }

  @Test
  fun `data aceita timestamp date numero e texto`() {
    assertEquals(
      1_700_000_000_000L,
      SystemNoticeParser.parseDocument("a", doc(data = Date(1_700_000_000_000L)))?.dateMillis,
    )
    assertEquals(
      1_700_000_000_000L,
      SystemNoticeParser.parseDocument("a", doc(data = 1_700_000_000L))?.dateMillis,
    )
    assertEquals(
      1_700_000_000_000L,
      SystemNoticeParser.parseDocument("a", doc(data = 1_700_000_000_000L))?.dateMillis,
    )
    assertEquals(
      0L,
      SystemNoticeParser.parseDocument("a", doc(data = "nao-e-data"))?.dateMillis,
    )
    assertEquals(
      0L,
      SystemNoticeParser.parseDocument("a", doc(data = null))?.dateMillis,
    )
  }

  @Test
  fun `process filtra ordena do mais novo e limita`() {
    val documents = (1..25).map { i ->
      "id$i" to doc(titulo = "Aviso $i", data = Timestamp(1_700_000_000L + i, 0))
    } + listOf(
      "inativo" to doc(ativo = false, data = Timestamp(1_800_000_000L, 0)),
      "invalido" to doc(titulo = ""),
    )
    val notices = SystemNoticeParser.process(documents)
    assertEquals(SystemNoticeParser.MAX_NOTICES, notices.size)
    assertEquals("Aviso 25", notices.first().title)
    assertTrue(notices.zipWithNext().all { (a, b) -> a.dateMillis >= b.dateMillis })
    assertFalse(notices.any { it.id == "inativo" || it.id == "invalido" })
  }

  @Test
  fun `nao lidos contam apenas mais novos que o ultimo visto`() {
    val notices = listOf(
      SystemNotice("1", "A", "a", 300L),
      SystemNotice("2", "B", "b", 200L),
      SystemNotice("3", "C", "c", 100L),
    )
    assertEquals(3, SystemNoticeParser.unreadCount(notices, 0L))
    assertEquals(1, SystemNoticeParser.unreadCount(notices, 200L))
    assertEquals(0, SystemNoticeParser.unreadCount(notices, 300L))
    assertTrue(SystemNoticeParser.hasUnread(notices, 299L))
    assertFalse(SystemNoticeParser.hasUnread(notices, 300L))
    assertFalse(SystemNoticeParser.hasUnread(emptyList(), 0L))
  }

  @Test
  fun `cache ida e volta preserva avisos com separadores no texto`() {
    val notices = listOf(
      SystemNotice("id:1", "Título: com dois-pontos", "Mensagem\ncom quebra e 12:34", 300L),
      SystemNotice("id2", "Outro", "Texto", 200L),
    )
    val decoded = SystemNoticeParser.decodeCache(SystemNoticeParser.encodeCache(notices))
    assertEquals(notices, decoded)
  }

  @Test
  fun `cache invalido vira lista vazia`() {
    assertTrue(SystemNoticeParser.decodeCache(null).isEmpty())
    assertTrue(SystemNoticeParser.decodeCache("").isEmpty())
    assertTrue(SystemNoticeParser.decodeCache("lixo sem formato").isEmpty())
    assertTrue(SystemNoticeParser.decodeCache("99:curto").isEmpty())
    assertTrue(SystemNoticeParser.decodeCache("1:a1:b").isEmpty())
  }
}
