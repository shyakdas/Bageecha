package com.bageecha.ui.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatus
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun rememberNotificationPermission(): NotificationPermission {
    val permission = remember { IosNotificationPermission() }
    // On screen, and back from Settings: read the permission again.
    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose {}
    }
    return permission
}

/** iOS shows its prompt once; after a "Don't Allow" only Settings can turn notifications on. */
private class IosNotificationPermission : NotificationPermission {
    /** Null until iOS has answered, so nothing warns about notifications that may well be on. */
    private var status by mutableStateOf<UNAuthorizationStatus?>(null)

    override val isGranted: Boolean get() = status.let { it == null || it in Allowed }
    override val canAskPhone: Boolean get() = status == UNAuthorizationStatusNotDetermined

    fun refresh() {
        UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { settings ->
            val answer = settings?.authorizationStatus
            if (answer != null) dispatch_async(dispatch_get_main_queue()) { status = answer }
        }
    }

    override fun request() {
        val options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(options) { _, _ ->
            refresh()
        }
    }

    override fun openSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }

    private companion object {
        val Allowed: Set<UNAuthorizationStatus> = setOf(
            UNAuthorizationStatusAuthorized,
            UNAuthorizationStatusProvisional,
            UNAuthorizationStatusEphemeral,
        )
    }
}
