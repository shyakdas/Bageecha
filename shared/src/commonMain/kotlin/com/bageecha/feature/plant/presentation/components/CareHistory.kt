@file:Suppress("MagicNumber")

package com.bageecha.feature.plant.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.CareEventType
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.theme.Care
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.FeedInk
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Line

/** A timeline of what was done to the plant, newest first. */
@Composable
fun CareHistory(
    rows: List<HistoryRow>,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .padding(vertical = Dimens.Gap8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
            ) {
                Box(Modifier.size(12.dp).background(row.type.dot, CircleShape))
                Column(Modifier.weight(1f)) {
                    Text(row.title, style = MaterialTheme.typography.titleSmall, color = Ink)
                    Text(row.time, style = MaterialTheme.typography.bodySmall, color = InkSoft)
                }
            }
            if (index < rows.lastIndex) {
                Box(Modifier.padding(start = 5.dp).size(width = 2.dp, height = 10.dp).background(Line))
            }
        }
    }
}

private val CareEventType.dot: Color
    get() = when (this) {
        CareEventType.Note -> Leaf
        CareEventType.Check -> Care
        CareEventType.Water -> Color(0xFF5AB4E5)
        CareEventType.Feed -> FeedInk
        CareEventType.Added -> Color(0xFFC9D2C6)
    }
