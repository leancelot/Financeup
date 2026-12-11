package com.leancelot.financeup.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.leancelot.financeup.FinanceUpApp
import com.leancelot.financeup.core.drive.DriveBackupScheduler
import com.leancelot.financeup.core.security.SafeLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        ReminderScheduler.ensurePeriodicReminders(context.applicationContext)
        val container = (context.applicationContext as? FinanceUpApp)?.container
        val prefs = container?.preferencesRepository?.getCurrentPreferences()
        if (prefs?.autoBackupEnabled == true) {
          DriveBackupScheduler.scheduleDailyBackup(context.applicationContext)
        }
      } catch (t: Throwable) {
        SafeLogger.w("ReminderBootReceiver", "Falha controlada ao reagendar apos boot.", t)
      } finally {
        pendingResult.finish()
      }
    }
  }
}
