package sk.vma.pitnyrezim.ui.today

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import android.os.Looper
import org.junit.Assert.assertEquals
import org.robolectric.Shadows.shadowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.testutil.FakeHaptics
import sk.vma.pitnyrezim.testutil.MutableClock
import sk.vma.pitnyrezim.testutil.TestApp
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
class TodayScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var container: AppContainer
    private lateinit var haptics: FakeHaptics

    @Before
    fun setUp() {
        container = ApplicationProvider.getApplicationContext<TestApp>().container
        haptics = container.haptics as FakeHaptics
    }

    private fun seed(vararg amounts: Int) = runBlocking { amounts.forEach { container.drinkRepository.add(it) } }

    private lateinit var vm: TodayViewModel

    private fun show() {
        vm = TodayViewModel(container.drinkRepository, container.settingsRepository, container.haptics, container.clock)
        rule.setContent { TodayScreen(vm) }
    }

    /** Klikne a počká, kým add() celé dobehne (aj rozhodnutie o vibrácii), až potom sa kontroluje FakeHaptics. */
    private fun clickAndAwaitJobs(text: String) {
        val parent = vm.viewModelScope.coroutineContext[Job]!!
        val before = parent.children.toSet()
        rule.onNodeWithText(text).performClick()
        val started = parent.children.filter { it !in before }.toList()
        rule.waitUntil(10_000) {
            shadowOf(Looper.getMainLooper()).idle()
            started.all { it.isCompleted }
        }
    }

    private fun awaitText(text: String) {
        rule.waitUntil(10_000) { rule.onAllNodesWithTextCount(text) > 0 }
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(text: String) =
        onAllNodes(androidx.compose.ui.test.hasText(text)).fetchSemanticsNodes().size

    @Test
    fun firstLaunchShowsZero() {
        show()
        rule.onNodeWithTag("screen_today").assertExists()
        rule.onNodeWithText("0 ml").assertExists()
        rule.onNodeWithText("z 2 000 ml (0 %)").assertExists()
    }

    @Test
    fun showsTodayTotal() {
        seed(250, 500)
        show()
        awaitText("750 ml")
        rule.onNodeWithText("z 2 000 ml (37 %)").assertExists()
    }

    @Test
    fun add250UpdatesTotal() {
        seed(250, 500)
        show()
        awaitText("750 ml")
        rule.onNodeWithText("+250 ml").performClick()
        awaitText("1 000 ml")
        rule.onNodeWithText("z 2 000 ml (50 %)").assertExists()
    }

    @Test
    fun progressFullOverGoal() {
        seed(500, 500, 500, 500, 500)
        show()
        awaitText("2 500 ml")
        rule.onNodeWithText("z 2 000 ml (125 %)").assertExists()
        rule.onNodeWithTag("progress").assertRangeInfoEquals(ProgressBarRangeInfo(1f, 0f..1f))
    }

    @Test
    fun undoDisabledWithoutTodayEntries() {
        val clock = container.clock as MutableClock
        clock.setLocal(LocalDateTime.of(2026, 12, 11, 20, 0))
        seed(500)
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 9, 30))
        show()
        rule.onNodeWithText("0 ml").assertExists()
        rule.onNodeWithText("Vrátiť posledný").assertIsNotEnabled()
    }

    @Test
    fun undoEnabledWithTodayEntry() {
        seed(500)
        show()
        awaitText("500 ml")
        rule.waitUntil(10_000) { runCatching { rule.onNodeWithText("Vrátiť posledný").assertIsEnabled() }.isSuccess }
    }

    @Test
    fun reachingGoalVibratesOnceAndShowsText() {
        seed(500, 500, 500, 250)
        show()
        awaitText("1 750 ml")
        rule.onNodeWithText("Denný cieľ splnený").assertDoesNotExist()
        clickAndAwaitJobs("+250 ml")
        awaitText("Denný cieľ splnený")
        assertEquals(1, haptics.goalReachedCount)
    }

    @Test
    fun goalChangeUpdatesWithoutVibration() {
        seed(500, 500, 500, 250)
        show()
        awaitText("1 750 ml")
        runBlocking { container.settingsRepository.setDailyGoalMl(1500) }
        awaitText("Denný cieľ splnený")
        rule.onNodeWithText("z 1 500 ml (116 %)").assertExists()
        assertEquals(0, haptics.goalReachedCount)
    }
}
