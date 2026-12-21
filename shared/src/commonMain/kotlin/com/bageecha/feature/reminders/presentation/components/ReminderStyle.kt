package com.bageecha.feature.reminders.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.bageecha.feature.reminders.domain.ReminderType
import com.bageecha.resources.Res
import com.bageecha.resources.reminder_check
import com.bageecha.resources.reminder_feed
import com.bageecha.resources.reminder_mist
import com.bageecha.resources.reminder_water
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.FeedInk
import com.bageecha.ui.theme.FeedWash
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.WaterInk
import com.bageecha.ui.theme.WaterWash
import org.jetbrains.compose.resources.StringResource

/** Icon and colours for each kind of reminder, as in the prototype. */
data class ReminderStyle(val icon: ImageVector, val wash: Color, val ink: Color, val label: StringResource)

val ReminderType.style: ReminderStyle
    get() = when (this) {
        ReminderType.Water -> ReminderStyle(Icons.Rounded.WaterDrop, WaterWash, WaterInk, Res.string.reminder_water)
        ReminderType.Feed -> ReminderStyle(Icons.Rounded.Eco, FeedWash, FeedInk, Res.string.reminder_feed)
        ReminderType.Mist -> ReminderStyle(Icons.Rounded.Air, LeafWash, Leaf, Res.string.reminder_mist)
        ReminderType.Check -> ReminderStyle(Icons.Rounded.CenterFocusWeak, CareWash, CareInk, Res.string.reminder_check)
    }
