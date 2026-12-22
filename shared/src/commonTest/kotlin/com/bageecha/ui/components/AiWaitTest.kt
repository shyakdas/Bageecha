package com.bageecha.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class AiWaitTest {
    @Test
    fun theWaitingMessageMovesOnAsTheCheckTakesLonger() {
        assertEquals(AiWaitStage.Looking, AiWait.stageAfter(0))
        assertEquals(AiWaitStage.Looking, AiWait.stageAfter(3_999))
        assertEquals(AiWaitStage.StillLooking, AiWait.stageAfter(4_000))
        assertEquals(AiWaitStage.StillLooking, AiWait.stageAfter(9_999))
        assertEquals(AiWaitStage.Busy, AiWait.stageAfter(10_000))
        assertEquals(AiWaitStage.Busy, AiWait.stageAfter(60_000))
    }
}
