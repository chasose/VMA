package sk.vma.pitnyrezim.domain

import java.time.LocalDate
import java.time.ZoneId

data class DaySummary(val day: LocalDate, val totalMl: Int, val goalMet: Boolean)

object HistoryBuilder {
    fun lastSevenDays(drinks: List<Drink>, today: LocalDate, zone: ZoneId, goalMl: Int): List<DaySummary> =
        (0L..6L).map { back ->
            val day = today.minusDays(back)
            val total = HydrationRules.totalFor(drinks, day, zone)
            DaySummary(day, total, total >= goalMl)
        }
}
