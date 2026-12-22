package com.bageecha.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.bageecha.platform.CameraTexts
import com.bageecha.platform.PlantPhotoBridge
import com.bageecha.resources.Res
import com.bageecha.resources.add_photo_retake
import com.bageecha.resources.add_photo_take
import com.bageecha.resources.camera_access_settings
import com.bageecha.resources.camera_access_title
import com.bageecha.resources.camera_close
import com.bageecha.resources.camera_failed
import com.bageecha.resources.camera_gallery
import com.bageecha.resources.camera_hint
import com.bageecha.resources.camera_light_off
import com.bageecha.resources.camera_light_on
import com.bageecha.resources.camera_open_settings
import com.bageecha.resources.camera_unavailable
import com.bageecha.resources.camera_use
import com.bageecha.ui.motion.motionEnabled
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Bageecha's own camera, drawn in Swift (`PlantCameraViewController`) with these words. */
@OptIn(ExperimentalEncodingApi::class)
@Composable
actual fun rememberTakePhoto(onPhoto: (ByteArray?) -> Unit): () -> Unit {
    val bridge = koinInject<PlantPhotoBridge>()
    val latestOnPhoto by rememberUpdatedState(onPhoto)
    val texts by rememberUpdatedState(cameraTexts())
    val animate by rememberUpdatedState(motionEnabled())
    return {
        bridge.takePhoto(texts, animate) { base64 ->
            latestOnPhoto(base64?.let { runCatching { Base64.decode(it) }.getOrNull() })
        }
    }
}

@Composable
private fun cameraTexts() = CameraTexts(
    hint = stringResource(Res.string.camera_hint),
    failed = stringResource(Res.string.camera_failed),
    close = stringResource(Res.string.camera_close),
    shutter = stringResource(Res.string.add_photo_take),
    lightOn = stringResource(Res.string.camera_light_on),
    lightOff = stringResource(Res.string.camera_light_off),
    gallery = stringResource(Res.string.camera_gallery),
    usePhoto = stringResource(Res.string.camera_use),
    retake = stringResource(Res.string.add_photo_retake),
    accessTitle = stringResource(Res.string.camera_access_title),
    accessSettings = stringResource(Res.string.camera_access_settings),
    openSettings = stringResource(Res.string.camera_open_settings),
    unavailable = stringResource(Res.string.camera_unavailable),
)
