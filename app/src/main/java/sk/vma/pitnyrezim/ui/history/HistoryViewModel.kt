package sk.vma.pitnyrezim.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import sk.vma.pitnyrezim.data.DrinkRepository
import sk.vma.pitnyrezim.data.SettingsRepository
import sk.vma.pitnyrezim.domain.DaySummary
import sk.vma.pitnyrezim.domain.Drink
import sk.vma.pitnyrezim.domain.HistoryBuilder
import sk.vma.pitnyrezim.domain.HydrationRules
import sk.vma.pitnyrezim.ui.currentDateFlow
import java.time.Clock
import java.time.LocalDate

class HistoryViewModel(
    private val drinks: DrinkRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val days: StateFlow<List<DaySummary>> = combine(
        currentDateFlow(clock).flatMapLatest { today -> drinks.observeFrom(today.minusDays(6)).map { today to it } },
        settings.dailyGoalMl,
    ) { (today, list), goal -> build(today, list, goal) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            build(clock.instant().atZone(clock.zone).toLocalDate(), emptyList(), HydrationRules.DEFAULT_GOAL_ML),
        )

    private fun build(today: LocalDate, list: List<Drink>, goal: Int): List<DaySummary> =
        HistoryBuilder.lastSevenDays(list, today, clock.zone, goal)
}
