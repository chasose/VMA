package sk.vma.pitnyrezim.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import sk.vma.pitnyrezim.AppContainer
import java.io.File

class SettingsRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val scopes = mutableListOf<CoroutineScope>()

    private fun store(file: File): DataStore<Preferences> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scopes += scope
        return PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
    }

    @After
    fun tearDown() {
        scopes.forEach { it.cancel() }
    }

    @Test
    fun defaults() = runBlocking {
        val repo = SettingsRepository(store(tmp.newFolder().resolve("settings.preferences_pb")))
        assertEquals(2000, repo.dailyGoalMl.first())
        assertTrue(repo.remindersEnabled.first())
    }

    @Test
    fun valuesSurviveReopen() = runBlocking {
        val file = tmp.newFolder().resolve("settings.preferences_pb")
        val first = store(file)
        SettingsRepository(first).apply {
            setDailyGoalMl(3000)
            setRemindersEnabled(false)
        }
        scopes.first().cancel()
        val second = SettingsRepository(store(file))
        assertEquals(3000, second.dailyGoalMl.first())
        assertEquals(false, second.remindersEnabled.first())
    }

    @Test
    fun rejectsInvalidGoal() = runBlocking {
        val repo = SettingsRepository(store(tmp.newFolder().resolve("settings.preferences_pb")))
        for (bad in listOf(750, 900, 1100, 4250)) {
            try {
                repo.setDailyGoalMl(bad)
                fail("expected IllegalArgumentException for $bad")
            } catch (_: IllegalArgumentException) {
            }
        }
        assertEquals(2000, repo.dailyGoalMl.first())
    }

    @Test
    fun corruptFileFallsBackToDefaults() = runBlocking {
        val garbage = byteArrayOf(0x13, 0x37, -1, -2, 0x7F, 0x00, 0x55, -128, 0x42, 0x24)
        val file = tmp.newFolder().resolve("settings.preferences_pb")
        file.writeBytes(garbage)

        // bez ochrany sa čítanie poškodeného súboru končí výnimkou
        try {
            SettingsRepository(store(file)).dailyGoalMl.first()
            fail("expected CorruptionException")
        } catch (_: CorruptionException) {
        }

        scopes.last().cancel()
        file.writeBytes(garbage)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scopes += scope
        val repo = SettingsRepository(AppContainer.settingsDataStore(scope) { file })
        assertEquals(2000, repo.dailyGoalMl.first())
        assertTrue(repo.remindersEnabled.first())
    }
}
