package sk.vma.pitnyrezim.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import sk.vma.pitnyrezim.MainActivity

@RunWith(RobolectricTestRunner::class)
class AppNavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun startsOnToday() {
        rule.onNodeWithTag("screen_today").assertIsDisplayed()
        rule.onNodeWithText("Dnes").assertIsSelected()
    }

    @Test
    fun tappingHistoryOpensHistory() {
        rule.onNodeWithText("História").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen_history").assertIsDisplayed()
        rule.onNodeWithText("História").assertIsSelected()
    }
}
