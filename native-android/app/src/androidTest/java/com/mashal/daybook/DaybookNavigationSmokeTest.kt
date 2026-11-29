package com.mashal.daybook

import com.mashal.daybook.ui.PlannerStorage
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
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

        compose.onNode(hasText("Planner") and hasClickAction()).performClick()
        compose.onNodeWithText("Your schedule stays on this device and works offline.").assertIsDisplayed()

        compose.onNode(hasText("Tasks") and hasClickAction()).performClick()
        compose.onNodeWithText("remaining", substring = true).assertIsDisplayed()
    }

    @Test
    fun budgetWorkspaceShowsCoreManagementSections() {
        compose.onNode(hasText("Work") and hasClickAction()).performClick()
        compose.onNodeWithTag("workspace-tabs").performTouchInput { swipeLeft() }
        compose.onNodeWithText("Budget").performClick()

        compose.onNodeWithText("Your money, accounts and monthly limits.").assertIsDisplayed()
        val budgetList = compose.onNodeWithTag("budget-list")
        budgetList.performScrollToNode(hasText("Monthly spending limit"))
        compose.onNodeWithText("Monthly spending limit").assertIsDisplayed()
        compose.onNodeWithText("Accounts").assertIsDisplayed()
        budgetList.performScrollToNode(hasText("Categories"))
        compose.onNodeWithText("Categories").assertIsDisplayed()
        budgetList.performScrollToNode(hasText("Savings goals"))
        compose.onNodeWithText("Savings goals").assertIsDisplayed()
        budgetList.performScrollToNode(hasText("Recurring rules"))
        compose.onNodeWithText("Recurring rules").assertIsDisplayed()
        budgetList.performScrollToNode(hasText("Transactions"))
        compose.onNodeWithText("Transactions").assertIsDisplayed()
    }

    @Test
    fun academicsWorkspaceCreatesSemesterAndCourseAndShowsGpa() {
        compose.onNode(hasText("Work") and hasClickAction()).performClick()
        compose.onNodeWithText("Academics").performClick()
        compose.onNodeWithText("No semesters yet").assertIsDisplayed()

        compose.onNodeWithContentDescription("Add academic record").performClick()
        compose.onNodeWithText("Semester name").performTextInput("Phase 5 Test Semester 9321")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Phase 5 Test Semester 9321").assertIsDisplayed()

        compose.onNodeWithText("Courses").performClick()
        compose.onNodeWithContentDescription("Add academic record").performClick()
        compose.onNodeWithText("Course name").performScrollTo().performTextInput("Academic Test Course 9321")
        compose.onNodeWithText("Course code").performScrollTo().performTextInput("AT-9321")
        compose.onNodeWithText("Grade point (0.00–4.00, optional)").performScrollTo().performTextInput("3.5")
        compose.onNodeWithText("Save").assertIsEnabled().performClick()
        assertTrue(compose.onNodeWithText("Academic Test Course 9321").fetchSemanticsNodes().isNotEmpty())

        compose.onNodeWithTag("academic-tabs").performTouchInput { swipeLeft() }
        compose.onNodeWithText("GPA").performClick()
        assertTrue(compose.onAllNodesWithText("3.50").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun personalSleepTrackerIsAvailable() {
        compose.onNode(hasText("Work") and hasClickAction()).performClick()
        compose.onNodeWithText("Personal").performClick()
        compose.onNodeWithTag("personal-tabs").performTouchInput { swipeLeft() }
        compose.onNodeWithText("Sleep").performClick()
        compose.onNodeWithText("Sleep tracking").assertIsDisplayed()
        compose.onNodeWithText("Save today's sleep").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun prayerPanelShowsCalculatedTimesAndSettings() {
        compose.onNode(hasText("Work") and hasClickAction()).performClick()
        compose.onNodeWithText("Personal").performClick()
        compose.onNodeWithTag("personal-tabs").performTouchInput { swipeLeft() }
        compose.onNodeWithText("Prayer").performClick()

        compose.onNodeWithText("Prayer times").assertIsDisplayed()
        compose.onNodeWithText("Karachi ▾").assertIsDisplayed()
        val prayerList = compose.onNodeWithTag("prayer-list")
        prayerList.performScrollToNode(hasText("Hanafi"))
        compose.onNodeWithText("Hanafi").assertIsDisplayed()
        compose.onNodeWithText("Shafi").assertIsDisplayed()
        prayerList.performScrollToNode(hasText("Use device location"))
        compose.onNodeWithText("Use device location").assertIsDisplayed()
        prayerList.performScrollToNode(hasText("Prayer reminders"))
        compose.onNodeWithText("Prayer reminders").assertIsDisplayed()
    }

    @Test
    fun taskAndPlannerRecordsSurviveActivityRecreation() {
        val taskTitle = "Persistence task 8472"
        compose.onNode(hasText("Tasks") and hasClickAction()).performClick()
        compose.onNodeWithContentDescription("Add task").performClick()
        compose.onNodeWithText("Task title").performTextInput(taskTitle)
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText(taskTitle).assertIsDisplayed()

        compose.activityRule.scenario.recreate()
        compose.onNode(hasText("Tasks") and hasClickAction()).performClick()
        compose.onNodeWithText(taskTitle).assertIsDisplayed()

        val eventTitle = "Persistence event 8472"
        compose.onNode(hasText("Planner") and hasClickAction()).performClick()
        compose.onNodeWithContentDescription("Add event").performClick()
        compose.onNodeWithText("Event title").performTextInput(eventTitle)
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText(eventTitle).assertIsDisplayed()

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { activity ->
            assertTrue(PlannerStorage.load(activity).any { it.title == eventTitle })
        }
        compose.onNode(hasText("Planner") and hasClickAction()).performClick()
        compose.onNodeWithText("Today").performClick()
        compose.onNodeWithText(eventTitle).assertIsDisplayed()
    }
}
