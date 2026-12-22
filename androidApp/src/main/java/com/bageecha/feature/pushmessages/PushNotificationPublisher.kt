package com.bageecha.feature.pushmessages

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bageecha.MainActivity
import com.bageecha.R
import com.bageecha.feature.pushmessages.domain.PushMessages

/**
 * Shows push messages on the "Updates and news" channel, which people can switch off on its own in
 * the phone's settings without losing their plant reminders.
 */
internal class PushNotificationPublisher(private val context: Context) {
    /**
     * Firebase shows messages that arrive while the app is in the background itself, on the channel
     * named in the manifest, so the channel has to exist from the first launch.
     */
    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.push_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.push_channel_description)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Shows a message that arrived while the app was open. Does nothing without a title or text. */
    fun show(title: String?, body: String?, open: String?) {
        if (title.isNullOrBlank() && body.isNullOrBlank()) return
        createChannel()
        if (!canNotify()) return

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.bageecha.shared.R.drawable.ic_notification_sprout)
            .setColor(ContextCompat.getColor(context, R.color.push_accent))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppPendingIntent(open))
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_TAG, nextId(), notification)
        } catch (_: SecurityException) {
            // Permission can change between the check and the notify call.
        }
    }

    private fun canNotify(): Boolean {
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permitted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Opens the app; MainActivity passes the "open" value on to the screen it names. */
    private fun openAppPendingIntent(open: String?): PendingIntent = PendingIntent.getActivity(
        context,
        nextId(),
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            open?.let { putExtra(PushMessages.OPEN_KEY, it) }
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun nextId(): Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()

    companion object {
        /** Also named in the manifest, for messages Firebase shows itself. */
        const val CHANNEL_ID = "updates_news"
        private const val NOTIFICATION_TAG = "push"
    }
}
