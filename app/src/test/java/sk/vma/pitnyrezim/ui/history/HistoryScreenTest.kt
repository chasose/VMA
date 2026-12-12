package sk.vma.pitnyrezim.ui.history

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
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

    private fun days() = rule.onAllNodesWithTag("chart_day")
    private val chartLabels = listOf("Ne 6. 12.", "Po 7. 12.", "Ut 8. 12.", "St 9. 12.", "Št 10. 12.", "Včera", "Dnes")

    @Test
    fun chartHasSevenBarsOldestFirst() {
        seedWeek()
        show()
        awaitText("1 750 ml")
        days().assertCountEquals(7)
        val totals = listOf("1 750 ml", "1 500 ml", "1 250 ml", "1 000 ml", "750 ml", "500 ml", "250 ml")
        val xs = days().fetchSemanticsNodes().map { it.boundsInRoot.left }
        assertEquals(xs.sorted(), xs)
        assertEquals(7, xs.toSet().size)
        chartLabels.forEachIndexed { i, label ->
            days()[i].assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("$label: ${totals[i]}")))
        }
        // Skratky dní pod stĺpcami, zľava doprava.
        val abbreviations = listOf("Ne", "Po", "Ut", "St", "Št", "Pi", "So")
        val chartBottom = rule.onNodeWithTag("history_chart").fetchSemanticsNode().boundsInRoot.bottom
        val dayNodes = rule.onAllNodes(hasText("Ne") or hasText("Po") or hasText("Ut") or hasText("St") or
            hasText("Št") or hasText("Pi") or hasText("So")).fetchSemanticsNodes()
            .filter { it.boundsInRoot.top >= chartBottom - 0.5f && it.boundsInRoot.bottom <= chartBottom + 100f }
            .sortedBy { it.boundsInRoot.left }
        assertEquals(abbreviations, dayNodes.map { it.config[SemanticsProperties.Text].single().text })
    }

    @Test
    fun chartBarHeightsFollowTotals() {
        addAt(LocalDateTime.of(2026, 12, 11, 9, 30), 500, 500, 500, 500, 500, 500)
        addAt(LocalDateTime.of(2026, 12, 10, 9, 30), 500, 500, 500)
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 9, 30))
        show()
        awaitText("3 000 ml")
        val density = rule.density.density
        fun dp(px: Float) = px / density
        rule.onNodeWithTag("history_chart").assertHeightIsEqualTo(160.dp)
        val plot = rule.onNodeWithTag("history_chart").fetchSemanticsNode().boundsInRoot
        val bars = rule.onAllNodesWithTag("chart_bar").fetchSemanticsNodes()
        assertEquals(7, bars.size)
        // Najstarší vľavo: 6. 12. ... 10. 12. (1 500 ml, index 4), 11. 12. (3 000 ml, index 5), dnes (0 ml, index 6).
        assertEquals(160f, dp(bars[5].size.height.toFloat()), 1f)
        assertEquals(80f, dp(bars[4].size.height.toFloat()), 1f)
        assertEquals(0f, dp(bars[6].size.height.toFloat()), 1f)
        val line = rule.onNodeWithTag("chart_goal_line").fetchSemanticsNode().boundsInRoot
        assertEquals(53.3f, dp(line.top - plot.top), 1f)
        assertEquals(2f, dp(line.height), 0.5f)
    }

    @Test
    fun chartDescriptionsMarkGoalMet() {
        seedWeek()
        runBlocking { container.settingsRepository.setDailyGoalMl(1500) }
        show()
        awaitText("1 750 ml")
        fun descriptions() = days().fetchSemanticsNodes().map { it.config[SemanticsProperties.ContentDescription].single() }
        rule.waitUntil(10_000) { descriptions().count { it.endsWith(", splnené") } == 2 }
        // Najstarší dni vľavo (1 750 a 1 500 ml) sú splnené.
        assertEquals(listOf(true, true, false, false, false, false, false), descriptions().map { it.endsWith(", splnené") })
        runBlocking { container.settingsRepository.setDailyGoalMl(1000) }
        rule.waitUntil(10_000) { descriptions().count { it.endsWith(", splnené") } == 4 }
        assertEquals(listOf(true, true, true, true, false, false, false), descriptions().map { it.endsWith(", splnené") })
    }

    @Test
    fun chartColumnsFullHeightBarsAtBottom() {
        addAt(LocalDateTime.of(2026, 12, 11, 9, 30), 500, 500, 500, 500, 500, 500)
        addAt(LocalDateTime.of(2026, 12, 10, 9, 30), 500, 500, 500)
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 9, 30))
        show()
        awaitText("3 000 ml")
        val density = rule.density.density
        fun dp(px: Float) = px / density
        val plot = rule.onNodeWithTag("history_chart").fetchSemanticsNode().boundsInRoot
        val columns = days().fetchSemanticsNodes()
        val bars = rule.onAllNodesWithTag("chart_bar").fetchSemanticsNodes()
        assertEquals(7, columns.size)
        assertEquals(7, bars.size)
        columns.forEach { assertEquals(160f, dp(it.boundsInRoot.height), 1f) }
        // Výplň s 0 dp nemá v semantike žiadne hranice, preto sa spodok kontroluje iba pri nenulovej výplni.
        bars.filter { it.size.height > 0 }.forEach { assertEquals(0f, dp(plot.bottom - it.boundsInRoot.bottom), 1f) }
        // Dnes (index 6) má 0 ml, ale stĺpec má aj tak plnú výšku.
        assertEquals(0f, dp(bars[6].size.height.toFloat()), 1f)
        assertEquals(160f, dp(columns[6].boundsInRoot.height), 1f)
    }

    @Test
    fun goalLineFollowsGoal() {
        addAt(LocalDateTime.of(2026, 12, 12, 9, 30), 500, 500, 500)
        runBlocking { container.settingsRepository.setDailyGoalMl(2000) }
        show()
        awaitText("1 500 ml")
        val density = rule.density.density
        fun dp(px: Float) = px / density
        val plot = rule.onNodeWithTag("history_chart").fetchSemanticsNode().boundsInRoot
        fun lineTop() = dp(rule.onNodeWithTag("chart_goal_line").fetchSemanticsNode().boundsInRoot.top - plot.top)
        fun todayBar() = dp(rule.onAllNodesWithTag("chart_bar").fetchSemanticsNodes()[6].size.height.toFloat())
        rule.waitUntil(10_000) { kotlin.math.abs(todayBar() - 120f) <= 1f }
        assertEquals(0f, lineTop(), 1f)
        assertEquals(120f, todayBar(), 1f)
        runBlocking { container.settingsRepository.setDailyGoalMl(1000) }
        rule.waitUntil(10_000) { kotlin.math.abs(todayBar() - 160f) <= 1f }
        assertEquals(160f, todayBar(), 1f)
        assertEquals(53.3f, lineTop(), 1f)
    }
}
