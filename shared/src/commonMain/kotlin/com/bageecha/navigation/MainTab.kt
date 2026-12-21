package com.bageecha.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.graphics.vector.ImageVector
import com.bageecha.resources.Res
import com.bageecha.resources.nav_garden
import com.bageecha.resources.nav_reminders
import com.bageecha.resources.nav_settings
import com.bageecha.resources.nav_today
import org.jetbrains.compose.resources.StringResource

/** The four places in the bottom bar. */
enum class MainTab(val destination: AppDestination, val label: StringResource, val icon: ImageVector) {
    Today(AppDestination.Today, Res.string.nav_today, Icons.Rounded.Spa),
    Garden(AppDestination.Garden, Res.string.nav_garden, Icons.Rounded.GridView),
    Reminders(AppDestination.Reminders, Res.string.nav_reminders, Icons.Rounded.NotificationsNone),
    Settings(AppDestination.Settings, Res.string.nav_settings, Icons.Rounded.Settings),
}
