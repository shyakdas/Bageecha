package com.bageecha.ui.notifications

import com.bageecha.testing.MemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationAskOnceTest {
    @Test
    fun asksOnFirstOpenWhenThePhoneCanStillAsk() {
        assertTrue(NotificationAskOnce.shouldAsk(MemoryKeyValueStore(), isGranted = false, canAskPhone = true))
    }

    @Test
    fun asksOnlyOnce() {
        val store = MemoryKeyValueStore().apply { putString(NotificationAskOnce.KEY, "asked") }
        assertFalse(NotificationAskOnce.shouldAsk(store, isGranted = false, canAskPhone = true))
    }

    @Test
    fun doesNotAskWhenAllowedOrWhenOnlySettingsCanHelp() {
        assertFalse(NotificationAskOnce.shouldAsk(MemoryKeyValueStore(), isGranted = true, canAskPhone = true))
        assertFalse(NotificationAskOnce.shouldAsk(MemoryKeyValueStore(), isGranted = false, canAskPhone = false))
    }
}
