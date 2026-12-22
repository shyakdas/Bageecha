package com.bageecha.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.Shapes

/**
 * A card that floats at the bottom of the screen with a short message from the app (a new version,
 * an announcement). [onClose] adds a close button with [closeLabel] read out to screen readers.
 */
@Composable
fun BannerCard(
    message: String,
    colors: BannerColors,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    closeLabel: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(
        modifier
            .fillMaxWidth()
            .softShadow(Shapes.Tile)
            .background(colors.container, Shapes.Tile)
            .padding(start = Dimens.Gap16, end = Dimens.Gap4, top = Dimens.Gap4, bottom = Dimens.Gap4)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.content,
                modifier = Modifier.weight(1f).padding(vertical = Dimens.Gap12),
            )
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = closeLabel, tint = colors.content)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = Dimens.Gap8),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}
