package com.bageecha.ui.photo

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Bageecha's own camera (CameraX) in a full-screen dialog, with "Pick from gallery" (the photo
 * picker, which needs no permission). The camera permission is asked for when the camera opens.
 */
@Composable
actual fun rememberTakePhoto(onPhoto: (ByteArray?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnPhoto by rememberUpdatedState(onPhoto)
    val camera = remember { InAppCamera() }
    val permission = rememberCameraPermission()
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) camera.load(scope) { PhotoJpeg.fromUri(context, uri) }
    }
    if (camera.isOpen) {
        CameraDialog(
            camera = camera,
            permission = permission,
            scope = scope,
            onGallery = {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDone = { photo ->
                camera.close()
                latestOnPhoto(photo)
            },
        )
    }
    return camera::open
}

@Composable
private fun CameraDialog(
    camera: InAppCamera,
    permission: CameraPermission,
    scope: CoroutineScope,
    onGallery: () -> Unit,
    onDone: (ByteArray?) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        if (!permission.isGranted && permission.canAsk) permission.request()
    }
    Dialog(
        onDismissRequest = { onDone(null) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val session = camera.session
        CameraScreen(
            stage = camera.stage(permission),
            onClose = { onDone(null) },
            onShutter = { camera.shoot(context, scope) },
            onGallery = onGallery,
            onUse = { onDone(camera.photo) },
            onRetake = camera::retake,
            onAllow = permission::request,
            onOpenSettings = permission::openSettings,
            light = when {
                !session.hasLight -> CameraLight.None
                session.lightOn -> CameraLight.On
                else -> CameraLight.Off
            },
            onToggleLight = session::toggleLight,
            failed = camera.failed,
            preview = { CameraPreview(session, lifecycleOwner, camera::markUnavailable) },
        )
    }
}

/** The in-app camera's state: open or not, the photo to use or retake, and whether a shot failed. */
@Stable
private class InAppCamera {
    val session = CameraSession()

    var isOpen by mutableStateOf(false)
        private set

    var photo by mutableStateOf<ByteArray?>(null)
        private set

    var failed by mutableStateOf(false)
        private set

    private var busy by mutableStateOf(false)
    private var unavailable by mutableStateOf(false)

    fun open() {
        photo = null
        busy = false
        failed = false
        unavailable = false
        isOpen = true
    }

    fun close() {
        isOpen = false
        photo = null
        busy = false
    }

    fun retake() {
        photo = null
        failed = false
    }

    fun markUnavailable() {
        unavailable = true
    }

    fun shoot(context: Context, scope: CoroutineScope) {
        if (busy) return
        busy = true
        failed = false
        session.takePicture(context) { captured ->
            if (captured == null) {
                busy = false
                failed = true
            } else {
                load(scope) { PhotoJpeg.fromCamera(captured.bytes, captured.rotationDegrees) }
            }
        }
    }

    /** Shrinks the photo off the main thread, then shows it to use or retake. */
    fun load(scope: CoroutineScope, read: () -> ByteArray?) {
        busy = true
        failed = false
        scope.launch {
            val jpeg = withContext(Dispatchers.IO) { runCatching { read() }.getOrNull() }
            busy = false
            if (jpeg == null) {
                failed = true
            } else {
                photo = jpeg
            }
        }
    }

    fun stage(permission: CameraPermission): CameraStage {
        val taken = photo
        return when {
            taken != null -> CameraStage.Review(taken)
            !permission.isGranted -> CameraStage.NoAccess(permission.canAsk)
            unavailable -> CameraStage.Unavailable
            busy -> CameraStage.Taking
            else -> CameraStage.Live
        }
    }
}
