package sk.vma.pitnyrezim.reminder

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.Manifest
import androidx.test.core.app.ApplicationProvider
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.MainActivity
import sk.vma.pitnyrezim.testutil.MutableClock
import sk.vma.pitnyrezim.testutil.TestApp
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class ReminderWorkerTest {
    private lateinit var context: Context
    private lateinit var container: AppContainer
    private lateinit var clock: MutableClock
    private lateinit var manager: NotificationManager

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<TestApp>()
        context = app
        container = app.container
        clock = container.clock as MutableClock
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        container.notifier.ensureChannel()
        manager = context.getSystemService(NotificationManager::class.java)
        // štart TestApp (9:30) je mimo okna pripomienky, preto sa čas nastaví do okna 12:00 až 13:00 (P5)
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 12, 30))
    }

    private fun runWorker(): ListenableWorker.Result =
        runBlocking { TestListenableWorkerBuilder<ReminderWorker>(context).build().doWork() }

    private fun addWater(ml: Int) = runBlocking { container.drinkRepository.add(ml) }

    private fun workInfos(): List<WorkInfo> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get()

    @Test
    fun postsReminderBelowGoal() {
        addWater(500)
        assertEquals(ListenableWorker.Result.success(), runWorker())

        val notification = shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID)
        assertNotNull(notification)
        val extras = notification.extras
        assertEquals("Čas napiť sa", extras.getCharSequence("android.title").toString())
        assertEquals("Dnes zatiaľ 500 z 2 000 ml.", extras.getCharSequence("android.text").toString())
        assertEquals(ReminderNotifier.CHANNEL_ID, notification.channelId)
        assertEquals(1, shadowOf(manager).size())
        // po dobehnutí je naplánovaná ďalšia
        assertEquals(1, workInfos().count { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun noReminderWhenGoalMet() {
        addWater(500); addWater(500); addWater(500); addWater(500)
        runWorker()

        assertEquals(0, shadowOf(manager).size())
        assertEquals(1, workInfos().count { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun secondReminderReplacesFirst() {
        addWater(250)
        runWorker()
        addWater(250)
        runWorker()

        assertEquals(1, shadowOf(manager).size())
        val notification = shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID)
        assertEquals("Dnes zatiaľ 500 z 2 000 ml.", notification.extras.getCharSequence("android.text").toString())
    }

    @Test
    fun contentIntentOpensMainActivity() {
        runWorker()

        val notification = shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID)
        val pending = notification.contentIntent
        assertNotNull(pending)
        val intent: Intent = shadowOf(pending).savedIntent
        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
        assertEquals(Intent.FLAG_ACTIVITY_CLEAR_TOP, intent.flags and Intent.FLAG_ACTIVITY_CLEAR_TOP)
        assertEquals(true, pending.isImmutable)
        assertEquals(true, notification.flags and android.app.Notification.FLAG_AUTO_CANCEL != 0)
    }

    @Test
    fun disabledDoesNothing() {
        runBlocking { container.settingsRepository.setRemindersEnabled(false) }
        assertEquals(ListenableWorker.Result.success(), runWorker())

        assertEquals(0, shadowOf(manager).size())
        assertEquals(0, workInfos().size)
    }

    @Test
    fun noNotificationWithoutPermission() {
        shadowOf(context as android.app.Application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        runWorker()

        assertEquals(0, shadowOf(manager).size())
    }

    @Test
    fun schedulesNextWithoutCancellingItself() {
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 9, 30))
        container.reminderScheduler.scheduleNext(ExistingWorkPolicy.KEEP)
        val first = workInfos().single()
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 10, 0))

        // spustí sa skutočná úloha cez WorkManager; v nej sa plánuje ďalšia s APPEND_OR_REPLACE
        WorkManagerTestInitHelper.getTestDriver(context)!!.setInitialDelayMet(first.id)

        // úloha beží na pozadí (CoroutineWorker), počkáme na jej dobehnutie
        val deadline = System.currentTimeMillis() + 10_000
        while (workInfos().first { it.id == first.id }.state != WorkInfo.State.SUCCEEDED &&
            System.currentTimeMillis() < deadline
        ) {
            Thread.sleep(20)
        }

        val infos = workInfos()
        assertEquals(WorkInfo.State.SUCCEEDED, infos.first { it.id == first.id }.state)
        val waiting = infos.filter { it.id != first.id }
        assertEquals(1, waiting.size)
        assertEquals(WorkInfo.State.ENQUEUED, waiting.single().state)
        assertEquals(TimeUnit.HOURS.toMillis(2), waiting.single().initialDelayMillis)
        assertNotNull(shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID))
    }

    @Test
    fun rerunDoesNotDuplicateChain() {
        // bežiaca úloha, za ktorou už čaká naplánovaná ďalšia (BLOCKED), nepridá ďalšiu
        container.reminderScheduler.scheduleNext(ExistingWorkPolicy.KEEP)
        val first = workInfos().single()
        container.reminderScheduler.scheduleNext(ExistingWorkPolicy.APPEND_OR_REPLACE)
        assertEquals(WorkInfo.State.BLOCKED, workInfos().single { it.id != first.id }.state)

        WorkManagerTestInitHelper.getTestDriver(context)!!.setInitialDelayMet(first.id)

        val deadline = System.currentTimeMillis() + 10_000
        while (workInfos().first { it.id == first.id }.state != WorkInfo.State.SUCCEEDED &&
            System.currentTimeMillis() < deadline
        ) {
            Thread.sleep(20)
        }

        val infos = workInfos()
        assertEquals(WorkInfo.State.SUCCEEDED, infos.first { it.id == first.id }.state)
        assertEquals(1, infos.count { !it.state.isFinished })
    }

    @Test
    fun lateRunDoesNotNotify() {
        clock.setLocal(LocalDateTime.of(2026, 12, 13, 0, 40))
        assertEquals(ListenableWorker.Result.success(), runWorker())

        assertEquals(0, shadowOf(manager).size())
        val waiting = workInfos().single { it.state == WorkInfo.State.ENQUEUED }
        assertEquals(TimeUnit.MINUTES.toMillis(9 * 60 + 20), waiting.initialDelayMillis)
    }

    @Test
    fun runWithinHourAfterSlotNotifies() {
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 20, 59))
        runWorker()

        assertEquals(1, shadowOf(manager).size())
    }

    @Test
    fun usesCurrentGoal() {
        runBlocking { container.settingsRepository.setDailyGoalMl(3000) }
        repeat(5) { addWater(500) }
        runWorker()

        val notification = shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID)
        assertEquals("Dnes zatiaľ 2 500 z 3 000 ml.", notification.extras.getCharSequence("android.text").toString())
    }

    @Test
    fun noNotificationWhenDisabledInSystem() {
        shadowOf(manager).setNotificationsEnabled(false)
        assertEquals(ListenableWorker.Result.success(), runWorker())

        assertEquals(0, shadowOf(manager).size())
    }

    @Test
    fun exceptionStillSchedulesNext() {
        // bez tabuľky záznamov vyhodí čítanie dnešného súčtu výnimku
        container.database.openHelper.writableDatabase.execSQL("DROP TABLE drink_entry")
        assertEquals(ListenableWorker.Result.success(), runWorker())

        assertEquals(1, workInfos().count { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun reminderHasAdd250Action() {
        runWorker()

        val notification = shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID)
        assertEquals(1, notification.actions.size)
        val action = notification.actions[0]
        assertEquals("+250 ml", action.title.toString())
        val pending = action.actionIntent
        assertEquals(true, shadowOf(pending).isBroadcastIntent)
        assertEquals(true, pending.isImmutable)
        val intent: Intent = shadowOf(pending).savedIntent
        assertEquals(AddWaterReceiver::class.java.name, intent.component?.className)
        assertEquals(AddWaterReceiver.ACTION_ADD_250, intent.action)
    }
}
