package sk.vma.pitnyrezim.domain

import java.time.LocalDateTime
import java.time.LocalTime

object ReminderSchedule {
    val SLOTS: List<LocalTime> = listOf(10, 12, 14, 16, 18, 20).map { LocalTime.of(it, 0) }

    fun nextSlotAfter(now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate()
        SLOTS.forEach { slot ->
            val candidate = today.atTime(slot)
            if (candidate.isAfter(now)) return candidate
        }
        return today.plusDays(1).atTime(SLOTS.first())
    }

    fun shouldNotify(enabled: Boolean, todayTotalMl: Int, goalMl: Int): Boolean =
        enabled && todayTotalMl < goalMl
}
