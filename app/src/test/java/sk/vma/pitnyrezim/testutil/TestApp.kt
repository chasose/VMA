package sk.vma.pitnyrezim.testutil

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.PitnyRezimApp
import sk.vma.pitnyrezim.data.AppDatabase
import sk.vma.pitnyrezim.reminder.ReminderNotifier
import sk.vma.pitnyrezim.reminder.ReminderScheduler
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId

/** Aplikácia pre Robolectric testy: Room v pamäti, DataStore v dočasnom súbore, vlastné hodiny. */
class TestApp : PitnyRezimApp() {
    override fun scheduleRemindersOnStart() {
        // štart appky nesmie naplánovať úlohu, ktorú test nečaká
    }

    override fun createContainer(): AppContainer {
        WorkManagerTestInitHelper.initializeTestWorkManager(this)
        val zone = ZoneId.of("Europe/Bratislava")
        val clock = MutableClock(LocalDateTime.of(2026, 12, 12, 9, 30).atZone(zone).toInstant(), zone)
        val database = Room.inMemoryDatabaseBuilder(this, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val file = File.createTempFile("settings", ".preferences_pb").apply {
            delete()
            deleteOnExit()
        }
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { file },
        )
        return AppContainer(clock, database, dataStore, FakeHaptics(), ReminderNotifier(this), ReminderScheduler(WorkManager.getInstance(this), clock))
    }
}
