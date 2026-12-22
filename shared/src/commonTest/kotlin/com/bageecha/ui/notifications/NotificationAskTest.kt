package com.bageecha.ui.notifications

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationAskTest {
    @Test
    fun asksWhenTodayOpensWithNotificationsOffAndThePhoneCanStillAsk() {
        assertTrue(NotificationAsk.shouldAsk(isGranted = false, canAskPhone = true, askedAlready = false))
    }

    @Test
    fun asksOncePerAppRun() {
        assertFalse(NotificationAsk.shouldAsk(isGranted = false, canAskPhone = true, askedAlready = true))
    }

    @Test
    fun doesNotAskWhenAllowedOrWhenOnlySettingsCanHelp() {
        assertFalse(NotificationAsk.shouldAsk(isGranted = true, canAskPhone = true, askedAlready = false))
        assertFalse(NotificationAsk.shouldAsk(isGranted = false, canAskPhone = false, askedAlready = false))
    }
}
