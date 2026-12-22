@file:Suppress("MagicNumber")

package com.bageecha.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.resources.Res
import com.bageecha.resources.ai_cloud
import com.bageecha.resources.naming_failed
import com.bageecha.resources.naming_failed_one
import com.bageecha.resources.naming_progress
import com.bageecha.resources.naming_progress_one
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.AiInk
import com.bageecha.ui.theme.AiWash
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/**
 * "Naming 2 plants…" while the AI names plants saved before it had named them from their photo; once
 * it is done, how many it couldn't name, for the owner to name. Draws nothing when there are neither.
 */
@Composable
fun NamingBanner(
    waiting: Int,
    failed: Int,
    modifier: Modifier = Modifier,
) {
    if (waiting <= 0 && failed <= 0) return
    val naming = waiting > 0
    Row(
        modifier
            .fillMaxWidth()
            .background(if (naming) AiWash else CareWash, Shapes.Tile)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        if (naming) {
            WaitingRing(color = AiInk)
            Text(
                if (waiting == 1) {
                    stringResource(Res.string.naming_progress_one)
                } else {
                    stringResource(Res.string.naming_progress, waiting)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = AiInk,
                modifier = Modifier.weight(1f),
            )
            AiBadge(stringResource(Res.string.ai_cloud))
        } else {
            Icon(Icons.Rounded.Edit, contentDescription = null, tint = CareInk, modifier = Modifier.size(Dimens.Icon))
            Text(
                if (failed == 1) {
                    stringResource(Res.string.naming_failed_one)
                } else {
                    stringResource(Res.string.naming_failed, failed)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = CareInk,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** A small spinner; a still ring when motion is cut down. */
@Composable
fun WaitingRing(
    modifier: Modifier = Modifier,
    color: Color = Leaf,
) {
    if (motionEnabled()) {
        CircularProgressIndicator(color = color, strokeWidth = 2.5.dp, modifier = modifier.size(22.dp))
    } else {
        CircularProgressIndicator(
            progress = { 0.3f },
            color = color,
            strokeWidth = 2.5.dp,
            modifier = modifier.size(22.dp),
        )
    }
}
