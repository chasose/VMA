package sk.vma.pitnyrezim.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import sk.vma.pitnyrezim.domain.HydrationRules

class SettingsRepository(private val dataStore: DataStore<Preferences>) {
    val dailyGoalMl: Flow<Int> = dataStore.data.map { it[GOAL_KEY] ?: HydrationRules.DEFAULT_GOAL_ML }
    val remindersEnabled: Flow<Boolean> = dataStore.data.map { it[REMINDERS_KEY] ?: true }

    suspend fun setDailyGoalMl(value: Int) {
        require(HydrationRules.isValidGoal(value)) { "Neplatný cieľ: $value" }
        dataStore.edit { it[GOAL_KEY] = value }
    }

    suspend fun setRemindersEnabled(value: Boolean) {
        dataStore.edit { it[REMINDERS_KEY] = value }
    }

    private companion object {
        val GOAL_KEY = intPreferencesKey("daily_goal_ml")
        val REMINDERS_KEY = booleanPreferencesKey("reminders_enabled")
    }
}
