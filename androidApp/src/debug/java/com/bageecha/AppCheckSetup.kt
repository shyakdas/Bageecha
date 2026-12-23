package com.bageecha

import android.content.Context
import androidx.core.content.edit
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds use App Check's debug provider. It keeps its debug secret in SharedPreferences and makes
 * a new one when there is none, so every fresh install needs a new token in the Firebase console, and
 * until then the AI answers with an App Check error. When the build carries a fixed secret
 * ([BuildConfig.APP_CHECK_DEBUG_SECRET], from local.properties or CI), it is stored first, so every
 * install uses that one registered token. Without one, search Logcat for "DebugAppCheckProvider" and add
 * the printed token under App Check > Apps > Manage debug tokens.
 */
internal fun installAppCheck(context: Context) {
    val secret = BuildConfig.APP_CHECK_DEBUG_SECRET
    if (secret.isNotEmpty()) {
        // Where firebase-appcheck-debug looks for its secret; one store per Firebase app.
        val store = DEBUG_SECRET_STORE.format(FirebaseApp.getInstance().persistenceKey)
        context.getSharedPreferences(store, Context.MODE_PRIVATE).edit { putString(DEBUG_SECRET_KEY, secret) }
    }
    Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}

private const val DEBUG_SECRET_STORE = "com.google.firebase.appcheck.debug.store.%s"
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
