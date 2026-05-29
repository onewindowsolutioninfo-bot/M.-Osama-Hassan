package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val dueDate: Long, // timestamp
    val category: String, // e.g., "Work", "Personal", "Health", "Learn"
    val priority: String, // e.g., "High", "Medium", "Low"
    val repeatOption: String, // e.g., "Once", "Daily", "Weekly"
    val status: String, // "Done", "In Progress", "Missed"
    val exactReminderEnabled: Boolean = false,
    val isSynced: Boolean = false // Track Firebase Firestore synchronization
) : Serializable

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val frequency: String, // e.g., "Daily", "Weekly"
    val targetDays: Int = 1,
    val completedDays: Int = 0,
    val currentStreak: Int = 0,
    val lastCompletedDate: String = "", // e.g., "2026-05-29"
    val idRemote: String = ""
) : Serializable

@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val timestamp: Long,
    val durationMinutes: Int,
    val isCompleted: Boolean = true
) : Serializable

@Entity(tableName = "user_stats")
data class UserStats(
    @PrimaryKey val id: Int = 1, // Single row for player stats
    val xp: Int = 0,
    val level: Int = 1,
    val waterIntakeMl: Int = 0,
    val sleepDurationHours: Float = 0f,
    val consecutiveDaysActive: Int = 1,
    val lastActiveDate: String = ""
) : Serializable
