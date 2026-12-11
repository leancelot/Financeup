package com.leancelot.financeup.core.security

import android.util.Log
import com.leancelot.financeup.BuildConfig

/**
 * Logger defensivo que opera apenas em builds de debug e redacta segredos,
 * tokens Bearer, e-mails e valores financeiros antes de emitir logs.
 */
object SafeLogger {
  private const val PREFIX = "FinanceUp"
  private val bearerRegex = Regex("(?i)Bearer\\s+[A-Za-z0-9\\-._~+/]+=*")
  private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
  private val brlRegex = Regex("R\\$\\s*[\\d.,]+")

  fun d(tag: String, message: String) {
    if (BuildConfig.DEBUG) {
      Log.d("$PREFIX:$tag", redact(message))
    }
  }

  fun w(tag: String, message: String, throwable: Throwable? = null) {
    if (BuildConfig.DEBUG) {
      val typeName = throwable?.javaClass?.simpleName ?: "None"
      Log.w("$PREFIX:$tag", "${redact(message)} [cause=$typeName]")
    }
  }

  fun e(tag: String, message: String, throwable: Throwable? = null) {
    if (BuildConfig.DEBUG) {
      val typeName = throwable?.javaClass?.simpleName ?: "None"
      Log.e("$PREFIX:$tag", "${redact(message)} [cause=$typeName]")
    }
  }

  fun redact(input: String): String {
    return input
      .replace(bearerRegex, "Bearer [REDACTED]")
      .replace(emailRegex, "[EMAIL_REDACTED]")
      .replace(brlRegex, Regex.escapeReplacement("R$ [REDACTED]"))
  }
}
