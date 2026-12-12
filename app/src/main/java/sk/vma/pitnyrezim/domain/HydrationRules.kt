package sk.vma.pitnyrezim.domain

import java.time.LocalDate
import java.time.ZoneId

object HydrationRules {
    const val DEFAULT_GOAL_ML = 2000
    const val MIN_GOAL_ML = 1000
    const val MAX_GOAL_ML = 4000
    const val GOAL_STEP_ML = 250
    val AMOUNTS_ML: List<Int> = listOf(250, 500)
    const val MIN_AMOUNT_ML = 50
    const val MAX_AMOUNT_ML = 1000

    fun isValidAmount(amountMl: Int): Boolean = amountMl in MIN_AMOUNT_ML..MAX_AMOUNT_ML

    fun parseCustomAmount(text: String): Int? {
        val compact = text.filterNot { it.isWhitespace() }
        if (compact.isEmpty() || !compact.all { it in '0'..'9' }) return null
        val value = compact.toIntOrNull() ?: return null
        return if (isValidAmount(value)) value else null
    }

    fun dayStartMillis(day: LocalDate, zone: ZoneId): Long =
        day.atStartOfDay(zone).toInstant().toEpochMilli()

    fun totalFor(drinks: List<Drink>, day: LocalDate, zone: ZoneId): Int {
        val from = dayStartMillis(day, zone)
        val to = dayStartMillis(day.plusDays(1), zone)
        return drinks.filter { it.createdAt in from until to }.sumOf { it.amountMl }
    }

    fun percent(totalMl: Int, goalMl: Int): Int = (totalMl.toLong() * 100 / goalMl).toInt()

    fun progress(totalMl: Int, goalMl: Int): Float = minOf(1f, totalMl.toFloat() / goalMl)

    fun goalJustReached(beforeMl: Int, afterMl: Int, goalMl: Int): Boolean =
        beforeMl < goalMl && afterMl >= goalMl

    fun isValidGoal(goalMl: Int): Boolean =
        goalMl in MIN_GOAL_ML..MAX_GOAL_ML && goalMl % GOAL_STEP_ML == 0

    fun stepGoal(goalMl: Int, steps: Int): Int =
        (goalMl + steps * GOAL_STEP_ML).coerceIn(MIN_GOAL_ML, MAX_GOAL_ML)
}
