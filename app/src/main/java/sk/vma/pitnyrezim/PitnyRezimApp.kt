package sk.vma.pitnyrezim

import android.app.Application

open class PitnyRezimApp : Application() {
    lateinit var container: AppContainer

    protected open fun createContainer(): AppContainer = AppContainer.create(this)

    override fun onCreate() {
        super.onCreate()
        container = createContainer()
    }
}
