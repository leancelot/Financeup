package com.leancelot.financeup.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.leancelot.financeup.FinanceUpApp
import com.leancelot.financeup.core.notifications.BankNotificationParser
import com.leancelot.financeup.core.security.SafeLogger
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Servico leitor de notificacoes push de bancos e maquininhas (Caixa, InfinitePay, etc.).
 * Envia transacoes reconhecidas exclusivamente para a Fila de Aprovacao local.
 */
class FinanceNotificationListenerService : NotificationListenerService() {

  private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
    SafeLogger.e("NotificationListener", "Erro nao fatal no listener.", throwable)
  }
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    val notification = sbn?.notification ?: return
    val packageName = sbn.packageName ?: return

    // Ignora notificacoes proprias do financeup ou grupos de resumo vazios
    if (packageName == applicationContext.packageName) return
    if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

    val extras = notification.extras ?: return
    val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
    val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
    val rawBigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
    val postTime = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

    serviceScope.launch {
      val appContainer = (applicationContext as? FinanceUpApp)?.container ?: return@launch
      val prefs = appContainer.preferencesRepository.getCurrentPreferences()
      val parsed = BankNotificationParser.parse(
        packageName = packageName,
        rawTitle = rawTitle,
        rawText = rawText,
        rawBigText = rawBigText,
        receivedAtMillis = postTime,
        monitoredPackages = prefs.monitoredPackages,
      ) ?: return@launch

      appContainer.financeRepository.enqueueNotification(parsed)
    }
  }

  override fun onDestroy() {
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    fun isPermissionGranted(context: Context): Boolean {
      val componentName = ComponentName(context, FinanceNotificationListenerService::class.java)
      val enabledListeners = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners",
      ) ?: return false
      return enabledListeners.contains(componentName.flattenToString()) ||
        enabledListeners.contains(componentName.flattenToShortString())
    }
  }
}
