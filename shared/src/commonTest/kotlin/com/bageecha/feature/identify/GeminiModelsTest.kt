package com.bageecha.feature.identify

import com.bageecha.feature.identify.domain.GeminiModels
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeminiModelsTest {
    @Test
    fun aBusyModelIsTriedAgainThenTheLighterModelAnswers() = runTest {
        val asked = mutableListOf<String>()
        val answer = GeminiModels.ask(waitMillis = 10) { model ->
            asked += model
            if (model == GeminiModels.PRIMARY) error("Gemini Developer API is overloaded. Please try again later.")
            "Tulsi"
        }
        assertEquals("Tulsi", answer)
        assertEquals(listOf(GeminiModels.PRIMARY, GeminiModels.PRIMARY, GeminiModels.FALLBACK), asked)
    }

    @Test
    fun aSecondTryCanAnswer() = runTest {
        var calls = 0
        val answer = GeminiModels.ask(waitMillis = 10) {
            calls++
            if (calls == 1) error("busy") else "Rose"
        }
        assertEquals("Rose", answer)
        assertEquals(2, calls)
    }

    @Test
    fun anyOtherFailureIsPassedOnAtOnce() = runTest {
        var calls = 0
        assertFailsWith<IllegalStateException> {
            GeminiModels.ask(waitMillis = 10) {
                calls++
                error("Firebase App Check token is invalid.")
            }
        }
        assertEquals(1, calls)
    }

    @Test
    fun whenEveryModelIsBusyTheLastBusyFailureIsPassedOn() = runTest {
        val failure = assertFailsWith<IllegalStateException> {
            GeminiModels.ask(waitMillis = 10) { error("quota exceeded") }
        }
        assertEquals("quota exceeded", failure.message)
    }

    @Test
    fun tellsBusyFromOtherFailures() {
        assertTrue(GeminiModels.isBusy(IllegalStateException("outer", IllegalStateException("HTTP 503"))))
        assertTrue(GeminiModels.isBusy(IllegalStateException("busy")))
        assertFalse(GeminiModels.isBusy(IllegalStateException("Unreadable photo")))
    }
}
