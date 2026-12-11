package com.leancelot.financeup.core.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Utilitario de formatacao e conversao monetaria em centavos (Long) para Real Brasileiro (BRL).
 * Evita erros de precisao de ponto flutuante (Double/Float).
 */
object CurrencyFormatter {
  private val ptBrLocale = Locale.Builder().setLanguage("pt").setRegion("BR").build()
  private const val MAX_SAFE_CENTS = 999_999_999_99L // R$ 999.999.999,99

  fun formatCents(cents: Long): String {
    val formatter = NumberFormat.getCurrencyInstance(ptBrLocale)
    return formatter.format(cents / 100.0)
  }

  fun formatCompact(cents: Long): String {
    val value = cents / 100.0
    return when {
      abs(value) >= 1_000_000.0 -> String.format(ptBrLocale, "R$ %.1fM", value / 1_000_000.0)
      abs(value) >= 1_000.0 -> String.format(ptBrLocale, "R$ %.1fk", value / 1_000.0)
      else -> formatCents(cents)
    }
  }

  /**
   * Converte entradas como "125,90", "1.250,00", "R$ 49,90" ou "49.90" em centavos positivos.
   * Retorna null caso invalido ou fora dos limites seguros.
   */
  fun parseBrlInputToCents(raw: String): Long? {
    val cleaned = raw
      .replace("R$", "", ignoreCase = true)
      .replace("BRL", "", ignoreCase = true)
      .replace(" ", "")
      .trim()
    if (cleaned.isEmpty()) return null

    // Padrao brasileiro com virgula decimal: 1.234,56 ou 45,90
    val normalized = when {
      cleaned.contains(",") -> {
        cleaned.replace(".", "").replace(",", ".")
      }
      // Padrao americano ou inteiro sem separador decimal
      cleaned.count { it == '.' } <= 1 -> cleaned
      else -> cleaned.replace(".", "")
    }

    val parsed = normalized.toBigDecimalOrNull() ?: return null
    val centsBig = parsed.movePointRight(2)
    val cents = runCatching { centsBig.setScale(0, java.math.RoundingMode.HALF_UP).longValueExact() }
      .getOrNull() ?: return null

    return if (cents in 1..MAX_SAFE_CENTS) cents else null
  }

  fun centsToEditableString(cents: Long): String {
    val absCents = abs(cents)
    val reais = absCents / 100
    val centavos = absCents % 100
    return String.format(ptBrLocale, "%d,%02d", reais, centavos)
  }
}
