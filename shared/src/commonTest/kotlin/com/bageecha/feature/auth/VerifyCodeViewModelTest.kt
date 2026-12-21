package com.bageecha.feature.auth

import com.bageecha.feature.auth.data.FakeAuthRepository
import com.bageecha.feature.auth.presentation.CodeKey
import com.bageecha.feature.auth.presentation.VerifyCodeViewModel
import com.bageecha.testing.MainDispatcherTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VerifyCodeViewModelTest : MainDispatcherTest() {
    private val auth = FakeAuthRepository()

    @Test
    fun keypadTypesAndDeletes() = runTest {
        val vm = VerifyCodeViewModel("9876543210", auth)
        "1234567".forEach { vm.onKey(CodeKey.Digit(it)) }
        assertEquals("123456", vm.uiState.value.code)

        vm.onKey(CodeKey.Delete)
        assertEquals("12345", vm.uiState.value.code)
    }

    @Test
    fun messagesSuggestionFillsTheCode() = runTest {
        val vm = VerifyCodeViewModel("9876543210", auth)
        advanceTimeBy(2_000)
        assertEquals(FakeAuthRepository.DemoCode, vm.uiState.value.suggestedCode)

        vm.onUseSuggestedCode()
        advanceTimeBy(1_000)
        assertEquals(FakeAuthRepository.DemoCode, vm.uiState.value.code)
        assertNull(vm.uiState.value.suggestedCode)
    }

    @Test
    fun aFullCodeSignsIn() = runTest {
        val vm = VerifyCodeViewModel("9876543210", auth)
        "482913".forEach { vm.onKey(CodeKey.Digit(it)) }
        assertTrue(vm.uiState.value.isComplete)

        vm.onVerify()
        vm.verified.first()
        assertNotNull(auth.owner.value)
    }

    @Test
    fun resendWaitsForTheTimer() = runTest {
        val vm = VerifyCodeViewModel("9876543210", auth)
        vm.onResend()
        assertEquals(VerifyCodeViewModel.RESEND_SECONDS, vm.uiState.value.secondsLeft)

        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.secondsLeft)
        vm.onResend()
        advanceTimeBy(1_500)
        assertEquals(VerifyCodeViewModel.RESEND_SECONDS - 1, vm.uiState.value.secondsLeft)
    }
}
