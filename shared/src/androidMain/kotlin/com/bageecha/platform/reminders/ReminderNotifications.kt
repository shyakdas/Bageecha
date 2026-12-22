package com.bageecha.platform.reminders

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bageecha.navigation.MainTab
import com.bageecha.navigation.TabRequests
import com.bageecha.shared.R

/** The "Care reminders" channel, the reminder notifications, and opening the app from one. */
object ReminderNotifications {
    private const val CHANNEL_ID = "care_reminders"
    private const val NOTIFICATION_ID = 1
    private const val EXTRA_OPEN_TAB = "bageecha.open_tab"

    /** Creates the channel, or renames it after a change of app language. */
    internal fun createChannel(context: Context, name: String, description: String) {
        val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = description
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    // areNotificationsEnabled() is false on Android 13+ until POST_NOTIFICATIONS is granted.
    @SuppressLint("MissingPermission")
    internal fun show(context: Context, alarm: StoredAlarm) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_sprout)
            .setContentTitle(alarm.title)
            .setContentText(alarm.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alarm.body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openReminders(context, alarm.id))
            .build()
        // Tagged with the reminder's id: each reminder replaces only its own notification.
        runCatching { manager.notify(alarm.id, NOTIFICATION_ID, notification) }
    }

    /**
     * Call from the activity with the intent that opened it: a tapped reminder asks for the
     * Reminders tab. The extra is taken off so a later restart of the activity doesn't ask again.
     */
    fun handleLaunch(intent: Intent?) {
        if (intent == null || intent.getStringExtra(EXTRA_OPEN_TAB) != MainTab.Reminders.name) return
        intent.removeExtra(EXTRA_OPEN_TAB)
        TabRequests.request(MainTab.Reminders)
    }

    private fun openReminders(context: Context, id: String): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        // Brings back the open app (its activity gets onNewIntent) or starts it.
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        launch.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        launch.putExtra(EXTRA_OPEN_TAB, MainTab.Reminders.name)
        return PendingIntent.getActivity(
            context,
            id.hashCode(),
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
