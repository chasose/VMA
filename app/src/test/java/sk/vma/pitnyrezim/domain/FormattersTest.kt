package sk.vma.pitnyrezim.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    private val today = LocalDate.of(2026, 12, 12)

    @Test
    fun numberUsesPlainSpace() {
        assertEquals("1 250", Formatters.number(1250))
        assertEquals("0", Formatters.number(0))
        assertEquals("2 000", Formatters.number(2000))
        assertEquals("250", Formatters.number(250))
    }

    @Test
    fun mlUsesPlainSpace() {
        assertEquals("1 250 ml", Formatters.ml(1250))
        assertEquals("0 ml", Formatters.ml(0))
        assertEquals("750 ml", Formatters.ml(750))
    }

    @Test
    fun goalLine() {
        assertEquals("z 2 000 ml (37 %)", Formatters.goalLine(750, 2000))
        assertEquals("z 2 000 ml (0 %)", Formatters.goalLine(0, 2000))
        assertEquals("z 2 000 ml (50 %)", Formatters.goalLine(1000, 2000))
        assertEquals("z 2 000 ml (125 %)", Formatters.goalLine(2500, 2000))
    }

    @Test
    fun dayLabel() {
        assertEquals("Dnes", Formatters.dayLabel(today, today))
        assertEquals("Včera", Formatters.dayLabel(today.minusDays(1), today))
        assertEquals("Po 7. 12.", Formatters.dayLabel(LocalDate.of(2026, 12, 7), today))
        assertEquals("Po 4. 1.", Formatters.dayLabel(LocalDate.of(2027, 1, 4), today))
        assertEquals("Ut 8. 12.", Formatters.dayLabel(LocalDate.of(2026, 12, 8), today))
        assertEquals("St 9. 12.", Formatters.dayLabel(LocalDate.of(2026, 12, 9), today))
        assertEquals("Št 10. 12.", Formatters.dayLabel(LocalDate.of(2026, 12, 10), today))
        assertEquals("Pi 4. 12.", Formatters.dayLabel(LocalDate.of(2026, 12, 4), today))
        assertEquals("So 5. 12.", Formatters.dayLabel(LocalDate.of(2026, 12, 5), today))
        assertEquals("Ne 6. 12.", Formatters.dayLabel(LocalDate.of(2026, 12, 6), today))
    }

    @Test
    fun reminderText() {
        assertEquals("Dnes zatiaľ 500 z 2 000 ml.", Formatters.reminderText(500, 2000))
        assertEquals("Dnes zatiaľ 1 500 z 2 000 ml.", Formatters.reminderText(1500, 2000))
        assertEquals("Dnes zatiaľ 250 z 2 000 ml.", Formatters.reminderText(250, 2000))
    }

    @Test
    fun shortDayName() {
        assertEquals("Po", Formatters.shortDayName(LocalDate.of(2026, 12, 7)))
        assertEquals("Ut", Formatters.shortDayName(LocalDate.of(2026, 12, 8)))
        assertEquals("St", Formatters.shortDayName(LocalDate.of(2026, 12, 9)))
        assertEquals("Št", Formatters.shortDayName(LocalDate.of(2026, 12, 10)))
        assertEquals("Pi", Formatters.shortDayName(LocalDate.of(2026, 12, 4)))
        assertEquals("So", Formatters.shortDayName(LocalDate.of(2026, 12, 12)))
        assertEquals("Ne", Formatters.shortDayName(LocalDate.of(2026, 12, 6)))
    }

    @Test
    fun chartDescription() {
        assertEquals("Dnes: 750 ml", Formatters.chartDescription(today, today, 750, false))
        assertEquals("Ne 6. 12.: 2 000 ml, splnené", Formatters.chartDescription(LocalDate.of(2026, 12, 6), today, 2000, true))
        assertEquals("Včera: 0 ml", Formatters.chartDescription(today.minusDays(1), today, 0, false))
        assertEquals("Dnes: 1 500 ml, splnené", Formatters.chartDescription(today, today, 1500, true))
    }
}
