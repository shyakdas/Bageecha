@file:Suppress("MagicNumber")

package com.bageecha.ui.photo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bageecha.resources.Res
import com.bageecha.resources.a11y_your_photo
import com.bageecha.resources.add_photo_retake
import com.bageecha.resources.add_photo_take
import com.bageecha.resources.camera_close
import com.bageecha.resources.camera_failed
import com.bageecha.resources.camera_gallery
import com.bageecha.resources.camera_hint
import com.bageecha.resources.camera_light_off
import com.bageecha.resources.camera_light_on
import com.bageecha.resources.camera_unavailable
import com.bageecha.resources.camera_use
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.motion.pressScale
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.CameraDark
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

/**
 * Bageecha's own camera, full screen on [CameraDark]: the live picture ([preview], drawn by the
 * platform) with a leaf-green frame to fit the plant in, a big round shutter, the light and "Pick
 * from gallery"; then the photo with Use photo and Retake. Stateless: state in, lambdas out.
 * [failed] says the last shot didn't work.
 */
@Composable
fun CameraScreen(
    stage: CameraStage,
    onClose: () -> Unit,
    onShutter: () -> Unit,
    onGallery: () -> Unit,
    onUse: () -> Unit,
    onRetake: () -> Unit,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    light: CameraLight = CameraLight.None,
    onToggleLight: () -> Unit = {},
    failed: Boolean = false,
    preview: @Composable () -> Unit = {},
) {
    val live = stage == CameraStage.Live || stage == CameraStage.Taking
    Box(modifier.fillMaxSize().background(CameraDark)) {
        when (stage) {
            CameraStage.Live, CameraStage.Taking -> preview()
            is CameraStage.Review -> ReviewPhoto(stage.photo)
            else -> Unit
        }
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(Dimens.Gap16),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        ) {
            TopControls(if (live) light else CameraLight.None, onClose, onToggleLight)
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                when (stage) {
                    CameraStage.Live, CameraStage.Taking -> FrameGuide(failed)
                    is CameraStage.NoAccess -> AccessMessage(stage.canAsk, onAllow, onOpenSettings)
                    CameraStage.Unavailable -> CameraMessage(body = stringResource(Res.string.camera_unavailable))
                    is CameraStage.Review -> Unit
                }
            }
            when (stage) {
                CameraStage.Live -> LiveControls(busy = false, onShutter = onShutter, onGallery = onGallery)
                CameraStage.Taking -> LiveControls(busy = true, onShutter = onShutter, onGallery = onGallery)
                is CameraStage.Review -> ReviewControls(onUse, onRetake)
                is CameraStage.NoAccess, CameraStage.Unavailable -> GalleryButton(onGallery)
            }
        }
    }
}

@Composable
private fun ReviewPhoto(photo: ByteArray) {
    val image = remember(photo) { runCatching { photo.decodeToImageBitmap() }.getOrNull() }
    if (image != null) {
        Image(
            image,
            contentDescription = stringResource(Res.string.a11y_your_photo),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** The rounded frame to fit the plant in, with a short hint above it (or why the last shot failed). */
@Composable
private fun FrameGuide(failed: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap14),
    ) {
        Text(
            stringResource(if (failed) Res.string.camera_failed else Res.string.camera_hint),
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(Shapes.Pill)
                .background(CameraDark.copy(alpha = 0.6f))
                .padding(horizontal = Dimens.Gap16, vertical = Dimens.Gap8)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        Box(Modifier.fillMaxWidth(0.84f).aspectRatio(0.8f).border(3.dp, Lime, FrameShape))
    }
}

@Composable
private fun TopControls(light: CameraLight, onClose: () -> Unit, onToggleLight: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton(Icons.Rounded.Close, stringResource(Res.string.camera_close), onClose)
        if (light != CameraLight.None) {
            val on = light == CameraLight.On
            RoundIconButton(
                icon = if (on) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                description = stringResource(if (on) Res.string.camera_light_off else Res.string.camera_light_on),
                onClick = onToggleLight,
                selected = on,
            )
        }
    }
}

@Composable
private fun RoundIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = Modifier.size(Dimens.ButtonHeight).pressScale(interaction),
        shape = CircleShape,
        color = if (selected) Lime else ControlFill,
        contentColor = if (selected) OnLime else Color.White,
        interactionSource = interaction,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(Dimens.IconLarge))
        }
    }
}

@Composable
private fun LiveControls(busy: Boolean, onShutter: () -> Unit, onGallery: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
    ) {
        Shutter(busy, onShutter)
        GalleryButton(onGallery, enabled = !busy)
    }
}

/** The big round shutter: a white ring around a lime button, easy to hit. */
@Composable
private fun Shutter(busy: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val label = stringResource(Res.string.add_photo_take)
    Surface(
        onClick = onClick,
        enabled = !busy,
        modifier = Modifier.size(ShutterSize).pressScale(interaction).semantics { contentDescription = label },
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(4.dp, Color.White),
        interactionSource = interaction,
    ) {
        Box(Modifier.padding(7.dp).clip(CircleShape).background(Lime), contentAlignment = Alignment.Center) {
            if (busy) CircularProgressIndicator(color = OnLime, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
        }
    }
}

@Composable
private fun GalleryButton(onClick: () -> Unit, enabled: Boolean = true) {
    PrimaryButton(onClick = onClick, enabled = enabled, containerColor = ControlFill, contentColor = Color.White) {
        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
        Text(stringResource(Res.string.camera_gallery))
    }
}

@Composable
private fun ReviewControls(onUse: () -> Unit, onRetake: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12)) {
        PrimaryButton(
            onClick = onRetake,
            modifier = Modifier.weight(1f).riseIn(0),
            containerColor = ControlFill,
            contentColor = Color.White,
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
            Text(stringResource(Res.string.add_photo_retake))
        }
        PrimaryButton(
            onClick = onUse,
            modifier = Modifier.weight(1f).riseIn(1),
            containerColor = Lime,
            contentColor = OnLime,
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(Dimens.Icon))
            Text(stringResource(Res.string.camera_use))
        }
    }
}

private val ShutterSize = 84.dp
private val FrameShape = RoundedCornerShape(32.dp)

/** See-through white behind the camera's own buttons, so the picture shows through. */
private val ControlFill = Color.White.copy(alpha = 0.16f)
