package sk.vma.pitnyrezim.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import sk.vma.pitnyrezim.data.DrinkRepository
import sk.vma.pitnyrezim.data.SettingsRepository
import java.time.Clock
import sk.vma.pitnyrezim.domain.HydrationRules
import sk.vma.pitnyrezim.reminder.ReminderNotifier
import sk.vma.pitnyrezim.reminder.ReminderScheduler

data class SettingsUiState(
    val goalMl: Int,
    val canDecrease: Boolean,
    val canIncrease: Boolean,
    val remindersEnabled: Boolean,
    val showNotificationsWarning: Boolean,
)

class SettingsViewModel(
    private val settings: SettingsRepository,
    private val drinks: DrinkRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: ReminderNotifier,
    private val clock: Clock,
) : ViewModel() {

    private val notificationsEnabled = MutableStateFlow(notifier.areNotificationsEnabled())

    val state: StateFlow<SettingsUiState> = combine(
        settings.dailyGoalMl,
        settings.remindersEnabled,
        notificationsEnabled,
    ) { goal, reminders, notifications ->
        buildState(goal, reminders, notifications)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(),
        buildState(HydrationRules.DEFAULT_GOAL_ML, true, notificationsEnabled.value),
    )

    private fun buildState(goal: Int, reminders: Boolean, notifications: Boolean) = SettingsUiState(
        goalMl = goal,
        canDecrease = goal > HydrationRules.MIN_GOAL_ML,
        canIncrease = goal < HydrationRules.MAX_GOAL_ML,
        remindersEnabled = reminders,
        showNotificationsWarning = reminders && !notifications, // P9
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
        viewModelScope.launch {
            settings.setRemindersEnabled(enabled)
            if (enabled) scheduler.scheduleNext(ExistingWorkPolicy.KEEP) else scheduler.cancel() // P4, P6
        }
    }

    /** P9: volá sa pri ON_RESUME. */
    fun refreshNotificationsWarning() {
        notificationsEnabled.value = notifier.areNotificationsEnabled()
    }

    /** Iba v debug buildoch: ihneď zobrazí pripomienku s aktuálnymi hodnotami. */
    fun sendTestReminder() {
        viewModelScope.launch {
            val total = drinks.totalFor(clock.instant().atZone(clock.zone).toLocalDate())
            val goal = settings.dailyGoalMl.first()
            notifier.show(total, goal)
        }
    }
}
