package com.bageecha.feature.today.presentation.screen

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import com.bageecha.resources.Res
import com.bageecha.resources.state_offline
import com.bageecha.ui.components.BannerTone
import com.bageecha.ui.components.NotificationsOffNote
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.StatusBanner
import org.jetbrains.compose.resources.stringResource

/** Offline, and notifications off: reminders are why the app exists, so that note stays until they're on. */
internal fun LazyListScope.notices(
    isOffline: Boolean,
    notificationsOff: Boolean,
    onTurnOnNotifications: () -> Unit,
) {
    if (isOffline) {
        item(key = "offline") {
            StatusBanner(stringResource(Res.string.state_offline), BannerTone.Offline, Modifier.animateItem())
        }
    }
    if (notificationsOff) {
        item(key = "notifications") {
            SoftCard(Modifier.fillMaxWidth().animateItem()) { NotificationsOffNote(onTurnOnNotifications) }
        }
    }
}
