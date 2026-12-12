package sk.vma.pitnyrezim.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DrinkEntryDao {
    @Insert
    suspend fun insert(entry: DrinkEntry): Long

    @Query("SELECT * FROM drink_entry WHERE createdAt >= :fromMs ORDER BY createdAt DESC, id DESC")
    fun observeFrom(fromMs: Long): Flow<List<DrinkEntry>>

    @Query("SELECT * FROM drink_entry WHERE createdAt >= :fromMs AND createdAt < :toMs ORDER BY createdAt DESC, id DESC LIMIT 1")
    suspend fun latestBetween(fromMs: Long, toMs: Long): DrinkEntry?

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM drink_entry WHERE createdAt >= :fromMs AND createdAt < :toMs")
    suspend fun sumBetween(fromMs: Long, toMs: Long): Int

    @Delete
    suspend fun delete(entry: DrinkEntry)
}
