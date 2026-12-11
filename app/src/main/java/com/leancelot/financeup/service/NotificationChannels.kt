package com.leancelot.financeup.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.leancelot.financeup.R

object NotificationChannels {
  const val CHANNEL_REMINDERS = "financeup_reminders"
  const val CHANNEL_BACKUP = "financeup_backup"

  fun ensureCreated(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return

      val reminderChannel = NotificationChannel(
        CHANNEL_REMINDERS,
        context.getString(R.string.reminder_channel_name),
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = context.getString(R.string.reminder_channel_desc)
      }

      val backupChannel = NotificationChannel(
        CHANNEL_BACKUP,
        context.getString(R.string.backup_channel_name),
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = context.getString(R.string.backup_channel_desc)
      }

      manager.createNotificationChannel(reminderChannel)
      manager.createNotificationChannel(backupChannel)
    }
  }
}
