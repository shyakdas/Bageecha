package com.bageecha

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Release builds prove themselves to App Check with Play Integrity (installs from Google Play). Play
 * Integrity needs the app signing key's SHA-256 under App Check > Apps in the Firebase console.
 */
@Suppress("UnusedParameter") // Same signature as the debug build's, which stores a debug secret.
internal fun installAppCheck(context: Context) {
    Firebase.appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
}
