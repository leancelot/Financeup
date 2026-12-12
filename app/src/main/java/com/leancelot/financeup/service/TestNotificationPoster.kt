package com.leancelot.financeup.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.leancelot.financeup.R
import com.leancelot.financeup.core.notifications.TestNotification
import com.leancelot.financeup.core.security.SafeLogger

/**
 * Posta a notificação real de teste dos ajustes, para o usuário ver o
 * aviso do sistema e confirmar que o FinanceUp pode mostrar notificações.
 * Retorna false (sem quebrar) quando a permissão de postar está negada.
 */
object TestNotificationPoster {
  private const val TEST_NOTIFICATION_ID = 4242

  fun post(context: Context): Boolean {
    val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    if (!canPost) return false

    return try {
      NotificationChannels.ensureCreated(context)
      val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_TEST)
        .setSmallIcon(R.mipmap.ic_launcher_round)
        .setContentTitle(TestNotification.SYSTEM_TITLE)
        .setContentText(TestNotification.SYSTEM_TEXT)
        .setStyle(NotificationCompat.BigTextStyle().bigText(TestNotification.SYSTEM_TEXT))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .build()
      NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
      true
    } catch (e: SecurityException) {
      SafeLogger.w("TestNotification", "Permissao de notificacao revogada em runtime.", e)
      false
    }
  }
}
