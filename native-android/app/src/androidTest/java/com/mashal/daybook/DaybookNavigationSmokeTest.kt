package com.mashal.daybook

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaybookNavigationSmokeTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeAndPrimaryDestinationsRender() {
        compose.onNodeWithText("DAYBOOK  /  YOUR PERSONAL WORKSPACE").assertIsDisplayed()

        compose.onNodeWithContentDescription("Planner").performClick()
        compose.onNodeWithText("Your schedule, arranged around your life").assertIsDisplayed()

        compose.onNodeWithContentDescription("Tasks").performClick()
        compose.onNodeWithText("Your task list is clear").assertIsDisplayed()
    }
}
