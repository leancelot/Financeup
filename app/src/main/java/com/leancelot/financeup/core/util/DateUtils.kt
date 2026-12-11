package com.leancelot.financeup.core.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Utilitarios de data e mes usando Calendar para compatibilidade total a partir da API 24.
 */
object DateUtils {
  private val ptBrLocale = Locale.Builder().setLanguage("pt").setRegion("BR").build()

  fun currentYearMonth(): Pair<Int, Int> {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
  }

  fun shiftYearMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, 1)
      add(Calendar.MONTH, deltaMonths)
    }
    return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
  }

  fun monthBoundsMillis(year: Int, month: Int): Pair<Long, Long> {
    val start = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, 1)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val end = (start.clone() as Calendar).apply {
      add(Calendar.MONTH, 1)
      add(Calendar.MILLISECOND, -1)
    }
    return start.timeInMillis to end.timeInMillis
  }

  fun formatMonthYear(year: Int, month: Int): String {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, 1)
    }
    val sdf = SimpleDateFormat("MMMM yyyy", ptBrLocale)
    return sdf.format(cal.time).replaceFirstChar { it.titlecase(ptBrLocale) }
  }

  fun formatShortDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy", ptBrLocale)
    return sdf.format(Date(millis))
  }

  fun formatDayMonth(millis: Long): String {
    val sdf = SimpleDateFormat("dd 'de' MMM", ptBrLocale)
    return sdf.format(Date(millis))
  }

  fun formatDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", ptBrLocale)
    return sdf.format(Date(millis))
  }

  fun dayOfMonth(millis: Long): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return cal.get(Calendar.DAY_OF_MONTH)
  }

  fun daysInMonth(year: Int, month: Int): Int {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, 1)
    }
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  }

  fun startOfTodayMillis(): Long {
    return Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  fun endOfTodayMillis(): Long {
    return Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 59)
      set(Calendar.MILLISECOND, 999)
    }.timeInMillis
  }

  fun addDays(millis: Long, days: Int): Long {
    return Calendar.getInstance().apply {
      timeInMillis = millis
      add(Calendar.DAY_OF_YEAR, days)
    }.timeInMillis
  }

  fun nextOccurrenceMillis(baseMillis: Long, recurrenceDays: Int, isMonthly: Boolean, isYearly: Boolean): Long {
    return Calendar.getInstance().apply {
      timeInMillis = baseMillis
      when {
        isYearly -> add(Calendar.YEAR, 1)
        isMonthly -> add(Calendar.MONTH, 1)
        else -> add(Calendar.DAY_OF_YEAR, recurrenceDays)
      }
    }.timeInMillis
  }
}
