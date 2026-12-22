package com.bageecha

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Walks to sign-in on a real device: Welcome, then the phone number, up to Send code. It stops
 * there because the code is a real Firebase text message.
 */
@RunWith(AndroidJUnit4::class)
class SignInJourneyTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun welcomeLeadsToPhoneSignIn() {
        waitForText("Get started")
        composeRule.onNodeWithText("Get started").performScrollTo().performClick()
        waitForText("Sign in to your garden")

        composeRule.onNodeWithText("10-digit mobile number").performTextInput("9876543210")
        composeRule.onNode(hasText("Send code") and isEnabled()).assertExists()
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 15_000L
    }
}
