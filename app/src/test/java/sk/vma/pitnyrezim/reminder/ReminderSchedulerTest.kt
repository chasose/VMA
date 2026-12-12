package sk.vma.pitnyrezim.reminder

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.testutil.MutableClock
import sk.vma.pitnyrezim.testutil.TestApp
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class ReminderSchedulerTest {
    private lateinit var container: AppContainer
    private lateinit var workManager: WorkManager
    private lateinit var clock: MutableClock

    @Before
    fun setUp() {
        container = ApplicationProvider.getApplicationContext<TestApp>().container
        workManager = WorkManager.getInstance(ApplicationProvider.getApplicationContext<Context>())
        clock = container.clock as MutableClock
    }

    private fun infos(): List<WorkInfo> = workManager.getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get()

    @Test
    fun schedulesNextSlotDelay() {
        container.reminderScheduler.scheduleNext(ExistingWorkPolicy.KEEP)

        val info = infos().single()
        assertEquals(WorkInfo.State.ENQUEUED, info.state)
        assertEquals(TimeUnit.MINUTES.toMillis(30), info.initialDelayMillis)
    }

    @Test
    fun delayAcrossDstChange() {
        clock.setLocal(LocalDateTime.of(2026, 10, 25, 1, 30))
        container.reminderScheduler.scheduleNext(ExistingWorkPolicy.KEEP)

        val info = infos().single()
        assertEquals(TimeUnit.MINUTES.toMillis(9 * 60 + 30), info.initialDelayMillis)
    }

    @Test
    fun keepDoesNotDuplicate() {
        container.reminderScheduler.scheduleNext(ExistingWorkPolicy.KEEP)
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 11, 0))
        container.reminderScheduler.scheduleNext(ExistingWorkPolicy.KEEP)

        val info = infos().single()
        assertEquals(TimeUnit.MINUTES.toMillis(30), info.initialDelayMillis)
    }
}
