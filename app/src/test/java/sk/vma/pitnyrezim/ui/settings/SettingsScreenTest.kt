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
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import org.robolectric.Shadows.shadowOf
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.reminder.ReminderScheduler
import sk.vma.pitnyrezim.testutil.TestApp

@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        container = ApplicationProvider.getApplicationContext<TestApp>().container
    }

    private fun show() {
        val vm = SettingsViewModel(
            container.settingsRepository, container.drinkRepository, container.reminderScheduler, container.notifier, container.clock,
        )
        rule.setContent { SettingsScreen(vm) }
    }

    private fun workInfos(): List<WorkInfo> =
        WorkManager.getInstance(ApplicationProvider.getApplicationContext<TestApp>())
            .getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get()

    private fun awaitText(text: String) {
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun click(description: String, expectedText: String) {
        rule.onNodeWithContentDescription(description).performClick()
        awaitText(expectedText)
    }

    @Test
    fun goalButtonsLimits() {
        show()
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
        show()
        awaitText("2 000 ml")
        rule.onNodeWithContentDescription("Zvýšiť cieľ").performClick()
        rule.onNodeWithContentDescription("Zvýšiť cieľ").performClick()
        awaitText("2 500 ml")
        rule.waitForIdle()
        assertEquals(2500, runBlocking { container.settingsRepository.dailyGoalMl.first() })
    }

    @Test
    fun remindersSwitchStoresValue() {
        show()
        rule.onNodeWithText("Pripomienky").assertExists()
        rule.onNodeWithText("Každé 2 hodiny od 10:00 do 20:00").assertExists()
        rule.onNodeWithText("Notifikácie sú v systéme zakázané, pripomienky nebudú chodiť.").assertDoesNotExist()
        rule.onNodeWithText("Pripomienky").assertIsOn()
        rule.onNodeWithText("Pripomienky").performClick()
        rule.waitUntil(10_000) { runCatching { rule.onNodeWithText("Pripomienky").assertIsOff() }.isSuccess }
        assertEquals(false, runBlocking { container.settingsRepository.remindersEnabled.first() })
    }

    private fun awaitWork(condition: (List<WorkInfo>) -> Boolean) {
        rule.waitUntil(10_000) {
            rule.waitForIdle()
            condition(workInfos())
        }
    }

    @Test
    fun switchOffCancelsWork() {
        container.reminderScheduler.scheduleNext(ExistingWorkPolicy.KEEP)
        assertEquals(1, workInfos().count { it.state == WorkInfo.State.ENQUEUED })
        show()
        rule.onNodeWithText("Pripomienky").assertIsOn()
        rule.onNodeWithText("Pripomienky").performClick()
        awaitWork { infos -> infos.all { it.state == WorkInfo.State.CANCELLED } }
        assertEquals(0, workInfos().count { !it.state.isFinished })

        // zapnutie znova naplánuje úlohu (KEEP)
        rule.waitUntil(10_000) { runCatching { rule.onNodeWithText("Pripomienky").assertIsOff() }.isSuccess }
        rule.onNodeWithText("Pripomienky").performClick()
        awaitWork { infos -> infos.count { it.state == WorkInfo.State.ENQUEUED } == 1 }
        assertEquals(true, runBlocking { container.settingsRepository.remindersEnabled.first() })
    }

    @Test
    fun warningWhenNotificationsDisabled() {
        val manager = ApplicationProvider.getApplicationContext<TestApp>().getSystemService(android.app.NotificationManager::class.java)
        shadowOf(manager).setNotificationsEnabled(false)
        show()
        rule.onNodeWithText("Notifikácie sú v systéme zakázané, pripomienky nebudú chodiť.").assertExists()

        // pri vypnutých pripomienkach sa upozornenie nezobrazuje
        rule.onNodeWithText("Pripomienky").performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodes(hasText("Notifikácie sú v systéme zakázané, pripomienky nebudú chodiť.")).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun backgroundAndResume() {
        @Suppress("UNCHECKED_CAST")
        val scenario = (rule as AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>)
            .activityRule.scenario
        scenario.moveToState(Lifecycle.State.CREATED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    @Test
    fun warningRefreshesOnResume() {
        val warning = "Notifikácie sú v systéme zakázané, pripomienky nebudú chodiť."
        val manager = ApplicationProvider.getApplicationContext<TestApp>().getSystemService(android.app.NotificationManager::class.java)
        shadowOf(manager).setNotificationsEnabled(true)
        show()
        awaitText("2 000 ml")
        rule.onNodeWithText("Pripomienky").assertIsOn()
        rule.onNodeWithText(warning).assertDoesNotExist()

        // notifikácie sa vypnú v systéme, kým sú Nastavenia otvorené; po návrate sa upozornenie zobrazí
        shadowOf(manager).setNotificationsEnabled(false)
        backgroundAndResume()
        awaitText(warning)

        // po zapnutí a ďalšom návrate upozornenie zmizne
        shadowOf(manager).setNotificationsEnabled(true)
        backgroundAndResume()
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(warning)).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun debugButtonSendsReminderWithCurrentTotal() {
        val app = ApplicationProvider.getApplicationContext<TestApp>()
        shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        container.notifier.ensureChannel()
        runBlocking {
            container.drinkRepository.add(500)
            container.drinkRepository.add(250)
            container.settingsRepository.setDailyGoalMl(3000)
        }
        show()
        awaitText("3 000 ml")
        rule.onNodeWithText("Poslať pripomienku teraz").performClick()
        val manager = app.getSystemService(android.app.NotificationManager::class.java)
        rule.waitUntil(10_000) {
            rule.waitForIdle()
            shadowOf(manager).getNotification(1001) != null
        }
        assertEquals(
            "Dnes zatiaľ 750 z 3 000 ml.",
            shadowOf(manager).getNotification(1001).extras.getCharSequence("android.text").toString(),
        )
    }
}
