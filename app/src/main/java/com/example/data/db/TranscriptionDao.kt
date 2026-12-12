package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptionDao {
    @Query("SELECT * FROM transcriptions ORDER BY timestamp DESC")
    fun getAllTranscriptions(): Flow<List<TranscriptionEntity>>

    @Query("SELECT * FROM transcriptions ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentTranscriptions(limit: Int = 50): Flow<List<TranscriptionEntity>>

    @Query("SELECT * FROM transcriptions WHERE text LIKE '%' || :query || '%' OR engineName LIKE '%' || :query || '%' OR language LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchTranscriptions(query: String): Flow<List<TranscriptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TranscriptionEntity): Long

    @Update
    suspend fun update(item: TranscriptionEntity)

    @Delete
    suspend fun delete(item: TranscriptionEntity)

    @Query("DELETE FROM transcriptions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transcriptions")
    suspend fun clearAll()
}
