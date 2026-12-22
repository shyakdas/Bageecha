package com.bageecha

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.bageecha.feature.appupdate.PlayInAppUpdateController
import com.bageecha.feature.pushmessages.domain.PushMessages
import com.bageecha.feature.review.PlayReviewPrompter
import com.bageecha.platform.reminders.ReminderNotifications
import org.koin.android.ext.android.get

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Play's in-app update prompt reports back through an Activity result; the outcome itself
        // arrives through the install listener, so the result is not needed here.
        get<PlayInAppUpdateController>().attach(
            registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {},
        )
        // Play's rating sheet is shown over an Activity.
        get<PlayReviewPrompter>().attach(this)
        // Only on a fresh launch: after recreation the screen it asked for is already open.
        if (savedInstanceState == null) openFromNotification(intent)
        setContent { BageechaApp() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openFromNotification(intent)
    }

    override fun onDestroy() {
        get<PlayReviewPrompter>().detach(this)
        super.onDestroy()
    }

    /**
     * A tapped reminder opens the Reminders tab. A tapped push message names the screen to open in
     * its "open" data: an extra Firebase copies from the message when it showed it in the background,
     * or one our own notification added.
     */
    private fun openFromNotification(intent: Intent?) {
        intent ?: return
        ReminderNotifications.handleLaunch(intent)
        PushMessages.open(intent.getStringExtra(PushMessages.OPEN_KEY))
    }
}
