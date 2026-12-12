package sk.vma.pitnyrezim.domain

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HydrationRulesTest {
    private val zone = ZoneId.of("Europe/Bratislava")
    private val today = LocalDate.of(2026, 12, 12)

    private fun millis(day: LocalDate, h: Int, m: Int) =
        day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun dayBoundary() {
        val drinks = listOf(
            Drink(250, millis(today.minusDays(1), 23, 59)),
            Drink(500, millis(today, 0, 0)),
        )
        assertEquals(500, HydrationRules.totalFor(drinks, today, zone))
        assertEquals(250, HydrationRules.totalFor(drinks, today.minusDays(1), zone))
        assertEquals(millis(today, 0, 0), HydrationRules.dayStartMillis(today, zone))
    }

    @Test
    fun dayBoundaryOnDstChangeDay() {
        val dstDay = LocalDate.of(2026, 10, 25)
        val drinks = listOf(
            Drink(250, millis(dstDay, 23, 30)),
            Drink(500, millis(dstDay.plusDays(1), 0, 0)),
        )
        assertEquals(25L * 3600 * 1000, HydrationRules.dayStartMillis(dstDay.plusDays(1), zone) - HydrationRules.dayStartMillis(dstDay, zone))
        assertEquals(250, HydrationRules.totalFor(drinks, dstDay, zone))
        assertEquals(500, HydrationRules.totalFor(drinks, dstDay.plusDays(1), zone))
    }

    @Test
    fun totalSumsOnlyThatDay() {
        val drinks = listOf(
            Drink(250, millis(today, 8, 0)),
            Drink(500, millis(today, 9, 0)),
            Drink(500, millis(today.plusDays(1), 0, 0)),
        )
        assertEquals(750, HydrationRules.totalFor(drinks, today, zone))
        assertEquals(0, HydrationRules.totalFor(emptyList(), today, zone))
    }

    @Test
    fun percentRoundsDown() {
        assertEquals(37, HydrationRules.percent(750, 2000))
        assertEquals(0, HydrationRules.percent(0, 2000))
        assertEquals(50, HydrationRules.percent(1000, 2000))
    }

    @Test
    fun percentOver100AndProgressCapped() {
        assertEquals(125, HydrationRules.percent(2500, 2000))
        assertEquals(1.0f, HydrationRules.progress(2500, 2000), 0.0001f)
        assertEquals(0.5f, HydrationRules.progress(1000, 2000), 0.0001f)
        assertEquals(0.0f, HydrationRules.progress(0, 2000), 0.0001f)
    }

    @Test
    fun goalJustReached() {
        assertTrue(HydrationRules.goalJustReached(1750, 2000, 2000))
        assertTrue(HydrationRules.goalJustReached(1500, 2500, 2000))
        assertFalse(HydrationRules.goalJustReached(2000, 2250, 2000))
        assertFalse(HydrationRules.goalJustReached(1000, 1250, 2000))
    }

    @Test
    fun goalMetWhenTotalAtLeastGoal() {
        assertFalse(HydrationRules.goalJustReached(1500, 1750, 2000))
        assertTrue(HydrationRules.goalJustReached(1999, 2000, 2000))
    }

    @Test
    fun validGoals() {
        assertEquals(2000, HydrationRules.DEFAULT_GOAL_ML)
        assertTrue(HydrationRules.isValidGoal(1000))
        assertTrue(HydrationRules.isValidGoal(2000))
        assertTrue(HydrationRules.isValidGoal(4000))
        assertFalse(HydrationRules.isValidGoal(750))
        assertFalse(HydrationRules.isValidGoal(900))
        assertFalse(HydrationRules.isValidGoal(1100))
        assertFalse(HydrationRules.isValidGoal(4250))
        assertEquals(listOf(250, 500), HydrationRules.AMOUNTS_ML)
    }

    @Test
    fun stepGoalClamps() {
        assertEquals(2250, HydrationRules.stepGoal(2000, 1))
        assertEquals(1750, HydrationRules.stepGoal(2000, -1))
        assertEquals(1000, HydrationRules.stepGoal(1000, -1))
        assertEquals(4000, HydrationRules.stepGoal(4000, 1))
        assertEquals(4000, HydrationRules.stepGoal(3750, 3))
    }

    @Test
    fun isValidAmount() {
        assertTrue(HydrationRules.isValidAmount(50))
        assertTrue(HydrationRules.isValidAmount(330))
        assertTrue(HydrationRules.isValidAmount(1000))
        assertFalse(HydrationRules.isValidAmount(0))
        assertFalse(HydrationRules.isValidAmount(49))
        assertFalse(HydrationRules.isValidAmount(1001))
        assertFalse(HydrationRules.isValidAmount(-250))
        assertEquals(50, HydrationRules.MIN_AMOUNT_ML)
        assertEquals(1000, HydrationRules.MAX_AMOUNT_ML)
    }

    @Test
    fun parseCustomAmount() {
        assertEquals(330, HydrationRules.parseCustomAmount("330"))
        assertEquals(50, HydrationRules.parseCustomAmount(" 50 "))
        assertEquals(330, HydrationRules.parseCustomAmount("0330"))
        assertEquals(1000, HydrationRules.parseCustomAmount("1 000"))
        assertEquals(null, HydrationRules.parseCustomAmount(""))
        assertEquals(null, HydrationRules.parseCustomAmount("49"))
        assertEquals(null, HydrationRules.parseCustomAmount("1001"))
        assertEquals(null, HydrationRules.parseCustomAmount("abc"))
        assertEquals(null, HydrationRules.parseCustomAmount("3,5"))
        assertEquals(null, HydrationRules.parseCustomAmount("-100"))
        assertEquals(null, HydrationRules.parseCustomAmount("99999999999"))
        assertEquals(null, HydrationRules.parseCustomAmount("٣٣٠"))
    }
}
