package com.bageecha

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds use App Check's debug provider: on first start it logs a debug token (search Logcat
 * for "DebugAppCheckProvider"), which goes in the Firebase console under App Check > Apps > Manage
 * debug tokens. Until then the AI plant check is refused while App Check is enforced.
 */
internal fun installAppCheck() {
    Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
