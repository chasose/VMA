package sk.vma.pitnyrezim.ui.settings

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.testutil.TestApp

@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        container = ApplicationProvider.getApplicationContext<TestApp>().container
        val vm = SettingsViewModel(container.settingsRepository)
        rule.setContent { SettingsScreen(vm) }
    }

    private fun awaitText(text: String) {
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun click(description: String, expectedText: String) {
        rule.onNodeWithContentDescription(description).performClick()
        awaitText(expectedText)
    }

    @Test
    fun goalButtonsLimits() {
        rule.onNodeWithTag("screen_settings").assertExists()
        awaitText("2 000 ml")
        rule.onNodeWithText("Denný cieľ").assertExists()
        rule.onNodeWithContentDescription("Znížiť cieľ").assertIsEnabled()
        rule.onNodeWithContentDescription("Zvýšiť cieľ").assertIsEnabled()

        click("Znížiť cieľ", "1 750 ml")
        click("Znížiť cieľ", "1 500 ml")
        click("Znížiť cieľ", "1 250 ml")
        click("Znížiť cieľ", "1 000 ml")
        rule.onNodeWithContentDescription("Znížiť cieľ").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Zvýšiť cieľ").assertIsEnabled()

        listOf("1 250 ml", "1 500 ml", "1 750 ml", "2 000 ml", "2 250 ml", "2 500 ml", "2 750 ml", "3 000 ml", "3 250 ml", "3 500 ml", "3 750 ml", "4 000 ml")
            .forEach { click("Zvýšiť cieľ", it) }
        rule.onNodeWithContentDescription("Zvýšiť cieľ").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Znížiť cieľ").assertIsEnabled()
        assertEquals(4000, runBlocking { container.settingsRepository.dailyGoalMl.first() })
    }

    @Test
    fun fastDoubleTapAddsTwoSteps() {
        awaitText("2 000 ml")
        rule.onNodeWithContentDescription("Zvýšiť cieľ").performClick()
        rule.onNodeWithContentDescription("Zvýšiť cieľ").performClick()
        awaitText("2 500 ml")
        rule.waitForIdle()
        assertEquals(2500, runBlocking { container.settingsRepository.dailyGoalMl.first() })
    }

    @Test
    fun remindersSwitchOnlyStoresValue() {
        rule.onNodeWithText("Pripomienky").assertExists()
        rule.onNodeWithText("Každé 2 hodiny od 10:00 do 20:00").assertExists()
        rule.onNodeWithText("Notifikácie sú v systéme zakázané, pripomienky nebudú chodiť.").assertDoesNotExist()
        rule.onNodeWithText("Pripomienky").assertIsOn()
        rule.onNodeWithText("Pripomienky").performClick()
        rule.waitUntil(10_000) { runCatching { rule.onNodeWithText("Pripomienky").assertIsOff() }.isSuccess }
        assertEquals(false, runBlocking { container.settingsRepository.remindersEnabled.first() })
    }
}
