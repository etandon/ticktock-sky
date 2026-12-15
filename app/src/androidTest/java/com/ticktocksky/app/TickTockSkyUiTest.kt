package com.ticktocksky.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TickTockSkyUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun coldStart_showsInteractiveSkyClockAndControls() {
        composeRule.onNodeWithText("Play").assertIsDisplayed()
        composeRule.onNodeWithText("Quests").assertIsDisplayed()
        composeRule.onNodeWithText("Now").assertIsDisplayed()
        composeRule.onNodeWithText("X-Ray").assertIsDisplayed()
        composeRule.onNodeWithText("Say It!").assertIsDisplayed()
    }

    @Test
    fun parentCorner_blocksChildShortTapButOpensViaTalkBackAction() {
        val gateNode = composeRule.onNodeWithContentDescription("Parent Corner", substring = true)

        // Short physical tap must NOT bypass the 3-second kid gate
        gateNode.performClick()
        composeRule.onNodeWithText("Hold the Lock icon for 3 seconds", substring = true).assertIsDisplayed()

        // TalkBack semantic OnClick action MUST open Parent Corner cleanly
        gateNode.performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Parent Corner").assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription("App version ${BuildConfig.VERSION_NAME}", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("My Day with Pip", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Stage 1: Hour Explorers").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Stage 5: Minute Masters").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Privacy Policy & Child Safety").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun questsTab_loadsStoryQuestBannerAndCheckButton() {
        composeRule.onNodeWithText("Quests").performClick()
        composeRule.onNodeWithText("Check Time!").assertIsDisplayed()
    }

    @Test
    fun toybox_opensCleanlyAndShowsFireflyJarAndRealWorldClocks() {
        composeRule
            .onNodeWithContentDescription("Open Pip's Hat and Clocksmith Toybox", substring = true)
            .performClick()
        composeRule.onNodeWithText("Pip's Hat & Clocksmith Box").assertIsDisplayed()
        composeRule.onNodeWithText("Next reward in", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Pip's Firefly Jar", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Real-World Wall Clocks").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Roman Wall Clock").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun liveNowButton_togglesLiveSyncCleanly() {
        composeRule.onNodeWithText("Now").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Live").assertIsDisplayed()
        composeRule.onNodeWithText("Live •", substring = true).assertIsDisplayed()
    }
}
