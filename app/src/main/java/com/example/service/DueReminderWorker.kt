package com.example.service

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.FinanceUpApp
import com.example.MainActivity
import com.example.R
import com.example.core.security.SafeLogger
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import java.util.concurrent.TimeUnit

class DueReminderWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    return runCatching {
      val container = (applicationContext as? FinanceUpApp)?.container ?: return Result.success()
      NotificationChannels.ensureCreated(applicationContext)

      if (!canPostNotifications(applicationContext)) {
        return Result.success()
      }

      val activeReminders = container.financeRepository.getActiveRemindersOnce()
      if (activeReminders.isEmpty()) return Result.success()

      val startToday = DateUtils.startOfTodayMillis()
      val endToday = DateUtils.endOfTodayMillis()

      val dueItems = activeReminders.filter { tx ->
        val due = tx.dueDateMillis ?: return@filter false
        val notifyWindowStart = DateUtils.addDays(startToday, tx.reminderDaysBefore)
        due <= DateUtils.addDays(endToday, tx.reminderDaysBefore) && notifyWindowStart >= startToday
      }

      if (dueItems.isEmpty()) return Result.success()

      val intent = Intent(applicationContext, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      val pendingIntent = PendingIntent.getActivity(
        applicationContext,
        1001,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val manager = NotificationManagerCompat.from(applicationContext)
      dueItems.take(5).forEach { tx ->
        val due = tx.dueDateMillis ?: return@forEach
        val statusText = when {
          due < startToday -> "Venceu em ${DateUtils.formatDayMonth(due)}"
          due <= endToday -> "Vence hoje"
          else -> "Vence em ${DateUtils.formatDayMonth(due)}"
        }
        val content = "${tx.title} • ${CurrencyFormatter.formatCents(tx.amountCents)} ($statusText)"

        val notification = NotificationCompat.Builder(applicationContext, NotificationChannels.CHANNEL_REMINDERS)
          .setSmallIcon(R.mipmap.ic_launcher_round)
          .setContentTitle("Lembrete de pagamento • financeup")
          .setContentText(content)
          .setStyle(NotificationCompat.BigTextStyle().bigText(content))
          .setPriority(NotificationCompat.PRIORITY_DEFAULT)
          .setAutoCancel(true)
          .setContentIntent(pendingIntent)
          .build()

        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
          ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.POST_NOTIFICATIONS,
          ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
          try {
            manager.notify(2000 + tx.id.toInt(), notification)
          } catch (secEx: SecurityException) {
            SafeLogger.w("DueReminderWorker", "Permissao de notificacao revogada em runtime.", secEx)
          }
        }
      }
      Result.success()
    }.getOrElse { throwable ->
      SafeLogger.w("DueReminderWorker", "Falha controlada ao processar lembretes.", throwable)
      Result.retry()
    }
  }

  private fun canPostNotifications(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }
}

object ReminderScheduler {
  private const val PERIODIC_WORK_NAME = "financeup_due_reminders_periodic"
  private const val IMMEDIATE_WORK_NAME = "financeup_due_reminders_check"

  private fun safeWorkManager(context: Context): WorkManager? {
    return runCatching {
      if (!WorkManager.isInitialized()) {
        WorkManager.initialize(
          context.applicationContext,
          androidx.work.Configuration.Builder().build(),
        )
      }
      WorkManager.getInstance(context.applicationContext)
    }.onFailure {
      SafeLogger.w("ReminderScheduler", "WorkManager indisponivel no momento.", it)
    }.getOrNull()
  }

  fun ensurePeriodicReminders(context: Context) {
    val wm = safeWorkManager(context) ?: return
    val request = PeriodicWorkRequestBuilder<DueReminderWorker>(12, TimeUnit.HOURS)
      .build()
    wm.enqueueUniquePeriodicWork(
      PERIODIC_WORK_NAME,
      ExistingPeriodicWorkPolicy.KEEP,
      request,
    )
  }

  fun checkNow(context: Context) {
    val wm = safeWorkManager(context) ?: return
    val request = OneTimeWorkRequestBuilder<DueReminderWorker>().build()
    wm.enqueueUniqueWork(
      IMMEDIATE_WORK_NAME,
      ExistingWorkPolicy.REPLACE,
      request,
    )
  }
}
