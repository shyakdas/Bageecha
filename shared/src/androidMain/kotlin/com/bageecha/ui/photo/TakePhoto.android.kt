package com.bageecha.ui.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

@Composable
actual fun rememberTakePhoto(onPhoto: (ByteArray?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnPhoto by rememberUpdatedState(onPhoto)
    var pending by remember { mutableStateOf<Uri?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pending
        pending = null
        if (!saved || uri == null) {
            latestOnPhoto(null)
        } else {
            scope.launch {
                val jpeg = withContext(Dispatchers.IO) {
                    runCatching { PhotoFiles.readSmallJpeg(context, uri) }.getOrNull()
                }
                latestOnPhoto(jpeg)
            }
        }
    }
    return {
        val uri = PhotoFiles.newPhotoUri(context)
        pending = uri
        // No camera app on the phone: say so the same way as backing out.
        runCatching { launcher.launch(uri) }.onFailure {
            pending = null
            latestOnPhoto(null)
        }
    }
}

/** The camera writes into the app's cache through the FileProvider the app declares (`<app id>.photos`). */
private object PhotoFiles {
    private const val MAX_SIDE = 1024
    private const val QUALITY = 85

    fun newPhotoUri(context: Context): Uri {
        val folder = File(context.cacheDir, "photos").apply { mkdirs() }
        val file = File(folder, "plant.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.photos", file)
    }

    fun readSmallJpeg(context: Context, uri: Uri): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MAX_SIDE || bounds.outHeight / (sample * 2) >= MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return null
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)
            bitmap.recycle()
            out.toByteArray()
        }
    }
}
