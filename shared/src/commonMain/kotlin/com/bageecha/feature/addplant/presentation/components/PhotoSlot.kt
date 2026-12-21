@file:Suppress("MagicNumber")

package com.bageecha.feature.addplant.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bageecha.feature.addplant.presentation.PhotoStep
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.resources.Res
import com.bageecha.resources.add_looking
import com.bageecha.resources.add_photo_hint
import com.bageecha.resources.add_take_photo
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.motion.bouncySpring
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** The photo box: take a photo, wait while the leaves are read, then the plant. */
@Composable
fun PhotoSlot(
    step: PhotoStep,
    kind: PlantKind?,
    onTakePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onTakePhoto,
        enabled = step == PhotoStep.Empty,
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .then(if (step == PhotoStep.Taken) Modifier else Modifier.border(2.dp, Color(0xFFB8D8C2), Shapes.Card)),
        shape = Shapes.Card,
        color = Color.White,
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = { (fadeIn() + scaleIn(bouncySpring(), initialScale = 0.8f)) togetherWith fadeOut() },
            label = "photoStep",
        ) { current ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when (current) {
                    PhotoStep.Empty -> EmptyPhoto()

                    PhotoStep.Looking -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = Leaf)
                        Text(
                            stringResource(Res.string.add_looking),
                            style = MaterialTheme.typography.titleSmall,
                            color = Forest,
                        )
                    }

                    PhotoStep.Taken -> Box(
                        Modifier.fillMaxSize().background(
                            Brush.radialGradient(listOf(Color(0xFFF3F8EE), Color(0xFFDDEED6))),
                        ),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        PlantArt(kind ?: PlantKind.Jasmine, size = 170.dp, swaying = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPhoto() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(56.dp).background(LeafWash, Shapes.Tile), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = Leaf)
        }
        Text(stringResource(Res.string.add_take_photo), style = MaterialTheme.typography.titleMedium, color = Forest)
        Text(stringResource(Res.string.add_photo_hint), style = MaterialTheme.typography.bodySmall, color = InkSoft)
    }
}
