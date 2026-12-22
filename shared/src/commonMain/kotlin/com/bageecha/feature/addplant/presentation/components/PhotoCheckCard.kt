@file:Suppress("MagicNumber")

package com.bageecha.feature.addplant.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.bageecha.feature.addplant.presentation.PhotoCheck
import com.bageecha.resources.Res
import com.bageecha.resources.a11y_your_photo
import com.bageecha.resources.add_photo_body
import com.bageecha.resources.add_photo_failed
import com.bageecha.resources.add_photo_filled
import com.bageecha.resources.add_photo_not_plant
import com.bageecha.resources.add_photo_result
import com.bageecha.resources.add_photo_retake
import com.bageecha.resources.add_photo_save_now
import com.bageecha.resources.add_photo_take
import com.bageecha.resources.add_photo_title
import com.bageecha.resources.ai_cloud
import com.bageecha.resources.scan_sure
import com.bageecha.ui.components.AiBadge
import com.bageecha.ui.components.AiWaitingPhoto
import com.bageecha.ui.components.AiWaitingText
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.components.rememberAiWaitStage
import com.bageecha.ui.photo.rememberTakePhoto
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

/**
 * Take a photo and the cloud AI names the plant and fills in the form below. The photo is sent for
 * that answer, and a small copy of it is kept with the new plant as its photo. With [canNameLater],
 * the owner is told while the AI looks that they can save straight away.
 */
@Composable
fun PhotoCheckCard(
    check: PhotoCheck,
    onPhotoTaken: (ByteArray?) -> Unit,
    modifier: Modifier = Modifier,
    canNameLater: Boolean = false,
) {
    val takePhoto = rememberTakePhoto(onPhotoTaken)
    SoftCard(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
        when (check) {
            PhotoCheck.None -> TakePhotoPrompt(takePhoto)

            is PhotoCheck.Looking -> PhotoRow(check.photo, waiting = true) {
                AiWaitingText(rememberAiWaitStage(check.photo))
                if (canNameLater) {
                    Text(
                        stringResource(Res.string.add_photo_save_now),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Forest,
                    )
                }
            }

            is PhotoCheck.Named -> PhotoRow(check.photo) { NamedPlant(check, takePhoto) }

            is PhotoCheck.NotAPlant -> PhotoRow(check.photo) {
                Problem(stringResource(Res.string.add_photo_not_plant), takePhoto)
            }

            is PhotoCheck.Failed -> PhotoRow(check.photo) {
                Problem(stringResource(Res.string.add_photo_failed), takePhoto)
            }
        }
    }
}

@Composable
private fun TakePhotoPrompt(takePhoto: () -> Unit) {
    Text(
        stringResource(Res.string.add_photo_title),
        style = MaterialTheme.typography.titleMedium,
        color = Forest,
    )
    Text(
        stringResource(Res.string.add_photo_body),
        style = MaterialTheme.typography.bodySmall,
        color = InkSoft,
    )
    PrimaryButton(onClick = takePhoto, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
        Text(stringResource(Res.string.add_photo_take))
    }
}

@Composable
private fun NamedPlant(
    check: PhotoCheck.Named,
    takePhoto: () -> Unit,
) {
    AiBadge(stringResource(Res.string.ai_cloud))
    Text(
        stringResource(Res.string.add_photo_result, check.guess.name),
        style = MaterialTheme.typography.titleMedium,
        color = Forest,
    )
    val detail = listOfNotNull(
        check.guess.scientificName,
        stringResource(Res.string.scan_sure, check.guess.confidencePercent),
    ).joinToString(" · ")
    Text(detail, style = MaterialTheme.typography.bodySmall, color = InkSoft)
    Text(
        stringResource(Res.string.add_photo_filled),
        style = MaterialTheme.typography.bodySmall,
        color = Leaf,
    )
    RetakeButton(takePhoto)
}

@Composable
private fun Problem(
    text: String,
    takePhoto: () -> Unit,
) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = CareInk)
    RetakeButton(takePhoto)
}

/** The photo on the left (dimmed under a spinner while [waiting]), what the AI made of it on the right. */
@Composable
private fun PhotoRow(
    photo: ByteArray,
    waiting: Boolean = false,
    content: @Composable () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12)) {
        if (waiting) {
            AiWaitingPhoto(photo, Modifier.size(84.dp))
        } else {
            Thumbnail(photo)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
    }
}

@Composable
private fun Thumbnail(photo: ByteArray) {
    val image = remember(photo) { runCatching { photo.decodeToImageBitmap() }.getOrNull() }
    Box(Modifier.size(84.dp).clip(Shapes.Tile).background(LeafWash), contentAlignment = Alignment.Center) {
        if (image != null) {
            Image(
                image,
                contentDescription = stringResource(Res.string.a11y_your_photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(84.dp),
            )
        }
    }
}

@Composable
private fun RetakeButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(
            Icons.Rounded.PhotoCamera,
            contentDescription = null,
            tint = Leaf,
            modifier = Modifier.size(Dimens.IconSmall),
        )
        Text(stringResource(Res.string.add_photo_retake), color = Leaf, modifier = Modifier.padding(start = 6.dp))
    }
}
