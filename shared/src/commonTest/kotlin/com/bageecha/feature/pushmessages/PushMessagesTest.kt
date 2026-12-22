package com.bageecha.feature.pushmessages

import com.bageecha.feature.pushmessages.domain.PushMessages
import com.bageecha.navigation.AppDestination
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PushMessagesTest {
    @Test
    fun openValuesNameScreens() {
        assertEquals(AppDestination.Reminders, PushMessages.destinationFor("reminders"))
        assertEquals(AppDestination.AddPlant, PushMessages.destinationFor(" Add-Plant "))
        assertNull(PushMessages.destinationFor("plant-detail"))
        assertNull(PushMessages.destinationFor(null))
    }

    @Test
    fun theTopicMatchesPicmorrows() {
        assertEquals("updates", PushMessages.UPDATES_TOPIC)
        assertEquals("open", PushMessages.OPEN_KEY)
    }
}
