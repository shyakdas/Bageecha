package com.bageecha.feature.auth

import com.bageecha.feature.auth.domain.SignInProblem
import com.bageecha.feature.auth.presentation.CodeKey
import com.bageecha.feature.auth.presentation.VerifyCodeViewModel
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.TestAuthRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VerifyCodeViewModelTest : MainDispatcherTest() {
    private val auth = TestAuthRepository(signedIn = null)

    @Test
    fun keypadTypesAndDeletes() = runTest {
        val vm = VerifyCodeViewModel("9876543210", auth)
        "1234567".forEach { vm.onKey(CodeKey.Digit(it)) }
        assertEquals("123456", vm.uiState.value.code)

        vm.onKey(CodeKey.Delete)
        assertEquals("12345", vm.uiState.value.code)
    }

    @Test
    fun theRightCodeSignsIn() = runTest {
        val vm = VerifyCodeViewModel("9876543210", auth)
        TestAuthRepository.GOOD_CODE.forEach { vm.onKey(CodeKey.Digit(it)) }
        assertTrue(vm.uiState.value.isComplete)

        vm.onVerify()
        vm.verified.first()
        assertNotNull(auth.owner.value)
    }

    @Test
    fun aWrongCodeIsShownAndKept() = runTest {
        val vm = VerifyCodeViewModel("9876543210", auth)
        "000000".forEach { vm.onKey(CodeKey.Digit(it)) }
        vm.onVerify()
        runCurrent()
        assertEquals(SignInProblem.WrongCode, vm.uiState.value.problem)
        assertEquals("000000", vm.uiState.value.code)

        vm.onKey(CodeKey.Delete)
        assertNull(vm.uiState.value.problem)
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
        assertEquals("+919876543210", auth.sentTo)
    }
}
