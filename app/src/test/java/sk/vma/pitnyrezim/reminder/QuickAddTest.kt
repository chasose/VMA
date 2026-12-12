package sk.vma.pitnyrezim.reminder

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import sk.vma.pitnyrezim.AppContainer
import sk.vma.pitnyrezim.data.DrinkEntry
import sk.vma.pitnyrezim.data.DrinkEntryDao
import sk.vma.pitnyrezim.data.DrinkRepository
import sk.vma.pitnyrezim.testutil.MutableClock
import sk.vma.pitnyrezim.testutil.TestApp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class QuickAddTest {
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
        manager = context.getSystemService(NotificationManager::class.java)
    }

    private fun total(day: LocalDate) = runBlocking { container.drinkRepository.totalFor(day) }

    @Test
    fun addsOneEntryAndCancelsReminder() {
        runBlocking { container.drinkRepository.add(500) }
        container.notifier.show(500, 2000)
        assertNotNull(shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID))

        runBlocking { container.quickAdd.addFromReminder() }

        assertEquals(750, total(LocalDate.of(2026, 12, 12)))
        val entries = runBlocking {
            val zone = clock.zone
            val from = clock.instant().atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
            container.database.drinkEntryDao().observeFrom(from).first()
        }
        assertEquals(2, entries.size)
        assertEquals(250, entries[0].amountMl)
        assertEquals(clock.millis(), entries[0].createdAt)
        assertNull(shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID))
    }

    @Test
    fun afterMidnightAddsToNewDay() {
        clock.setLocal(LocalDateTime.of(2026, 12, 13, 0, 10))

        runBlocking { container.quickAdd.addFromReminder() }

        assertEquals(250, total(LocalDate.of(2026, 12, 13)))
        assertEquals(0, total(LocalDate.of(2026, 12, 12)))
    }

    @Test
    fun failureKeepsReminder() {
        container.notifier.show(0, 2000)
        assertNotNull(shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID))
        val failingDao = object : DrinkEntryDao {
            override suspend fun insert(entry: DrinkEntry): Long = throw IllegalStateException("insert zlyhal")
            override fun observeFrom(fromMs: Long) = throw UnsupportedOperationException()
            override suspend fun latestBetween(fromMs: Long, toMs: Long): DrinkEntry? = throw UnsupportedOperationException()
            override suspend fun sumBetween(fromMs: Long, toMs: Long): Int = throw UnsupportedOperationException()
            override suspend fun delete(entry: DrinkEntry) = throw UnsupportedOperationException()
        }
        val quickAdd = QuickAdd(DrinkRepository(failingDao, MutableClock(clock.instant(), ZoneId.of("Europe/Bratislava"))), container.notifier)

        try {
            runBlocking { quickAdd.addFromReminder() }
            fail("očakávala sa výnimka")
        } catch (e: IllegalStateException) {
            assertEquals("insert zlyhal", e.message)
        }

        assertNotNull(shadowOf(manager).getNotification(ReminderNotifier.NOTIFICATION_ID))
    }
}
