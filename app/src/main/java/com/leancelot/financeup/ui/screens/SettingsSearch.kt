package com.leancelot.financeup.ui.screens

import java.text.Normalizer

/**
 * Descrição pesquisável de uma seção da tela de ajustes: título, subtítulo
 * e palavras-chave dos itens (títulos/subtítulos dos cartões), usados pela
 * busca no topo da tela.
 */
data class SettingsSectionSpec(
  val id: String,
  val title: String,
  val subtitle: String,
  val keywords: List<String> = emptyList(),
)

/**
 * Filtro puro da busca de ajustes: ignora maiúsculas e acentos e exige que
 * todos os termos digitados apareçam no título, subtítulo ou palavras-chave
 * da seção. Sem dependência de UI — testável em testes unitários.
 */
object SettingsSearch {

  fun normalize(text: String): String {
    val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{Mn}+"), "")
  }

  fun matches(query: String, section: SettingsSectionSpec): Boolean {
    val terms = normalize(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return true
    val haystack = normalize(
      (listOf(section.title, section.subtitle) + section.keywords).joinToString(" "),
    )
    return terms.all { term -> haystack.contains(term) }
  }

  fun filterSections(
    query: String,
    sections: List<SettingsSectionSpec>,
  ): List<SettingsSectionSpec> =
    if (query.isBlank()) sections else sections.filter { matches(query, it) }
}
