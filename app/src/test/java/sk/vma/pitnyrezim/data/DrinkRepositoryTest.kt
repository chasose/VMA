package sk.vma.pitnyrezim.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import sk.vma.pitnyrezim.testutil.MutableClock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class DrinkRepositoryTest {
    private val zone = ZoneId.of("Europe/Bratislava")
    private val today = LocalDate.of(2026, 12, 12)
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var clock: MutableClock
    private lateinit var repo: DrinkRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        clock = MutableClock(today.atTime(9, 30).atZone(zone).toInstant(), zone)
        repo = DrinkRepository(db.drinkEntryDao(), clock)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun addStoresOneEntryWithClockTime() = runBlocking {
        repo.add(500)
        val drinks = repo.observeFrom(today).first()
        assertEquals(1, drinks.size)
        assertEquals(500, drinks[0].amountMl)
        assertEquals(clock.millis(), drinks[0].createdAt)
        assertEquals(500, repo.totalFor(today))
    }

    @Test
    fun addRejectsOtherAmounts() = runBlocking {
        for (bad in listOf(0, 49, 1001, -250)) {
            try {
                repo.add(bad)
                fail("expected IllegalArgumentException for $bad")
            } catch (_: IllegalArgumentException) {
            }
        }
        assertEquals(0, repo.totalFor(today))
        for (good in listOf(50, 330, 1000)) repo.add(good)
        assertEquals(1380, repo.totalFor(today))
    }

    @Test
    fun undoRemovesNewestOfDay() = runBlocking {
        repo.add(250)
        clock.advanceMillis(60_000)
        repo.add(500)
        assertTrue(repo.undoLast(today))
        assertEquals(250, repo.totalFor(today))
        assertTrue(repo.undoLast(today))
        assertEquals(0, repo.totalFor(today))
        assertFalse(repo.undoLast(today))
    }

    @Test
    fun undoUsesCreatedAtNotInsertOrder() = runBlocking {
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 9, 0))
        repo.add(500)
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 8, 0))
        repo.add(250)
        assertTrue(repo.undoLast(today))
        val left = repo.observeFrom(today).first()
        assertEquals(1, left.size)
        assertEquals(250, left[0].amountMl)
        assertEquals(250, repo.totalFor(today))
    }

    @Test
    fun totalUsesClockZone() = runBlocking {
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 0, 0))
        repo.add(250)
        clock.setLocal(LocalDateTime.of(2026, 12, 11, 23, 59))
        repo.add(500)
        assertEquals(250, repo.totalFor(today))
        assertEquals(500, repo.totalFor(today.minusDays(1)))
    }

    @Test
    fun dayUpperBoundIsExclusive() = runBlocking {
        clock.setLocal(LocalDateTime.of(2026, 12, 13, 0, 0))
        repo.add(500)
        assertEquals(0, repo.totalFor(today))
        assertFalse(repo.undoLast(today))
        assertEquals(500, repo.totalFor(today.plusDays(1)))
    }

    @Test
    fun observeFromExcludesEarlierDays() = runBlocking {
        clock.setLocal(LocalDateTime.of(2026, 12, 11, 23, 59))
        repo.add(500)
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 0, 0))
        repo.add(250)
        val drinks = repo.observeFrom(today).first()
        assertEquals(listOf(250), drinks.map { it.amountMl })
    }

    @Test
    fun undoIgnoresOtherDays() = runBlocking {
        clock.setLocal(LocalDateTime.of(2026, 12, 11, 23, 59))
        repo.add(500)
        clock.setLocal(LocalDateTime.of(2026, 12, 12, 8, 0))
        assertFalse(repo.undoLast(today))
        assertEquals(500, repo.totalFor(today.minusDays(1)))
    }

    @Test
    fun undoTieBreaksById() = runBlocking {
        repo.add(250)
        repo.add(500)
        assertTrue(repo.undoLast(today))
        val left = repo.observeFrom(today).first()
        assertEquals(1, left.size)
        assertEquals(250, left[0].amountMl)
    }

    @Test
    fun dataSurvivesReopen() = runBlocking {
        val name = "reopen-test.db"
        context.deleteDatabase(name)
        var fileDb = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries().build()
        DrinkRepository(fileDb.drinkEntryDao(), clock).add(500)
        fileDb.close()
        fileDb = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries().build()
        try {
            assertEquals(500, DrinkRepository(fileDb.drinkEntryDao(), clock).totalFor(today))
        } finally {
            fileDb.close()
            context.deleteDatabase(name)
        }
    }
}
