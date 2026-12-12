package com.leancelot.financeup

import com.leancelot.financeup.ui.screens.SettingsSearch
import com.leancelot.financeup.ui.screens.SettingsSectionSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {

  private val sections = listOf(
    SettingsSectionSpec(
      id = "agente",
      title = "Agente",
      subtitle = "Assistente de comandos do app",
      keywords = listOf("ia", "nuvem", "usar ia na nuvem quando não entender"),
    ),
    SettingsSectionSpec(
      id = "notificacoes",
      title = "Notificações",
      subtitle = "Bancos monitorados, permissões e lembretes",
      keywords = listOf("bancos", "push", "Nubank", "lembretes de vencimento"),
    ),
    SettingsSectionSpec(
      id = "seguranca",
      title = "Segurança",
      subtitle = "Proteção ao abrir o app",
      keywords = listOf("biometria", "pin", "bloqueio"),
    ),
    SettingsSectionSpec(
      id = "backup",
      title = "Backup e dados",
      subtitle = "Cópia dos seus dados no Google Drive",
      keywords = listOf("restaurar", "drive"),
    ),
  )

  @Test
  fun `busca vazia mostra todas as secoes`() {
    assertEquals(sections, SettingsSearch.filterSections("", sections))
    assertEquals(sections, SettingsSearch.filterSections("   ", sections))
  }

  @Test
  fun `busca ignora maiusculas e acentos`() {
    assertEquals(
      listOf("notificacoes"),
      SettingsSearch.filterSections("NOTIFICACOES", sections).map { it.id },
    )
    assertEquals(
      listOf("seguranca"),
      SettingsSearch.filterSections("seguranca", sections).map { it.id },
    )
    assertEquals(
      listOf("backup"),
      SettingsSearch.filterSections("cópia", sections).map { it.id },
    )
  }

  @Test
  fun `busca encontra por palavra-chave de item`() {
    assertEquals(
      listOf("seguranca"),
      SettingsSearch.filterSections("biometria", sections).map { it.id },
    )
    assertEquals(
      listOf("notificacoes"),
      SettingsSearch.filterSections("nubank", sections).map { it.id },
    )
    assertEquals(
      listOf("agente"),
      SettingsSearch.filterSections("nuvem", sections).map { it.id },
    )
  }

  @Test
  fun `todos os termos precisam aparecer`() {
    assertEquals(
      listOf("backup"),
      SettingsSearch.filterSections("backup drive", sections).map { it.id },
    )
    assertTrue(SettingsSearch.filterSections("backup biometria", sections).isEmpty())
  }

  @Test
  fun `sem resultado devolve lista vazia`() {
    assertTrue(SettingsSearch.filterSections("xyzzy", sections).isEmpty())
    assertFalse(SettingsSearch.matches("xyzzy", sections.first()))
    assertTrue(SettingsSearch.matches("", sections.first()))
  }

  @Test
  fun `normalize remove acentos e baixa caixa`() {
    assertEquals("notificacoes acao", SettingsSearch.normalize("Notificações AÇÃO"))
  }
}
