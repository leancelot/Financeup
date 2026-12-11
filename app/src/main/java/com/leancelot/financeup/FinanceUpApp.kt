package com.leancelot.financeup

import android.app.Application
import com.leancelot.financeup.core.drive.DriveBackupScheduler
import com.leancelot.financeup.core.security.SafeLogger
import com.leancelot.financeup.di.AppContainer
import com.leancelot.financeup.service.NotificationChannels
import com.leancelot.financeup.service.ReminderScheduler
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FinanceUpApp : Application() {
  lateinit var container: AppContainer
    private set

  private val appScope = CoroutineScope(
    SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, throwable ->
      SafeLogger.e("FinanceUpApp", "Erro controlado na inicializacao.", throwable)
    },
  )

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    NotificationChannels.ensureCreated(this)
    ReminderScheduler.ensurePeriodicReminders(this)

    appScope.launch {
      container.financeRepository.ensureSeeded()
      val prefs = container.preferencesRepository.getCurrentPreferences()
      if (prefs.autoBackupEnabled) {
        DriveBackupScheduler.scheduleDailyBackup(this@FinanceUpApp)
      }
    }
  }
}
