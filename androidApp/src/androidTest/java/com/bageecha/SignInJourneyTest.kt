package com.bageecha

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Walks the fake sign-in on a real device: Welcome, phone number, the code from Messages, Today. */
@RunWith(AndroidJUnit4::class)
class SignInJourneyTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun phoneSignInReachesToday() {
        composeRule.onNodeWithText("Get started").performScrollTo().performClick()
        waitForText("Sign in to your garden")

        composeRule.onNodeWithText("10-digit mobile number").performTextInput("9876543210")
        composeRule.onNodeWithText("Send code").performScrollTo().performClick()

        waitForText("Code from Messages")
        composeRule.onNodeWithText("Code from Messages").performClick()

        waitForText("Water 3")
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
    }
}
