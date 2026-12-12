package sk.vma.pitnyrezim.domain

object HistoryChart {
    /** G2: vrch grafu je väčšie z cieľa a najväčšieho súčtu dňa. */
    fun scaleMaxMl(days: List<DaySummary>, goalMl: Int): Int =
        maxOf(goalMl, days.maxOfOrNull { it.totalMl } ?: 0)

    /** G3: podiel hodnoty na vrchu grafu, vždy 0 až 1. */
    fun fraction(valueMl: Int, scaleMaxMl: Int): Float =
        if (scaleMaxMl <= 0) 0f else (valueMl.toFloat() / scaleMaxMl).coerceIn(0f, 1f)
}
