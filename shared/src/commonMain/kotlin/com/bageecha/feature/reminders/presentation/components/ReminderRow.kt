@file:Suppress("MagicNumber")

package com.bageecha.feature.reminders.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.core.format.DateFormats
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.resources.Res
import com.bageecha.resources.a11y_reminder_switch
import com.bageecha.resources.reminder_row_title
import com.bageecha.resources.reminders_edit
import com.bageecha.resources.reminders_every_day
import com.bageecha.resources.reminders_whole_garden
import com.bageecha.ui.components.BageechaSwitch
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.locale.LocalDateNames
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Shapes
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.stringResource

/** A reminder: its time on the left, then what it is and its on/off switch. */
@Composable
fun ReminderRow(
    reminder: Reminder,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fade by animateFloatAsState(if (reminder.isOn) 1f else 0.55f, label = "reminderFade")
    val style = reminder.type.style
    val time = DateFormats.time(reminder.time, dropZeroMinutes = true, names = LocalDateNames.current)
    val place = reminder.bedName ?: stringResource(Res.string.reminders_whole_garden)
    val title = stringResource(Res.string.reminder_row_title, stringResource(style.label), place)
    val repeat = repeatText(reminder)
    val editLabel = stringResource(Res.string.reminders_edit)
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        Text(
            time,
            style = MaterialTheme.typography.labelMedium,
            color = Forest,
            // Read as part of the card next to it, so the reminder is one stop for a screen reader.
            modifier = Modifier.width(64.dp).clearAndSetSemantics {},
        )
        SoftCard(
            Modifier
                .weight(1f)
                .clip(Shapes.Tile)
                .clickable(role = Role.Button, onClickLabel = editLabel, onClick = onEdit)
                .semantics { contentDescription = "$time, $title, $repeat" },
            shape = Shapes.Tile,
            contentPadding = 12.dp,
        ) {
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
                    Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
                    Text(repeat, style = MaterialTheme.typography.bodySmall, color = InkSoft)
                }
                BageechaSwitch(
                    checked = reminder.isOn,
                    onCheckedChange = { onToggle() },
                    label = stringResource(Res.string.a11y_reminder_switch, title, time),
                )
            }
        }
    }
}

/** "Every day", or the days it repeats on, such as "Mon, Thu". */
@Composable
private fun repeatText(reminder: Reminder): String = if (reminder.isDaily) {
    stringResource(Res.string.reminders_every_day)
} else {
    val names = LocalDateNames.current
    DayOfWeek.entries.filter { it in reminder.days }.joinToString(", ") { DateFormats.shortDayName(it, names) }
}
