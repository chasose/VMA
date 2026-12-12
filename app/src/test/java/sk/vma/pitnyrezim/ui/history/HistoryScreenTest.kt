package sk.vma.pitnyrezim.ui.history

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import sk.vma.pitnyrezim.ui.AppNavigation
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.testutil.MutableClock
import sk.vma.pitnyrezim.testutil.TestApp
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
class HistoryScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var container: AppContainer
    private lateinit var clock: MutableClock

    @Before
    fun setUp() {
        container = ApplicationProvider.getApplicationContext<TestApp>().container
        clock = container.clock as MutableClock
    }

    private fun addAt(dateTime: LocalDateTime, vararg amounts: Int) = runBlocking {
        clock.setLocal(dateTime)
        amounts.forEach { container.drinkRepository.add(it) }
    }

    private fun show() {
        val vm = HistoryViewModel(container.drinkRepository, container.settingsRepository, container.clock)
        rule.setContent { HistoryScreen(vm) }
    }

    private fun awaitText(text: String) {
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun awaitNoText(text: String) {
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty() }
    }

    private val labels = listOf("Dnes", "Včera", "Št 10. 12.", "St 9. 12.", "Ut 8. 12.", "Po 7. 12.", "Ne 6. 12.")

    /** Každý deň od 12. 12. späť dostane iný súčet: 250, 500, 750, ... 1 750 ml. */
    private fun seedWeek() {
        val amountsPerDay = listOf(
            listOf(250), listOf(500), listOf(500, 250), listOf(500, 500),
            listOf(500, 500, 250), listOf(500, 500, 500), listOf(500, 500, 500, 250),
        )
        amountsPerDay.forEachIndexed { i, amounts ->
            addAt(LocalDateTime.of(2026, 12, 12, 9, 30).minusDays(i.toLong()), *amounts.toIntArray())
        }
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 9, 30))
    }

    private fun row(i: Int) = rule.onAllNodesWithTag("history_row")[i]

    @Test
    fun showsSevenRows() {
        seedWeek()
        show()
        awaitText("1 750 ml")
        rule.onAllNodesWithTag("history_row").assertCountEquals(7)
        val totals = listOf("250 ml", "500 ml", "750 ml", "1 000 ml", "1 250 ml", "1 500 ml", "1 750 ml")
        labels.forEachIndexed { i, label ->
            row(i).assert(hasAnyDescendant(hasText(label)))
            row(i).assert(hasAnyDescendant(hasText(totals[i])))
        }
    }

    @Test
    fun showsSplnene() {
        seedWeek()
        runBlocking { container.settingsRepository.setDailyGoalMl(1500) }
        show()
        awaitText("1 750 ml")
        // Splnené sú dni so súčtom aspoň 1 500 ml: 7. 12. (1 500) a 6. 12. (1 750), teda 6. a 7. riadok.
        rule.onAllNodesWithText("Splnené").assertCountEquals(2)
        for (i in 0..6) {
            if (i >= 5) {
                row(i).assert(hasAnyDescendant(hasText("Splnené")))
            } else {
                row(i).assert(!hasAnyDescendant(hasText("Splnené")))
            }
        }
    }

    @Test
    @Config(qualifiers = "w780dp-h360dp-land")
    fun lastRowReachableInLandscape() {
        seedWeek()
        rule.setContent { AppNavigation() }
        rule.onNodeWithText("História").performClick()
        awaitText("1 750 ml")
        row(6).performScrollTo().assertIsDisplayed()
        row(6).assert(hasAnyDescendant(hasText("Ne 6. 12.")))
    }

    @Test
    fun goalChangeUpdatesSplnene() {
        addAt(LocalDateTime.of(2026, 12, 12, 9, 30), 500, 500, 500, 250)
        show()
        awaitText("1 750 ml")
        rule.onAllNodesWithText("Splnené").assertCountEquals(0)
        runBlocking { container.settingsRepository.setDailyGoalMl(1500) }
        awaitText("Splnené")
        runBlocking { container.settingsRepository.setDailyGoalMl(2000) }
        awaitNoText("Splnené")
    }
}
