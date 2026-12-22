package com.bageecha.ui.notifications

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
actual fun rememberNotificationPermission(): NotificationPermission {
    val context = LocalContext.current
    val permission = remember(context) { AndroidNotificationPermission(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permission.refresh()
    }
    SideEffect { permission.launcher = launcher }
    // Back from the phone's Settings page: read the permission again.
    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose {}
    }
    return permission
}

/** POST_NOTIFICATIONS, which only Android 13 and later ask for. */
private val PostNotifications: String? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.POST_NOTIFICATIONS else null

/**
 * Notifications are allowed when the app's notifications are on, which on Android 13+ also needs
 * POST_NOTIFICATIONS. Android shows its prompt again after one refusal (then
 * [ActivityCompat.shouldShowRequestPermissionRationale] is true) but not after two; a flag on the
 * phone tells "never asked" from "refused for good".
 */
private class AndroidNotificationPermission(private val context: Context) : NotificationPermission {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    var launcher: ActivityResultLauncher<String>? = null

    private var granted by mutableStateOf(checkGranted())
    private var canAsk by mutableStateOf(checkCanAsk())

    override val isGranted: Boolean get() = granted
    override val canAskPhone: Boolean get() = canAsk

    fun refresh() {
        granted = checkGranted()
        canAsk = checkCanAsk()
    }

    override fun request() {
        val permission = PostNotifications ?: return
        val launch = launcher ?: return
        prefs.edit { putBoolean(KEY_ASKED, true) }
        launch.launch(permission)
    }

    override fun openSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun checkGranted(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun checkCanAsk(): Boolean {
        val permission = PostNotifications
        val activity = context.findActivity()
        return when {
            permission == null -> false
            !prefs.getBoolean(KEY_ASKED, false) -> true
            activity == null -> false
            else -> ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
    }

    private companion object {
        const val PREFS = "bageecha_notifications"
        const val KEY_ASKED = "asked_post_notifications"
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
