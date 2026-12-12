package sk.vma.pitnyrezim.domain

import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderScheduleTest {
    private fun dt(d: Int, h: Int, m: Int) = LocalDateTime.of(2026, 12, d, h, m)

    @Test
    fun slots() {
        assertEquals(
            listOf(10, 12, 14, 16, 18, 20).map { LocalTime.of(it, 0) },
            ReminderSchedule.SLOTS,
        )
    }

    @Test
    fun nextSlotAfter() {
        assertEquals(dt(12, 10, 0), ReminderSchedule.nextSlotAfter(dt(12, 9, 30)))
        assertEquals(dt(12, 12, 0), ReminderSchedule.nextSlotAfter(dt(12, 10, 0)))
        assertEquals(dt(13, 10, 0), ReminderSchedule.nextSlotAfter(dt(12, 20, 0)))
        assertEquals(dt(12, 10, 0), ReminderSchedule.nextSlotAfter(dt(12, 0, 30)))
    }

    @Test
    fun nextSlotAfterEdges() {
        assertEquals(dt(12, 20, 0), ReminderSchedule.nextSlotAfter(dt(12, 19, 59)))
        assertEquals(dt(13, 10, 0), ReminderSchedule.nextSlotAfter(dt(12, 23, 59)))
        assertEquals(LocalDateTime.of(2027, 1, 1, 10, 0), ReminderSchedule.nextSlotAfter(LocalDateTime.of(2026, 12, 31, 21, 0)))
    }

    @Test
    fun shouldNotify() {
        assertTrue(ReminderSchedule.shouldNotify(true, 500, 2000))
        assertFalse(ReminderSchedule.shouldNotify(true, 2000, 2000))
        assertFalse(ReminderSchedule.shouldNotify(true, 2500, 2000))
        assertFalse(ReminderSchedule.shouldNotify(false, 500, 2000))
    }

    @Test
    fun isOnTime() {
        assertFalse(ReminderSchedule.isOnTime(dt(12, 9, 59)))
        assertTrue(ReminderSchedule.isOnTime(dt(12, 10, 0)))
        assertTrue(ReminderSchedule.isOnTime(dt(12, 11, 0)))
        assertFalse(ReminderSchedule.isOnTime(dt(12, 11, 1)))
        assertTrue(ReminderSchedule.isOnTime(dt(12, 20, 59)))
        assertFalse(ReminderSchedule.isOnTime(dt(12, 0, 40)))
    }
}
