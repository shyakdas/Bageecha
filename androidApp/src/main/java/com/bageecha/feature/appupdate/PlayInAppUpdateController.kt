package com.bageecha.feature.appupdate

import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.bageecha.feature.appupdate.domain.SoftUpdateController
import com.bageecha.feature.appupdate.domain.SoftUpdateState
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Soft update through Google Play's in-app updates (flexible flow): "Update" shows Play's own
 * download prompt, the app stays usable while it downloads, and "Restart" installs it. Only works
 * for builds installed from Play; sideloaded and debug builds never see an update.
 * [MainActivity][com.bageecha.MainActivity] registers the result launcher Play needs.
 */
class PlayInAppUpdateController(private val appUpdateManager: AppUpdateManager) : SoftUpdateController {
    private val mutableState = MutableStateFlow<SoftUpdateState>(SoftUpdateState.None)
    override val state: StateFlow<SoftUpdateState> = mutableState.asStateFlow()

    private var launcher: ActivityResultLauncher<IntentSenderRequest>? = null
    private var availableUpdate: AppUpdateInfo? = null
    private var dismissed = false

    private val installListener = InstallStateUpdatedListener { installState ->
        if (installState.installStatus() == InstallStatus.DOWNLOADED) {
            mutableState.value = SoftUpdateState.ReadyToInstall
        }
    }

    init {
        appUpdateManager.registerListener(installListener)
    }

    /** Called by MainActivity in onCreate; Play's prompt needs an Activity result launcher. */
    fun attach(resultLauncher: ActivityResultLauncher<IntentSenderRequest>) {
        launcher = resultLauncher
    }

    override fun check() {
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                when {
                    // Downloaded earlier but never installed: offer the restart again.
                    info.installStatus() == InstallStatus.DOWNLOADED -> {
                        mutableState.value = SoftUpdateState.ReadyToInstall
                    }

                    dismissed -> Unit

                    info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> {
                        availableUpdate = info
                        mutableState.value = SoftUpdateState.Available()
                    }
                }
            }
            .addOnFailureListener { error -> Log.i(LOG_TAG, "No in-app update info (not a Play install?)", error) }
    }

    override fun startUpdate() {
        val info = availableUpdate ?: return
        val resultLauncher = launcher ?: return
        mutableState.value = SoftUpdateState.None
        appUpdateManager.startUpdateFlowForResult(
            info,
            resultLauncher,
            AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build(),
        )
    }

    override fun completeUpdate() {
        appUpdateManager.completeUpdate()
    }

    override fun dismiss() {
        dismissed = true
        mutableState.value = SoftUpdateState.None
    }

    private companion object {
        const val LOG_TAG = "InAppUpdate"
    }
}
