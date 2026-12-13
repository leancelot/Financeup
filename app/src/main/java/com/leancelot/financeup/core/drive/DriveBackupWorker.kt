package com.leancelot.financeup.core.drive

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.leancelot.financeup.FinanceUpApp
import com.leancelot.financeup.core.result.AppError
import com.leancelot.financeup.core.result.AppResult
import com.leancelot.financeup.core.security.SafeLogger
import java.util.concurrent.TimeUnit

class DriveBackupWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val container = (applicationContext as? FinanceUpApp)?.container ?: return Result.success()
    val prefs = container.preferencesRepository.getCurrentPreferences()
    // Sem conta, toggle desligado ou aguardando restauração pós-reset,
    // nada é enviado (não sobrescrever o backup bom com banco vazio).
    if (prefs.awaitingRestore ||
      prefs.connectedAccountEmail.isNullOrBlank() || !prefs.autoBackupEnabled
    ) {
      return Result.success()
    }
    // Sem mudança pendente, não reenvia o mesmo backup.
    if (!DriveBackupPolicy.hasPendingChanges(prefs.lastBackupMillis, prefs.lastDataChangeMillis) &&
      prefs.lastBackupMillis != null
    ) {
      return Result.success()
    }

    return when (val result = container.driveBackupRepository.performSilentAutoBackup()) {
      is AppResult.Success -> Result.success()
      is AppResult.Error -> {
        SafeLogger.w("DriveBackupWorker", "Backup automatico adiado/falhou: ${result.error}")
        container.preferencesRepository.recordBackupError(
          "O backup automático falhou. Verifique a conexão e tente de novo.",
          result.detail,
        )
        when (result.error) {
          AppError.NetworkUnavailable, AppError.RateLimited -> {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
          }
          AppError.AuthRequired, AppError.AuthExpired, AppError.DrivePermissionDenied -> {
            // Nao insiste em loop se o usuario ainda precisa renovar consentimento
            Result.failure()
          }
          else -> if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
      }
    }
  }
}

object DriveBackupScheduler {
  private const val DAILY_BACKUP_WORK = "financeup_daily_drive_backup"
  private const val DEBOUNCED_BACKUP_WORK = "financeup_debounced_drive_backup"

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
      SafeLogger.w("DriveBackupScheduler", "WorkManager indisponivel no momento.", it)
    }.getOrNull()
  }

  fun scheduleDailyBackup(context: Context) {
    val wm = safeWorkManager(context) ?: return
    val constraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .setRequiresBatteryNotLow(true)
      .build()

    val request = PeriodicWorkRequestBuilder<DriveBackupWorker>(24, TimeUnit.HOURS)
      .setConstraints(constraints)
      .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
      .build()

    wm.enqueueUniquePeriodicWork(
      DAILY_BACKUP_WORK,
      ExistingPeriodicWorkPolicy.UPDATE,
      request,
    )
  }

  fun cancelDailyBackup(context: Context) {
    val wm = safeWorkManager(context) ?: return
    wm.cancelUniqueWork(DAILY_BACKUP_WORK)
  }

  /**
   * Agenda o envio após a janela de debounce. Cada nova alteração
   * substitui o agendamento anterior (REPLACE), agrupando mudanças
   * seguidas num envio só.
   */
  fun scheduleDebouncedBackup(context: Context, delayMillis: Long) {
    val wm = safeWorkManager(context) ?: return
    val constraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .build()
    val request = OneTimeWorkRequestBuilder<DriveBackupWorker>()
      .setConstraints(constraints)
      .setInitialDelay(delayMillis.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
      .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
      .build()
    wm.enqueueUniqueWork(
      DEBOUNCED_BACKUP_WORK,
      ExistingWorkPolicy.REPLACE,
      request,
    )
  }

  fun cancelAllBackups(context: Context) {
    val wm = safeWorkManager(context) ?: return
    wm.cancelUniqueWork(DAILY_BACKUP_WORK)
    wm.cancelUniqueWork(DEBOUNCED_BACKUP_WORK)
  }
}
