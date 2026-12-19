package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySiteDao {
    @Query("SELECT * FROM study_sites ORDER BY isPinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<StudySiteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(site: StudySiteEntity): Long

    @Update
    suspend fun update(site: StudySiteEntity)

    @Delete
    suspend fun delete(site: StudySiteEntity)

    @Query("UPDATE study_sites SET lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun updateLastOpened(id: Long, timestamp: Long)

    @Query("UPDATE study_sites SET isPinned = :pinned, updatedAt = :timestamp WHERE id = :id")
    suspend fun updatePinned(id: Long, pinned: Boolean, timestamp: Long)
}
