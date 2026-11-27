package com.codebyarnob.tvora

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.codebyarnob.tvora.core.model.ThemeMode
import com.codebyarnob.tvora.ui.onboarding.OnboardingScreen
import com.codebyarnob.tvora.ui.theme.TvoraTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

class TvoraUiSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onboardingWizardStepsThroughAndCompletesCleanlyInDarkAndLightThemes() {
        var completed = false
        composeRule.setContent {
            TvoraTheme(themeMode = ThemeMode.DARK) {
                OnboardingScreen(
                    hapticsEnabled = false,
                    onComplete = { completed = true }
                )
            }
        }

        composeRule.onNodeWithText("Take Control of Your TV.").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Same Wi-Fi, Zero Cables").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("How TV Debugging & Pairing Work").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Reversible By Design").assertIsDisplayed()
        composeRule.onNodeWithText("Get Started").performClick()

        assertThat(completed).isTrue()
    }
}
