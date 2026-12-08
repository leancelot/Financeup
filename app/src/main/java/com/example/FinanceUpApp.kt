package com.example

import android.app.Application
import com.example.core.drive.DriveBackupScheduler
import com.example.core.security.SafeLogger
import com.example.di.AppContainer
import com.example.service.NotificationChannels
import com.example.service.ReminderScheduler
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
