@file:Suppress("MagicNumber")

package com.bageecha.feature.reminders.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.bageecha.core.format.DateFormats
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.ui.components.BageechaSwitch
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Shapes

/** A reminder: its time on the left, then what it is and its on/off switch. */
@Composable
fun ReminderRow(
    reminder: Reminder,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fade by animateFloatAsState(if (reminder.isOn) 1f else 0.55f, label = "reminderFade")
    val style = reminder.type.style
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        Text(
            DateFormats.time(reminder.time, dropZeroMinutes = true),
            style = MaterialTheme.typography.labelMedium,
            color = Forest,
            modifier = Modifier.width(64.dp),
        )
        SoftCard(Modifier.weight(1f), shape = Shapes.Tile, contentPadding = 12.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
            ) {
                Box(
                    Modifier.size(44.dp).alpha(fade).background(style.wash, Shapes.Small),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(style.icon, contentDescription = null, tint = style.ink)
                }
                Column(Modifier.weight(1f).alpha(fade)) {
                    Text(reminder.title, style = MaterialTheme.typography.titleSmall, color = Ink)
                    Text(reminder.detail, style = MaterialTheme.typography.bodySmall, color = InkSoft)
                }
                BageechaSwitch(checked = reminder.isOn, onCheckedChange = { onToggle() })
            }
        }
    }
}
