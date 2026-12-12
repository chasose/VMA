package sk.vma.pitnyrezim.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "drink_entry", indices = [Index("createdAt")])
data class DrinkEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMl: Int,
    val createdAt: Long,
)
