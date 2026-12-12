package sk.vma.pitnyrezim.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryChartTest {
    private val start = LocalDate.of(2026, 12, 6)

    private fun week(maxMl: Int) = (0..6).map { i ->
        DaySummary(start.plusDays(i.toLong()), if (i == 3) maxMl else 0, false)
    }

    @Test
    fun scaleMaxMl() {
        assertEquals(2000, HistoryChart.scaleMaxMl(week(1500), 2000))
        assertEquals(3000, HistoryChart.scaleMaxMl(week(3000), 2000))
        assertEquals(2000, HistoryChart.scaleMaxMl(week(2000), 2000))
        assertEquals(1000, HistoryChart.scaleMaxMl(week(0), 1000))
    }

    @Test
    fun fraction() {
        assertEquals(0.75f, HistoryChart.fraction(1500, 2000), 0.001f)
        assertEquals(0f, HistoryChart.fraction(0, 2000), 0.001f)
        assertEquals(1f, HistoryChart.fraction(3000, 3000), 0.001f)
        assertEquals(0.667f, HistoryChart.fraction(2000, 3000), 0.001f)
        assertEquals(1f, HistoryChart.fraction(2000, 2000), 0.001f)
    }
}
