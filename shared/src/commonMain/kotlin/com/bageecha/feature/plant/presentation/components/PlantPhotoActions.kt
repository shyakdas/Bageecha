package com.bageecha.feature.plant.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.bageecha.resources.Res
import com.bageecha.resources.plant_photo_add
import com.bageecha.resources.plant_photo_change
import com.bageecha.resources.plant_photo_remove
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import org.jetbrains.compose.resources.stringResource

/** Add or change the plant's own photo with Bageecha's camera, or take it off again. */
@Composable
fun PlantPhotoActions(
    hasPhoto: Boolean,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhotoButton(
            icon = Icons.Rounded.PhotoCamera,
            text = stringResource(if (hasPhoto) Res.string.plant_photo_change else Res.string.plant_photo_add),
            color = Leaf,
            onClick = onTakePhoto,
        )
        if (hasPhoto) {
            PhotoButton(
                icon = Icons.Rounded.DeleteOutline,
                text = stringResource(Res.string.plant_photo_remove),
                color = InkSoft,
                onClick = onRemovePhoto,
            )
        }
    }
}

@Composable
private fun PhotoButton(
    icon: ImageVector,
    text: String,
    color: Color,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(vertical = Dimens.Gap4)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(Dimens.IconSmall))
        Text(text, color = color, modifier = Modifier.padding(start = Dimens.Gap4))
    }
}
