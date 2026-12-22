@file:Suppress("MagicNumber")

package com.bageecha.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bageecha.ui.theme.AiInk
import com.bageecha.ui.theme.AiWash
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.Shapes

/** The sparkle pill that marks every AI answer, and says where the AI ran. */
@Composable
fun AiBadge(
    label: String,
    modifier: Modifier = Modifier,
    tone: AiBadgeTone = AiBadgeTone.Light,
) {
    val (background, content) = when (tone) {
        AiBadgeTone.Light -> AiWash to AiInk
        AiBadgeTone.Dark -> Color.White.copy(alpha = DARK_WASH) to Color.White
        AiBadgeTone.Plus -> ForestFill to Lime
    }
    Row(
        modifier = modifier
            .background(background, Shapes.Pill)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = content, modifier = Modifier.size(12.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = content, maxLines = 1)
    }
}

private const val DARK_WASH = 0.16f
