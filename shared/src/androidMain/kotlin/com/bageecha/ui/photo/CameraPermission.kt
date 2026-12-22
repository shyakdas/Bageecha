package com.bageecha.ui.photo

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect

/** The camera permission, kept up to date (also after a visit to Settings). */
@Composable
internal fun rememberCameraPermission(): CameraPermission {
    val context = LocalContext.current
    val permission = remember(context) { CameraPermission(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permission.refresh()
    }
    SideEffect { permission.launcher = launcher }
    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose {}
    }
    return permission
}

/**
 * Android's CAMERA permission as Compose state. Android shows its prompt again after one refusal
 * (then [ActivityCompat.shouldShowRequestPermissionRationale] is true) but not after two; a flag on
 * the phone tells "never asked" from "refused for good", when only Settings can allow it.
 */
@Stable
internal class CameraPermission(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    var launcher: ActivityResultLauncher<String>? = null

    var isGranted by mutableStateOf(checkGranted())
        private set

    /** True while the phone's own prompt can still be shown. */
    var canAsk by mutableStateOf(checkCanAsk())
        private set

    fun refresh() {
        isGranted = checkGranted()
        canAsk = checkCanAsk()
    }

    fun request() {
        val launch = launcher ?: return
        prefs.edit { putBoolean(KEY_ASKED, true) }
        launch.launch(Manifest.permission.CAMERA)
    }

    fun openSettings() {
        val page = Uri.fromParts("package", context.packageName, null)
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun checkGranted(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun checkCanAsk(): Boolean {
        if (!prefs.getBoolean(KEY_ASKED, false)) return true
        val activity = context.findActivity()
        return activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    }

    private companion object {
        const val PREFS = "bageecha_camera"
        const val KEY_ASKED = "asked_camera"
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
