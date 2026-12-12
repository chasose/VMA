package sk.vma.pitnyrezim.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import sk.vma.pitnyrezim.domain.Drink
import sk.vma.pitnyrezim.domain.HydrationRules
import java.time.Clock
import java.time.LocalDate

class DrinkRepository(private val dao: DrinkEntryDao, private val clock: Clock) {
    fun observeFrom(fromDay: LocalDate): Flow<List<Drink>> =
        dao.observeFrom(HydrationRules.dayStartMillis(fromDay, clock.zone))
            .map { entries -> entries.map { Drink(it.amountMl, it.createdAt) } }

    suspend fun add(amountMl: Int) {
        require(HydrationRules.isValidAmount(amountMl)) { "Neplatné množstvo: $amountMl" }
        dao.insert(DrinkEntry(amountMl = amountMl, createdAt = clock.millis()))
    }

    suspend fun undoLast(day: LocalDate): Boolean {
        val latest = dao.latestBetween(
            HydrationRules.dayStartMillis(day, clock.zone),
            HydrationRules.dayStartMillis(day.plusDays(1), clock.zone),
        ) ?: return false
        dao.delete(latest)
        return true
    }

    suspend fun totalFor(day: LocalDate): Int = dao.sumBetween(
        HydrationRules.dayStartMillis(day, clock.zone),
        HydrationRules.dayStartMillis(day.plusDays(1), clock.zone),
    )
}
