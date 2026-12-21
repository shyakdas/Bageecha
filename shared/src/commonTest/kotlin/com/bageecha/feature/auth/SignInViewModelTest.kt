package com.bageecha.feature.auth

import com.bageecha.feature.auth.data.FakeAuthRepository
import com.bageecha.feature.auth.domain.SignInMethod
import com.bageecha.feature.auth.presentation.SignInEvent
import com.bageecha.feature.auth.presentation.SignInViewModel
import com.bageecha.testing.MainDispatcherTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SignInViewModelTest : MainDispatcherTest() {
    @Test
    fun keepsOnlyTenDigits() {
        val vm = SignInViewModel(FakeAuthRepository())
        vm.onPhoneChanged("98765 43210 99")
        assertEquals("9876543210", vm.uiState.value.phoneNumber)
        assertTrue(vm.uiState.value.canSendCode)

        vm.onPhoneChanged("98-765")
        assertEquals("98765", vm.uiState.value.phoneNumber)
        assertFalse(vm.uiState.value.canSendCode)
    }

    @Test
    fun sendingTheCodeOpensTheCodeStep() = runTest {
        val vm = SignInViewModel(FakeAuthRepository())
        vm.onPhoneChanged("9876543210")
        vm.onSendCode()

        assertEquals(SignInEvent.CodeSent("9876543210"), vm.events.first())
        assertFalse(vm.uiState.value.isBusy)
    }

    @Test
    fun googleSignsStraightIn() = runTest {
        val auth = FakeAuthRepository()
        val vm = SignInViewModel(auth)
        vm.onSignInWith(SignInMethod.Google)

        assertEquals(SignInEvent.SignedIn, vm.events.first())
        assertEquals(SignInMethod.Google, auth.owner.value?.method)
    }
}
