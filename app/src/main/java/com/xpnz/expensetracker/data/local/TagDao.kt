package com.xpnz.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_tags")
data class SavedTagEntity(
    @PrimaryKey val name: String,
    val remoteId: String? = null,
)

@Dao
interface TagDao {
    @Query("SELECT name FROM saved_tags ORDER BY name ASC")
    fun observeAll(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: SavedTagEntity)

    @Query("SELECT * FROM saved_tags")
    suspend fun getAll(): List<SavedTagEntity>
}
