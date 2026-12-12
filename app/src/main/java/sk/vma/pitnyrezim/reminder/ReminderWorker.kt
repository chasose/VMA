package sk.vma.pitnyrezim.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import sk.vma.pitnyrezim.PitnyRezimApp
import sk.vma.pitnyrezim.domain.ReminderSchedule
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as PitnyRezimApp).container
        val enabled = container.settingsRepository.remindersEnabled.first()
        if (!enabled) return Result.success()

        // P11: chyba pri kontrole alebo zobrazení nesmie zastaviť reťazec pripomienok
        try {
            val now = LocalDateTime.now(container.clock)
            val total = container.drinkRepository.totalFor(LocalDate.now(container.clock))
            val goal = container.settingsRepository.dailyGoalMl.first()
            if (ReminderSchedule.shouldNotify(enabled, total, goal) && ReminderSchedule.isOnTime(now)) {
                container.notifier.show(total, goal)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // pokračuje sa plánovaním ďalšieho času
        }
        // P4: ďalšia sa plánuje iba vtedy, ak v reťazci nečaká iná úloha; APPEND_OR_REPLACE, aby úloha nezrušila samu seba
        val pending = WorkManager.getInstance(applicationContext)
            .getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get()
            .any { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.BLOCKED }
        if (!pending) {
            container.reminderScheduler.scheduleNext(ExistingWorkPolicy.APPEND_OR_REPLACE)
        }
        return Result.success()
    }
}
