@file:Suppress("MagicNumber")

package com.bageecha.feature.reminders.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bageecha.core.format.DateFormats
import com.bageecha.ui.locale.LocalDateNames
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.Shapes
import kotlinx.datetime.LocalDate

/** The week ahead; the picked day turns deep green. */
@Composable
fun DayStrip(
    days: List<LocalDate>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        days.forEachIndexed { index, day ->
            val on = index == selected
            val background by animateColorAsState(if (on) ForestFill else Card, label = "dayBackground")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(background, Shapes.Tile)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    DateFormats.shortDay(day, LocalDateNames.current),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (on) Lime else InkSoft,
                )
                Text(
                    day.day.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (on) Color.White else Forest,
                )
                Box(
                    Modifier.padding(
                        top = 4.dp,
                    ).size(6.dp).background(if (on) Lime else InkSoft.copy(alpha = 0.4f), CircleShape),
                )
            }
        }
    }
}
