package com.leancelot.financeup.service

import android.content.Context

/**
 * Estado leve de diagnóstico do serviço de leitura de notificações:
 * conexão do listener e última notificação recebida (pacote, horário e
 * resultado resumido — nunca o conteúdo da notificação).
 */
object ListenerDiagnosticsStore {
  private const val PREFS_NAME = "listener_diagnostics"
  private const val KEY_CONNECTED = "connected"
  private const val KEY_LAST_CONNECTED_AT = "last_connected_at"
  private const val KEY_LAST_PACKAGE = "last_package"
  private const val KEY_LAST_AT = "last_at"
  private const val KEY_LAST_RESULT = "last_result"

  data class Snapshot(
    val connected: Boolean,
    val lastConnectedAtMillis: Long,
    val lastPackage: String?,
    val lastAtMillis: Long,
    val lastResult: String?,
  )

  fun recordConnected(context: Context, atMillis: Long = System.currentTimeMillis()) {
    prefs(context).edit()
      .putBoolean(KEY_CONNECTED, true)
      .putLong(KEY_LAST_CONNECTED_AT, atMillis)
      .apply()
  }

  fun recordDisconnected(context: Context) {
    prefs(context).edit()
      .putBoolean(KEY_CONNECTED, false)
      .apply()
  }

  fun recordLastNotification(
    context: Context,
    packageName: String,
    atMillis: Long,
    result: String,
  ) {
    prefs(context).edit()
      .putString(KEY_LAST_PACKAGE, packageName)
      .putLong(KEY_LAST_AT, atMillis)
      .putString(KEY_LAST_RESULT, result)
      .apply()
  }

  fun snapshot(context: Context): Snapshot {
    val prefs = prefs(context)
    return Snapshot(
      connected = prefs.getBoolean(KEY_CONNECTED, false),
      lastConnectedAtMillis = prefs.getLong(KEY_LAST_CONNECTED_AT, 0L),
      lastPackage = prefs.getString(KEY_LAST_PACKAGE, null),
      lastAtMillis = prefs.getLong(KEY_LAST_AT, 0L),
      lastResult = prefs.getString(KEY_LAST_RESULT, null),
    )
  }

  private fun prefs(context: Context) =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
