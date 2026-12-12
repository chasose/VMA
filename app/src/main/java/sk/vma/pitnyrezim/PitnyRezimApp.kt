package sk.vma.pitnyrezim

import android.app.Application
import androidx.work.Configuration

open class PitnyRezimApp : Application(), Configuration.Provider {
    lateinit var container: AppContainer

    protected open fun createContainer(): AppContainer = AppContainer.create(this)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = createContainer()
    }
}
