package com.bageecha.testing

import com.bageecha.core.data.KeyValueStore
import com.bageecha.core.data.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow

class TestNetwork(online: Boolean = true) : NetworkMonitor {
    override val isOnline = MutableStateFlow(online)
}

class MemoryKeyValueStore : KeyValueStore {
    val values = mutableMapOf<String, String>()

    override fun getString(key: String): String? = values[key]

    override fun putString(key: String, value: String) {
        values[key] = value
    }
}
