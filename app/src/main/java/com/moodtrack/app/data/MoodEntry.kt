package com.moodtrack.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "mood_entries")
data class MoodEntry(
    @PrimaryKey
    val id: Long = System.currentTimeMillis(),
    val date: String,
    val score: Int, // 1 to 10
    val place: String = "",
    val people: String = "",
    val activity: String = "",
    val note: String = ""
)

@Serializable
data class CustomMoodItem(
    val score: Int,
    val emoji: String,
    val label: String
)

@Serializable
data class CustomTagItem(
    val id: String,
    val label: String,
    val icon: String = "fa-star"
)

@Serializable
data class MoodBackupPayload(
    val version: String = "",
    val exportDate: String = "",
    val entries: List<MoodEntry> = emptyList(),
    val moods: List<CustomMoodItem> = emptyList(),
    val places: List<CustomTagItem> = emptyList(),
    val people: List<CustomTagItem> = emptyList(),
    val activities: List<CustomTagItem> = emptyList(),
    val reminderTimes: List<String> = emptyList()
)
