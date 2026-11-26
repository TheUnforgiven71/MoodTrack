package com.moodtrack.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodDao {
    @Query("SELECT * FROM mood_entries ORDER BY date DESC")
    fun getAllEntries(): Flow<List<MoodEntry>>

    @Query("SELECT * FROM mood_entries ORDER BY date DESC")
    suspend fun getAllEntriesOnce(): List<MoodEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: MoodEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<MoodEntry>)

    @Delete
    suspend fun deleteEntry(entry: MoodEntry)

    @Query("DELETE FROM mood_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM mood_entries")
    suspend fun getTotalEntriesCount(): Int

    @Query("UPDATE mood_entries SET activity = :newActivity WHERE LOWER(TRIM(activity)) IN ('tâches ménagères', 'taches menageres', 'chores')")
    suspend fun migrateLegacyChoresActivity(newActivity: String)

    @Query("SELECT date FROM mood_entries ORDER BY date DESC")
    suspend fun getAllEntryDatesDesc(): List<String>

    @Query("DELETE FROM mood_entries")
    suspend fun clearAll()
}
