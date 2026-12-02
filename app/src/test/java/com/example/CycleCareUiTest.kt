package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CycleCareUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `complete onboarding flow and navigate across primary tabs`() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("onboarding_next_button").fetchSemanticsNodes().isNotEmpty()
        }

        // Step 1: Welcome
        composeRule.onNodeWithText("Welcome to CycleCare").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()

        // Step 2: Features
        composeRule.onNodeWithText("Designed for clarity & privacy").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()

        // Step 3: Cycle info
        composeRule.onNodeWithText("Your cycle baseline").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()

        // Step 4: Notifications
        composeRule.onNodeWithText("Gentle reminders").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()

        // Step 5: Privacy & Consent
        composeRule.onNodeWithTag("onboarding_finish_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("onboarding_consent_row").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_finish_button").assertIsEnabled()
        composeRule.onNodeWithTag("onboarding_finish_button").performClick()

        // Wait for DataStore + Room initialization to switch to Home Dashboard
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("dashboard_greeting").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_greeting").assertIsDisplayed()
        composeRule.onNodeWithTag("cycle_progress_ring").assertIsDisplayed()

        // Navigate to Track -> Log Period
        composeRule.onNodeWithTag("nav_track").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("period_management_list")
            .performScrollToNode(hasTestTag("save_period_button"))
        composeRule.onNodeWithTag("save_period_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("period_management_list")
            .performScrollToNode(hasText("Period History", substring = true))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Period History (1)")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Period History (1)").assertIsDisplayed()

        // Navigate to Symptoms tab and toggle symptom
        composeRule.onNodeWithTag("track_tab_symptoms").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("symptom_tracker_list")
            .performScrollToNode(hasTestTag("symptom_chip_cramps"))
        composeRule.onNodeWithTag("symptom_chip_cramps").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Navigate to Calendar and verify month navigation
        composeRule.onNodeWithTag("nav_calendar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_next_month").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_today_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_list")
            .performScrollToNode(hasTestTag("selected_date_details_card"))
        composeRule.onNodeWithTag("selected_date_details_card").assertIsDisplayed()

        // Navigate to Insights
        composeRule.onNodeWithTag("nav_insights").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Cycle & Health Insights").assertIsDisplayed()

        // Navigate to Settings and open Health Disclaimer
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("health_disclaimer_button"))
        composeRule.onNodeWithTag("health_disclaimer_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Important Health Information").assertIsDisplayed()
        composeRule.onNodeWithText("Understand").performClick()
        composeRule.waitForIdle()

        // Verify Home dashboard reflects logged period
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_greeting").assertIsDisplayed()
        assert(composeRule.onAllNodesWithTag("empty_log_period_cta").fetchSemanticsNodes().isEmpty())
    }
}
