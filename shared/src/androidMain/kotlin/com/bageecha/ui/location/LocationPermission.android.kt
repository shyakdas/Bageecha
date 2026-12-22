package com.bageecha.ui.location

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
actual fun rememberLocationPermission(): LocationPermission {
    val context = LocalContext.current
    val permission = remember(context) { AndroidLocationPermission(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permission.refresh()
    }
    SideEffect { permission.launcher = launcher }
    // Back from the phone's Settings page: read the permission again.
    LifecycleResumeEffect(permission) {
        permission.refresh()
        onPauseOrDispose {}
    }
    return permission
}

/**
 * Approximate location only (ACCESS_COARSE_LOCATION). Android shows its prompt again after one
 * refusal (then [ActivityCompat.shouldShowRequestPermissionRationale] is true) but not after two;
 * a flag on the phone tells "never asked" from "refused for good".
 */
private class AndroidLocationPermission(private val context: Context) : LocationPermission {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    var launcher: ActivityResultLauncher<String>? = null

    private var granted by mutableStateOf(checkGranted())
    private var canAsk by mutableStateOf(checkCanAsk())

    override val isGranted: Boolean get() = granted
    override val canAskPhone: Boolean get() = canAsk

    fun refresh() {
        granted = checkGranted()
        canAsk = checkCanAsk()
    }

    override fun request() {
        val launch = launcher ?: return
        prefs.edit { putBoolean(KEY_ASKED, true) }
        launch.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    override fun openSettings() {
        val page = Uri.fromParts("package", context.packageName, null)
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun checkGranted(): Boolean = listOf(
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ).any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    private fun checkCanAsk(): Boolean {
        if (!prefs.getBoolean(KEY_ASKED, false)) return true
        val activity = context.findActivity()
        return activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    private companion object {
        const val PREFS = "bageecha_location"
        const val KEY_ASKED = "asked_coarse_location"
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
