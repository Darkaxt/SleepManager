package com.med.sleepmanager.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.med.sleepmanager.MainActivity
import com.med.sleepmanager.R
import com.med.sleepmanager.update.UpdateNotifier

/** Tells the user after wake that an app kept the device awake. */
internal object SleepBlockedNotifier {
    private const val CHANNEL_ID = "sleepmanager_sleep_blocked"
    private const val NOTIFICATION_ID = 5231

    fun notify(context: Context, appName: String) {
        if (!UpdateNotifier.notificationsAllowed(context)) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.blocked_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
        )
        val open =
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        manager.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_sleepmanager)
                .setContentTitle(context.getString(R.string.blocked_title, appName))
                .setContentText(context.getString(R.string.blocked_notification_text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }
}
