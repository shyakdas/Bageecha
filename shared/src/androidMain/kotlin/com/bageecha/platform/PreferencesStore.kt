package com.bageecha.platform

import android.content.Context
import com.bageecha.core.data.KeyValueStore

/** App settings in SharedPreferences. */
internal class PreferencesStore(context: Context) : KeyValueStore {
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    override fun getString(key: String): String? = preferences.getString(key, null)

    override fun putString(key: String, value: String) = preferences.edit().putString(key, value).apply()

    private companion object {
        const val FILE_NAME = "bageecha_settings"
    }
}
