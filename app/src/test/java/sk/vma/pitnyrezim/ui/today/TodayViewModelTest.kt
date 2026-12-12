package sk.vma.pitnyrezim.ui.today

import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.testutil.FakeHaptics
import sk.vma.pitnyrezim.testutil.MutableClock
import sk.vma.pitnyrezim.testutil.TestApp
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TodayViewModelTest {
    private lateinit var container: AppContainer
    private lateinit var clock: MutableClock
    private lateinit var haptics: FakeHaptics

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        container = ApplicationProvider.getApplicationContext<TestApp>().container
        clock = container.clock as MutableClock
        haptics = container.haptics as FakeHaptics
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val created = mutableListOf<TodayViewModel>()

    private fun viewModel() =
        TodayViewModel(container.drinkRepository, container.settingsRepository, container.haptics, clock).also { created += it }

    /** Na konci zruší viewModelScope, inak by ticker bežal donekonečna vo virtuálnom čase a runTest by sa nikdy neskončil. */
    private fun test(body: suspend TestScope.() -> Unit) = runTest {
        try {
            body()
        } finally {
            created.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun seed(vararg amounts: Int) = runBlocking { amounts.forEach { container.drinkRepository.add(it) } }

    /** Spustí zber stavu (WhileSubscribed), bez neho sa nič nepočíta. */
    private fun TestScope.subscribe(vm: TodayViewModel): Job =
        backgroundScope.launch { vm.state.collect { } }

    /** Čaká na skutočné Room vlákna, virtuálny čas neposúva. */
    private fun TestScope.awaitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000
        while (true) {
            testScheduler.runCurrent()
            if (condition()) return
            check(System.currentTimeMillis() < deadline) { "Podmienka sa nesplnila" }
            Thread.sleep(5)
        }
    }

    /** Spustí akciu a počká, kým dobehnú všetky úlohy, ktoré vo viewModelScope vznikli (add/undo celé). */
    private fun TestScope.runAndAwaitJobs(vm: TodayViewModel, action: () -> Unit) {
        val parent = vm.viewModelScope.coroutineContext[Job]!!
        val before = parent.children.toSet()
        action()
        val started = parent.children.filter { it !in before }.toList()
        awaitUntil { started.all { it.isCompleted } }
    }

    @Test
    fun resetsAfterMidnight() = test {
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 23, 59, 30))
        seed(500)
        val vm = viewModel()
        subscribe(vm)
        awaitUntil { vm.state.value.totalMl == 500 }

        clock.advanceMillis(60_000)
        testScheduler.advanceTimeBy(60_001)
        awaitUntil { vm.state.value.totalMl == 0 }
        assertFalse(vm.state.value.canUndo)
    }

    @Test
    fun newSubscriberSeesCurrentDate() = test {
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 23, 59, 30))
        seed(500)
        val vm = viewModel()
        val first = subscribe(vm)
        awaitUntil { vm.state.value.totalMl == 500 }

        // Odberateľ odíde, zber sa zastaví (WhileSubscribed bez timeoutu), hodiny medzitým prejdú polnoc bez tiknutia.
        first.cancel()
        testScheduler.runCurrent()
        clock.advanceMillis(60_000)

        subscribe(vm)
        awaitUntil { vm.state.value.totalMl == 0 }
        assertFalse(vm.state.value.canUndo)
    }

    @Test
    fun recomputesOnZoneChange() = test {
        // 12. 12. 00:30 v Bratislave je 11. 12. 23:30 v New Yorku
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 0, 30))
        seed(500)
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 9, 30))
        val vm = viewModel()
        subscribe(vm)
        awaitUntil { vm.state.value.totalMl == 500 }

        // 9:30 v Bratislave je 3:30 v New Yorku, dátum ostáva 12. 12.
        clock.setZone(ZoneId.of("America/New_York"))
        testScheduler.advanceTimeBy(60_001)
        awaitUntil { vm.state.value.totalMl == 0 }
    }

    @Test
    fun noVibrationWhenAlreadyMet() = test {
        seed(500, 500, 500, 500)
        val vm = viewModel()
        subscribe(vm)
        awaitUntil { vm.state.value.totalMl == 2000 }

        runAndAwaitJobs(vm) { vm.add(250) }
        awaitUntil { vm.state.value.totalMl == 2250 }
        assertEquals(0, haptics.goalReachedCount)
    }

    @Test
    fun fastDoubleAddVibratesOnce() = test {
        seed(500, 500, 500)
        val vm = viewModel()
        subscribe(vm)
        awaitUntil { vm.state.value.totalMl == 1500 }

        runAndAwaitJobs(vm) {
            vm.add(500)
            vm.add(500)
        }
        awaitUntil { vm.state.value.totalMl == 2500 }
        assertEquals(1, haptics.goalReachedCount)
    }

    @Test
    fun vibratesAtCustomGoal() = test {
        runBlocking { container.settingsRepository.setDailyGoalMl(3000) }
        seed(500, 500, 500)
        val vm = viewModel()
        subscribe(vm)
        awaitUntil { vm.state.value.totalMl == 1500 && vm.state.value.goalMl == 3000 }

        runAndAwaitJobs(vm) { vm.add(500) }
        assertEquals(0, haptics.goalReachedCount)
        runAndAwaitJobs(vm) { vm.add(500) }
        assertEquals(2500, container.drinkRepository.totalFor(clock.let { java.time.LocalDate.now(it) }))
        assertEquals(0, haptics.goalReachedCount)
        runAndAwaitJobs(vm) { vm.add(500) }
        assertEquals(1, haptics.goalReachedCount)
        runAndAwaitJobs(vm) { vm.add(250) }
        assertEquals(1, haptics.goalReachedCount)
    }

    @Test
    fun undoBelowGoalThenAddVibratesAgain() = test {
        seed(500, 500, 500, 250, 250)
        val vm = viewModel()
        subscribe(vm)
        awaitUntil { vm.state.value.totalMl == 2000 && vm.state.value.goalMet }

        runAndAwaitJobs(vm) { vm.undo() }
        awaitUntil { vm.state.value.totalMl == 1750 }
        assertFalse(vm.state.value.goalMet)
        assertEquals(0, haptics.goalReachedCount)

        runAndAwaitJobs(vm) { vm.add(250) }
        awaitUntil { vm.state.value.totalMl == 2000 }
        assertTrue(vm.state.value.goalMet)
        assertEquals(1, haptics.goalReachedCount)
    }
}
