package sk.vma.pitnyrezim.reminder

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import sk.vma.pitnyrezim.domain.ReminderSchedule

class ReminderScheduler(private val workManager: WorkManager, private val clock: Clock) {
    /** P2, P3, P4: jednorazová úloha na najbližší čas pripomienky. */
    fun scheduleNext(policy: ExistingWorkPolicy) {
        val now = ZonedDateTime.now(clock)
        val next = ReminderSchedule.nextSlotAfter(now.toLocalDateTime()).atZone(clock.zone)
        val delayMs = Duration.between(now, next).toMillis().coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniqueWork(WORK_NAME, policy, request)
    }

    fun cancel() {
        workManager.cancelUniqueWork(WORK_NAME)
    }

    companion object {
        const val WORK_NAME = "reminder"
    }
}
