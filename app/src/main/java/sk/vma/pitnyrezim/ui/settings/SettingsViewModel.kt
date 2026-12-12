package sk.vma.pitnyrezim.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import sk.vma.pitnyrezim.data.SettingsRepository
import sk.vma.pitnyrezim.domain.HydrationRules

data class SettingsUiState(
    val goalMl: Int,
    val canDecrease: Boolean,
    val canIncrease: Boolean,
    val remindersEnabled: Boolean,
    val showNotificationsWarning: Boolean,
)

/** V kroku 5 iba `settings`; `scheduler` a `notifier` pribudnú v kroku 7. */
class SettingsViewModel(private val settings: SettingsRepository) : ViewModel() {

    val state: StateFlow<SettingsUiState> = combine(settings.dailyGoalMl, settings.remindersEnabled) { goal, reminders ->
        buildState(goal, reminders)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(),
        buildState(HydrationRules.DEFAULT_GOAL_ML, true),
    )

    private fun buildState(goal: Int, reminders: Boolean) = SettingsUiState(
        goalMl = goal,
        canDecrease = goal > HydrationRules.MIN_GOAL_ML,
        canIncrease = goal < HydrationRules.MAX_GOAL_ML,
        remindersEnabled = reminders,
        showNotificationsWarning = false, // P9 príde v kroku 7
    )

    fun decreaseGoal() = changeGoal(-1)

    fun increaseGoal() = changeGoal(1)

    private val goalMutex = Mutex()

    /** Zmeny cieľa idú postupne a nová hodnota sa počíta z uloženej hodnoty (C2). */
    private fun changeGoal(steps: Int) {
        viewModelScope.launch {
            goalMutex.withLock {
                val current = settings.dailyGoalMl.first()
                val next = HydrationRules.stepGoal(current, steps)
                if (next != current) settings.setDailyGoalMl(next)
            }
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setRemindersEnabled(enabled) }
    }
}
