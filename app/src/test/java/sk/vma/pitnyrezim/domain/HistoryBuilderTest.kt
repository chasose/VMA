package sk.vma.pitnyrezim.domain

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryBuilderTest {
    private val zone = ZoneId.of("Europe/Bratislava")
    private val today = LocalDate.of(2026, 12, 12)

    private fun at(day: LocalDate, h: Int, m: Int = 0) =
        day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun sevenDaysNewestFirst() {
        val result = HistoryBuilder.lastSevenDays(emptyList(), today, zone, 2000)
        assertEquals(7, result.size)
        assertEquals(today, result.first().day)
        assertEquals(today.minusDays(6), result.last().day)
        assertEquals((0L..6L).map { today.minusDays(it) }, result.map { it.day })
    }

    @Test
    fun emptyDayIsZero() {
        val drinks = listOf(Drink(250, at(today, 8)))
        val result = HistoryBuilder.lastSevenDays(drinks, today, zone, 2000)
        assertEquals(250, result[0].totalMl)
        assertEquals(0, result[1].totalMl)
        assertEquals(0, result[6].totalMl)
        assertFalse(result[1].goalMet)
    }

    @Test
    fun dstChangeDayDrinkAt2330Counts() {
        val dstDay = LocalDate.of(2026, 10, 25)
        val drinks = listOf(Drink(250, at(dstDay, 23, 30)))
        val result = HistoryBuilder.lastSevenDays(drinks, dstDay.plusDays(1), zone, 2000)
        assertEquals(dstDay, result[1].day)
        assertEquals(250, result[1].totalMl)
        assertEquals(0, result[0].totalMl)
    }

    @Test
    fun ignoresDaysOutsideRange() {
        val drinks = listOf(
            Drink(500, at(today.minusDays(7), 12)),
            Drink(500, at(today.plusDays(1), 12)),
        )
        val result = HistoryBuilder.lastSevenDays(drinks, today, zone, 2000)
        assertTrue(result.all { it.totalMl == 0 })
    }

    @Test
    fun goalMetUsesCurrentGoal() {
        val drinks = listOf(
            Drink(500, at(today, 8)),
            Drink(500, at(today, 9)),
            Drink(500, at(today.minusDays(1), 9)),
            Drink(500, at(today.minusDays(1), 10)),
            Drink(500, at(today.minusDays(1), 11)),
            Drink(500, at(today.minusDays(1), 12)),
        )
        val goal2000 = HistoryBuilder.lastSevenDays(drinks, today, zone, 2000)
        assertFalse(goal2000[0].goalMet)
        assertTrue(goal2000[1].goalMet)
        assertEquals(2000, goal2000[1].totalMl)
        val goal1000 = HistoryBuilder.lastSevenDays(drinks, today, zone, 1000)
        assertTrue(goal1000[0].goalMet)
        assertTrue(goal1000[1].goalMet)
        assertFalse(goal1000[2].goalMet)
    }
}
