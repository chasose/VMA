package sk.vma.pitnyrezim.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [DrinkEntry::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun drinkEntryDao(): DrinkEntryDao
}
