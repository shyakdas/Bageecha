package com.bageecha.ui.photo

import android.content.Context
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner

/** A JPEG straight from the camera, and how far to turn it to stand upright. */
internal class CapturedJpeg(val bytes: ByteArray, val rotationDegrees: Int)

/** The back camera while its preview shows (CameraX): takes the photo and switches the light. */
@Stable
internal class CameraSession {
    private var camera: Camera? = null
    private var capture: ImageCapture? = null

    var hasLight by mutableStateOf(false)
        private set

    var lightOn by mutableStateOf(false)
        private set

    fun attach(camera: Camera, capture: ImageCapture) {
        this.camera = camera
        this.capture = capture
        hasLight = camera.cameraInfo.hasFlashUnit()
        lightOn = false
    }

    fun detach() {
        camera = null
        capture = null
        hasLight = false
        lightOn = false
    }

    fun toggleLight() {
        val bound = camera ?: return
        lightOn = !lightOn
        bound.cameraControl.enableTorch(lightOn)
    }

    /** Takes the photo into memory; [onDone] gets it on the main thread, or null if it failed. */
    fun takePicture(context: Context, onDone: (CapturedJpeg?) -> Unit) {
        val imageCapture = capture ?: return onDone(null)
        imageCapture.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val rotation = image.imageInfo.rotationDegrees
                    val bytes = runCatching { image.jpegBytes() }.getOrNull()
                    image.close()
                    onDone(bytes?.let { CapturedJpeg(it, rotation) })
                }

                override fun onError(exception: ImageCaptureException) {
                    onDone(null)
                }
            },
        )
    }
}

/**
 * The live picture from the back camera, bound to [lifecycleOwner] while shown and unbound when it
 * leaves the screen. [onUnavailable] is called when there is no camera or it can't start.
 */
@Composable
internal fun CameraPreview(
    session: CameraSession,
    lifecycleOwner: LifecycleOwner,
    onUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val latestOnUnavailable by rememberUpdatedState(onUnavailable)
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    DisposableEffect(lifecycleOwner, previewView) {
        val preview = Preview.Builder().build()
        preview.setSurfaceProvider(previewView.surfaceProvider)
        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var disposed = false
        future.addListener(
            {
                if (disposed) return@addListener
                val camera = runCatching {
                    val cameraProvider = future.get()
                    provider = cameraProvider
                    cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                }.getOrNull()
                if (camera == null) latestOnUnavailable() else session.attach(camera, capture)
            },
            ContextCompat.getMainExecutor(context),
        )
        onDispose {
            disposed = true
            session.detach()
            provider?.unbind(preview, capture)
        }
    }
    AndroidView(factory = { previewView }, modifier = modifier.fillMaxSize())
}

/** The JPEG bytes of an in-memory capture (CameraX's default format). */
private fun ImageProxy.jpegBytes(): ByteArray {
    val buffer = planes[0].buffer
    buffer.rewind()
    return ByteArray(buffer.remaining()).also { buffer.get(it) }
}
