package sk.vma.pitnyrezim

import android.app.Application
import androidx.work.Configuration
import androidx.work.ExistingWorkPolicy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

open class PitnyRezimApp : Application(), Configuration.Provider {
    lateinit var container: AppContainer

    protected open fun createContainer(): AppContainer = AppContainer.create(this)

    /** P4: ak sú pripomienky zapnuté, naplánuje najbližší čas s KEEP. TestApp ho prepíše na prázdny. */
    protected open fun scheduleRemindersOnStart() {
        val enabled = runBlocking { container.settingsRepository.remindersEnabled.first() }
        if (enabled) container.reminderScheduler.scheduleNext(ExistingWorkPolicy.KEEP)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = createContainer()
        container.notifier.ensureChannel()
        scheduleRemindersOnStart()
    }
}
