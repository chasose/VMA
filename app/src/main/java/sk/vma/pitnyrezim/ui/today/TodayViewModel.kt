package sk.vma.pitnyrezim.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import sk.vma.pitnyrezim.data.DrinkRepository
import sk.vma.pitnyrezim.data.SettingsRepository
import sk.vma.pitnyrezim.domain.Drink
import sk.vma.pitnyrezim.domain.HydrationRules
import sk.vma.pitnyrezim.haptics.Haptics
import sk.vma.pitnyrezim.ui.currentDateFlow
import java.time.Clock
import java.time.LocalDate

data class TodayUiState(
    val totalMl: Int,
    val goalMl: Int,
    val percent: Int,
    val progress: Float,
    val goalMet: Boolean,
    val canUndo: Boolean,
)

class TodayViewModel(
    private val drinks: DrinkRepository,
    private val settings: SettingsRepository,
    private val haptics: Haptics,
    private val clock: Clock,
) : ViewModel() {
    private val mutex = Mutex()

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<TodayUiState> = combine(
        currentDateFlow(clock).flatMapLatest { day -> drinks.observeFrom(day).map { day to it } },
        settings.dailyGoalMl,
    ) { (day, list), goal -> buildState(day, list, goal) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), buildState(LocalDate.now(clock), emptyList(), HydrationRules.DEFAULT_GOAL_ML))

    private fun buildState(day: LocalDate, list: List<Drink>, goal: Int): TodayUiState {
        val zone = clock.zone
        val total = HydrationRules.totalFor(list, day, zone)
        return TodayUiState(
            totalMl = total,
            goalMl = goal,
            percent = HydrationRules.percent(total, goal),
            progress = HydrationRules.progress(total, goal),
            goalMet = total >= goal,
            canUndo = list.any { HydrationRules.totalFor(listOf(it), day, zone) > 0 },
        )
    }

    /** Pridania idú postupne, súčet pred pridaním sa číta z databázy (V6). */
    fun add(amountMl: Int) {
        viewModelScope.launch {
            mutex.withLock {
                val day = LocalDate.now(clock)
                val before = drinks.totalFor(day)
                drinks.add(amountMl)
                val after = drinks.totalFor(day)
                val goal = settings.dailyGoalMl.first()
                if (HydrationRules.goalJustReached(before, after, goal)) haptics.goalReached()
            }
        }
    }

    fun undo() {
        viewModelScope.launch {
            mutex.withLock { drinks.undoLast(LocalDate.now(clock)) }
        }
    }
}
