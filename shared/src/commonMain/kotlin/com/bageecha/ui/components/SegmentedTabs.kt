@file:Suppress("MagicNumber")

package com.bageecha.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bageecha.ui.motion.gentleSpring
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Line
import com.bageecha.ui.theme.Shapes

/** A row of equal tabs with a white thumb that springs to the picked one. */
@Composable
fun SegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Line, Shapes.Tile)
            .padding(4.dp),
    ) {
        val tabWidth = maxWidth / labels.size
        val thumbOffset by animateDpAsState(tabWidth * selectedIndex, gentleSpring(), label = "tabThumb")
        Box(
            Modifier
                .offset(x = thumbOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .shadow(2.dp, Shapes.Small)
                .background(Color.White, Shapes.Small),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight().selectableGroup()) {
            labels.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Forest else InkSoft,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
