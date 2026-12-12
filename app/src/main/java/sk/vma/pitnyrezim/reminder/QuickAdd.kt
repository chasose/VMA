package sk.vma.pitnyrezim.reminder

import sk.vma.pitnyrezim.data.DrinkRepository

/** P13: pridá 250 ml s časom z hodín a potom zruší pripomienku. Nevibruje. */
class QuickAdd(private val drinks: DrinkRepository, private val notifier: ReminderNotifier) {
    suspend fun addFromReminder() {
        drinks.add(QUICK_ADD_ML)
        notifier.cancel()
    }

    private companion object {
        const val QUICK_ADD_ML = 250
    }
}
