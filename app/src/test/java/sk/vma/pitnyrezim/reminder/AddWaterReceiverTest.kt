package sk.vma.pitnyrezim.reminder

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBroadcastPendingResult
import org.robolectric.shadows.ShadowLog
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.testutil.FakeHaptics
import sk.vma.pitnyrezim.testutil.TestApp
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class AddWaterReceiverTest {
    private lateinit var app: TestApp
    private lateinit var container: AppContainer
    private lateinit var manager: NotificationManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<TestApp>()
        container = app.container
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        manager = app.getSystemService(NotificationManager::class.java)
    }

    private fun add(ml: Int) = runBlocking { container.drinkRepository.add(ml) }

    private fun total() = runBlocking { container.drinkRepository.totalFor(LocalDate.of(2026, 12, 12)) }

    private fun receiver(): AddWaterReceiver =
        shadowOf(app).registeredReceivers.map { it.broadcastReceiver }.filterIsInstance<AddWaterReceiver>().last()

    /** Pošle akciu z notifikácie a počká na finish() receivera. */
    private fun tapActionAndAwaitFinish() {
        val notification = shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID)
        notification.actions[0].actionIntent.send()
        shadowOf(Looper.getMainLooper()).idle()
        val result = shadowOf(receiver()).originalPendingResult
        Shadow.extract<ShadowBroadcastPendingResult>(result).future.get(10, TimeUnit.SECONDS)
    }

    @Test
    fun broadcastAddsWater() {
        add(500)
        container.notifier.show(500, 2000)

        tapActionAndAwaitFinish()

        assertEquals(750, total())
        assertEquals(null, shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID))
    }

    @Test
    fun otherActionIsIgnored() {
        add(500)
        val intent = Intent(app, AddWaterReceiver::class.java).setAction("sk.vma.pitnyrezim.INE")
        app.sendBroadcast(intent)
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(shadowOf(receiver()).wentAsync())
        assertEquals(500, total())
    }

    @Test
    fun reachingGoalDoesNotVibrate() {
        add(500); add(500); add(500); add(250)
        assertEquals(1750, total())
        container.notifier.show(1750, 2000)

        tapActionAndAwaitFinish()

        assertEquals(2000, total())
        assertEquals(0, (container.haptics as FakeHaptics).goalReachedCount)
    }

    @Test
    fun failureDoesNotCrash() {
        add(500)
        container.notifier.show(500, 2000)
        val throwing = object : Clock() {
            override fun getZone(): ZoneId = ZoneId.of("Europe/Bratislava")
            override fun withZone(zone: ZoneId): Clock = this
            override fun instant(): Instant = throw IllegalStateException("hodiny zlyhali")
            override fun millis(): Long = throw IllegalStateException("hodiny zlyhali")
        }
        app.container = AppContainer(
            throwing, container.database, container.dataStore, container.haptics,
            container.notifier, container.reminderScheduler,
        )

        tapActionAndAwaitFinish()

        assertNotNull(shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID))
        assertTrue(ShadowLog.getLogsForTag("AddWaterReceiver").any { it.type == Log.WARN })
        app.container = container
        assertEquals(500, total())
    }
}
