package sk.vma.pitnyrezim.ui.history

import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.testutil.MutableClock
import sk.vma.pitnyrezim.testutil.TestApp
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HistoryViewModelTest {
    private lateinit var container: AppContainer
    private lateinit var clock: MutableClock
    private val created = mutableListOf<HistoryViewModel>()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        container = ApplicationProvider.getApplicationContext<TestApp>().container
        clock = container.clock as MutableClock
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Na konci zruší viewModelScope, inak by ticker bežal donekonečna vo virtuálnom čase a runTest by sa nikdy neskončil. */
    private fun test(body: suspend TestScope.() -> Unit) = runTest {
        try {
            body()
        } finally {
            created.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.awaitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000
        while (true) {
            testScheduler.runCurrent()
            if (condition()) return
            check(System.currentTimeMillis() < deadline) { "Podmienka sa nesplnila" }
            Thread.sleep(5)
        }
    }

    @Test
    fun shiftsAfterMidnight() = test {
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 23, 59, 30))
        runBlocking { container.drinkRepository.add(500) }
        val vm = HistoryViewModel(container.drinkRepository, container.settingsRepository, clock).also { created += it }
        backgroundScope.launch { vm.state.collect { } }
        awaitUntil { vm.state.value.days.first().day == LocalDate.of(2026, 12, 12) && vm.state.value.days.first().totalMl == 500 }

        clock.advanceMillis(60_000)
        testScheduler.advanceTimeBy(60_001)
        awaitUntil { vm.state.value.days.first().day == LocalDate.of(2026, 12, 13) }

        val days = vm.state.value.days
        assertEquals(7, days.size)
        assertEquals(LocalDate.of(2026, 12, 13), days[0].day)
        assertEquals(0, days[0].totalMl)
        assertEquals(LocalDate.of(2026, 12, 12), days[1].day)
        assertEquals(500, days[1].totalMl)
        assertEquals(LocalDate.of(2026, 12, 7), days[6].day)
    }
}
