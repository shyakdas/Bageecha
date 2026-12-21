package com.bageecha.core.data

/** Small settings kept on this phone only (SharedPreferences on Android, UserDefaults on iOS). */
interface KeyValueStore {
    fun getString(key: String): String?

    fun putString(key: String, value: String)
}
