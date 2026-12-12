package sk.vma.pitnyrezim

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import sk.vma.pitnyrezim.data.AppDatabase
import sk.vma.pitnyrezim.data.DrinkRepository
import sk.vma.pitnyrezim.data.SettingsRepository
import sk.vma.pitnyrezim.haptics.Haptics
import sk.vma.pitnyrezim.haptics.VibratorHaptics
import sk.vma.pitnyrezim.reminder.QuickAdd
import sk.vma.pitnyrezim.reminder.ReminderNotifier
import sk.vma.pitnyrezim.reminder.ReminderScheduler
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class AppContainer(
    val clock: Clock,
    val database: AppDatabase,
    val dataStore: DataStore<Preferences>,
    val haptics: Haptics,
    val notifier: ReminderNotifier,
    val reminderScheduler: ReminderScheduler,
) {
    val drinkRepository: DrinkRepository = DrinkRepository(database.drinkEntryDao(), clock)
    val settingsRepository: SettingsRepository = SettingsRepository(dataStore)
    val quickAdd: QuickAdd = QuickAdd(drinkRepository, notifier)

    companion object {
        /** Volá sa raz, DataStore smie mať pre súbor `settings` iba jednu inštanciu (R4). */
        fun create(context: Context): AppContainer {
            val app = context.applicationContext
            val clock = SystemZoneClock()
            return AppContainer(
                clock = clock,
                database = Room.databaseBuilder(app, AppDatabase::class.java, "pitny_rezim.db").build(),
                dataStore = settingsDataStore(
                    scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
                    produceFile = { app.preferencesDataStoreFile("settings") },
                ),
                haptics = VibratorHaptics(app),
                notifier = ReminderNotifier(app),
                reminderScheduler = ReminderScheduler(WorkManager.getInstance(app), clock),
            )
        }

        /** Poškodený súbor nastavení sa nahradí prázdnymi nastaveniami, teda predvolenými hodnotami (4.2). */
        fun settingsDataStore(scope: CoroutineScope, produceFile: () -> File): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                scope = scope,
                produceFile = produceFile,
            )
    }
}

/** Produkčné hodiny: pásmo sa berie z `ZoneId.systemDefault()` pri každom čítaní (D4). */
class SystemZoneClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}
