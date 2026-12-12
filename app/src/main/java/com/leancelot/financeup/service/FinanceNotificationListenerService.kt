package com.leancelot.financeup.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.leancelot.financeup.FinanceUpApp
import com.leancelot.financeup.core.notifications.BankNotificationParser
import com.leancelot.financeup.core.notifications.NotificationDiscardReason
import com.leancelot.financeup.core.notifications.NotificationTextExtractor
import com.leancelot.financeup.core.result.AppResult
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
 *
 * Também registra o diagnóstico leve (conexão + última notificação com
 * resultado resumido, sem conteúdo) exibido no cartão de teste dos ajustes.
 */
class FinanceNotificationListenerService : NotificationListenerService() {

  private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
    SafeLogger.e("NotificationListener", "Erro nao fatal no listener.", throwable)
  }
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

  override fun onListenerConnected() {
    super.onListenerConnected()
    ListenerDiagnosticsStore.recordConnected(applicationContext)
  }

  override fun onListenerDisconnected() {
    ListenerDiagnosticsStore.recordDisconnected(applicationContext)
    super.onListenerDisconnected()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    val notification = sbn?.notification ?: return
    val packageName = sbn.packageName ?: return
    val postTime = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

    // Ignora notificacoes proprias do financeup (inclusive a de teste).
    if (packageName == applicationContext.packageName) return

    if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
      ListenerDiagnosticsStore.recordLastNotification(
        context = applicationContext,
        packageName = packageName,
        atMillis = postTime,
        result = "descartada: ${NotificationDiscardReason.GROUP_SUMMARY.label}",
      )
      return
    }

    val extras = notification.extras
    val extracted = NotificationTextExtractor.extract(
      title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
      text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
      bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
      subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString(),
      infoText = extras?.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString(),
      textLines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
        ?.map { it?.toString() }
        .orEmpty(),
      messages = messagingTexts(notification),
    )

    serviceScope.launch {
      val appContainer = (applicationContext as? FinanceUpApp)?.container ?: return@launch
      val prefs = appContainer.preferencesRepository.getCurrentPreferences()
      val outcome = BankNotificationParser.parseWithOutcome(
        packageName = packageName,
        rawTitle = extracted.title,
        rawText = extracted.body,
        rawBigText = extracted.body,
        receivedAtMillis = postTime,
        monitoredPackages = prefs.monitoredPackages,
      )
      val pending = outcome.pending
      if (pending == null) {
        ListenerDiagnosticsStore.recordLastNotification(
          context = applicationContext,
          packageName = packageName,
          atMillis = postTime,
          result = "descartada: ${outcome.discardReason?.label ?: "não reconhecida"}",
        )
        return@launch
      }

      val enqueued = appContainer.financeRepository.enqueueNotification(pending)
      val result = when {
        enqueued is AppResult.Success && enqueued.data ->
          "aceita para aprovação"
        enqueued is AppResult.Success ->
          "descartada: duplicada"
        else -> "descartada: erro ao enfileirar"
      }
      ListenerDiagnosticsStore.recordLastNotification(
        context = applicationContext,
        packageName = packageName,
        atMillis = postTime,
        result = result,
      )
    }
  }

  /** Textos do MessagingStyle, quando o banco posta nesse formato. */
  private fun messagingTexts(notification: Notification): List<String?> {
    return try {
      NotificationCompat.MessagingStyle
        .extractMessagingStyleFromNotification(notification)
        ?.messages
        ?.map { it.text?.toString() }
        .orEmpty()
    } catch (e: Exception) {
      SafeLogger.w("NotificationListener", "MessagingStyle ilegível.", e)
      emptyList()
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

    /**
     * Pede ao Android para reconectar o serviço de leitura sem o usuário
     * precisar desligar/religar o acesso nas configurações.
     */
    fun requestRebind(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        requestRebind(ComponentName(context, FinanceNotificationListenerService::class.java))
      }
    }
  }
}
