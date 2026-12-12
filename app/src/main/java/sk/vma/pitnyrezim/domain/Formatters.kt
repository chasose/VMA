package sk.vma.pitnyrezim.domain

import java.time.DayOfWeek
import java.time.LocalDate

object Formatters {
    fun number(value: Int): String {
        val digits = Math.abs(value.toLong()).toString()
        val grouped = digits.reversed().chunked(3).joinToString(" ").reversed()
        return if (value < 0) "-$grouped" else grouped
    }

    fun ml(value: Int): String = "${number(value)} ml"

    fun goalLine(totalMl: Int, goalMl: Int): String =
        "z ${ml(goalMl)} (${HydrationRules.percent(totalMl, goalMl)} %)"

    fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
        today -> "Dnes"
        today.minusDays(1) -> "Včera"
        else -> "${shortDay(day.dayOfWeek)} ${day.dayOfMonth}. ${day.monthValue}."
    }

    fun reminderText(totalMl: Int, goalMl: Int): String =
        "Dnes zatiaľ ${number(totalMl)} z ${ml(goalMl)}."

    fun shortDayName(day: LocalDate): String = shortDay(day.dayOfWeek)

    fun chartDescription(day: LocalDate, today: LocalDate, totalMl: Int, goalMet: Boolean): String =
        "${dayLabel(day, today)}: ${ml(totalMl)}" + if (goalMet) ", splnené" else ""

    private fun shortDay(d: DayOfWeek): String = when (d) {
        DayOfWeek.MONDAY -> "Po"
        DayOfWeek.TUESDAY -> "Ut"
        DayOfWeek.WEDNESDAY -> "St"
        DayOfWeek.THURSDAY -> "Št"
        DayOfWeek.FRIDAY -> "Pi"
        DayOfWeek.SATURDAY -> "So"
        DayOfWeek.SUNDAY -> "Ne"
    }
}
