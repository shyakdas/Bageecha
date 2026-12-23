package com.bageecha.feature.assistant

import com.bageecha.feature.assistant.domain.AiProblem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AiProblemTest {
    @Test
    fun appCheckRefusalsAreToldApart() {
        val refused = IllegalStateException(
            "PERMISSION_DENIED: To access this model, you must enforce Firebase App Check.",
        )
        assertEquals(AiProblem.APP_CHECK, AiProblem.of(refused))
        assertEquals(AiProblem.APP_CHECK, AiProblem.of(IllegalStateException("HTTP 403 Forbidden")))
    }

    @Test
    fun aProjectWithoutAiLogicIsToldApart() {
        val failure = IllegalStateException(
            "Firebase AI Logic API has not been used in project 123 before or it is disabled.",
        )
        assertEquals(AiProblem.NOT_SET_UP, AiProblem.of(failure))
    }

    @Test
    fun busyOfflineAndBadAnswersAreToldApart() {
        assertEquals(AiProblem.BUSY, AiProblem.of(IllegalStateException("The model is overloaded.")))
        assertEquals(AiProblem.OFFLINE, AiProblem.of(IllegalStateException("Unable to resolve host \"x\"")))
        assertEquals(AiProblem.BAD_ANSWER, AiProblem.of(IllegalStateException("No answer")))
        assertEquals(AiProblem.OTHER, AiProblem.of(IllegalStateException("Something odd")))
    }

    @Test
    fun theDetailsFollowTheCauseChain() {
        val detail = AiProblem.describe(IllegalStateException("outer", IllegalArgumentException("inner")))
        assertTrue("IllegalStateException: outer" in detail)
        assertTrue("IllegalArgumentException: inner" in detail)
    }
}
