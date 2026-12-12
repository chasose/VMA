package sk.vma.pitnyrezim.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/**
 * Aktuálny dátum z hodín (V9). Vydá ho hneď pri začatí zberu a potom vždy, keď sa zmení dátum alebo
 * `clock.zone` (pri zmene pásma môže vydať rovnaký dátum znova). Kontroluje sa každých `tickMillis`,
 * ale iba kým má flow odberateľa.
 */
fun currentDateFlow(clock: Clock, tickMillis: Long = 60_000): Flow<LocalDate> = flow {
    var lastDay: LocalDate? = null
    var lastZone: ZoneId? = null
    while (true) {
        val zone = clock.zone
        val day = clock.instant().atZone(zone).toLocalDate()
        if (day != lastDay || zone != lastZone) {
            lastDay = day
            lastZone = zone
            emit(day)
        }
        delay(tickMillis)
    }
}
