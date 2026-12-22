package com.bageecha.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.ui.photo.rememberPlantPhoto
import com.bageecha.ui.theme.Shapes

/**
 * A plant's tile: the owner's own photo of plant [plantId] filling [shape] when there is one, so
 * plants can be told apart, or else its drawing ([artSize]) on the [kind]'s colour. The photo comes
 * from [com.bageecha.ui.photo.LocalPlantPhotos]. Size it with [modifier]. Decorative: the plant's
 * name is always shown next to it. [content] draws on top, such as a badge.
 */
@Composable
fun PlantPicture(
    kind: PlantKind,
    plantId: String?,
    artSize: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = Shapes.Tile,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val image = rememberPlantPhoto(plantId)
    Box(
        modifier
            .then(if (image != null) Modifier.clip(shape) else Modifier)
            .background(kind.tone, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            PlantArt(kind, size = artSize)
        }
        content()
    }
}
