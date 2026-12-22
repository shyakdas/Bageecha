package com.bageecha.feature.auth

import com.bageecha.feature.auth.domain.SignInMethod
import com.bageecha.feature.auth.domain.SignInProblem
import com.bageecha.feature.auth.presentation.SignInEvent
import com.bageecha.feature.auth.presentation.SignInViewModel
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.TestAuthRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SignInViewModelTest : MainDispatcherTest() {
    private val auth = TestAuthRepository(signedIn = null)

    @Test
    fun keepsOnlyTenDigits() {
        val vm = SignInViewModel(auth)
        vm.onPhoneChanged("98765 43210 99")
        assertEquals("9876543210", vm.uiState.value.phoneNumber)
        assertTrue(vm.uiState.value.canSendCode)

        vm.onPhoneChanged("98-765")
        assertEquals("98765", vm.uiState.value.phoneNumber)
        assertFalse(vm.uiState.value.canSendCode)
    }

    @Test
    fun sendingTheCodeUsesTheIndianNumber() = runTest {
        val vm = SignInViewModel(auth)
        vm.onPhoneChanged("9876543210")
        vm.onSendCode()

        assertEquals(SignInEvent.CodeSent("9876543210"), vm.events.first())
        assertEquals("+919876543210", auth.sentTo)
        assertFalse(vm.uiState.value.isBusy)
    }

    @Test
    fun tooManyTriesIsShown() = runTest {
        auth.sendProblem = SignInProblem.TooManyTries
        val vm = SignInViewModel(auth)
        vm.onPhoneChanged("9876543210")
        vm.onSendCode()
        advanceUntilIdle()
        assertEquals(SignInProblem.TooManyTries, vm.uiState.value.problem)
    }

    @Test
    fun googleSignsStraightIn() = runTest {
        val vm = SignInViewModel(auth)
        vm.onSignInWithGoogle()

        assertEquals(SignInEvent.SignedIn, vm.events.first())
        assertEquals(SignInMethod.Google, auth.owner.value?.method)
    }

    @Test
    fun closingGoogleShowsNoProblem() = runTest {
        auth.googleProblem = SignInProblem.Cancelled
        val vm = SignInViewModel(auth)
        vm.onSignInWithGoogle()
        advanceUntilIdle()
        assertNull(vm.uiState.value.problem)
        assertFalse(vm.uiState.value.isBusy)
    }
}
