package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.Task
import com.example.data.model.UserStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.text.SimpleDateFormat
import java.util.*

class AppRepository(private val db: AppDatabase) {

    // --- Task Dao Calls ---
    val allTasks: Flow<List<Task>> = db.taskDao().getAllTasksFlow()

    suspend fun getTaskById(id: Long): Task? = db.taskDao().getTaskById(id)

    suspend fun insertTask(task: Task): Long = db.taskDao().insertTask(task)

    suspend fun updateTask(task: Task) = db.taskDao().updateTask(task)

    suspend fun deleteTask(task: Task) = db.taskDao().deleteTask(task)


    // --- Habit Dao Calls ---
    val allHabits: Flow<List<Habit>> = db.habitDao().getAllHabitsFlow()

    suspend fun getHabitById(id: Long): Habit? = db.habitDao().getHabitById(id)

    suspend fun insertHabit(habit: Habit): Long = db.habitDao().insertHabit(habit)

    suspend fun updateHabit(habit: Habit) = db.habitDao().updateHabit(habit)

    suspend fun deleteHabit(habit: Habit) = db.habitDao().deleteHabit(habit)


    // --- Focus Dao Calls ---
    val focusSessions: Flow<List<FocusSession>> = db.focusDao().getAllSessionsFlow()

    suspend fun insertFocusSession(session: FocusSession): Long = db.focusDao().insertSession(session)


    // --- User Stats Dao Calls ---
    val userStats: Flow<UserStats?> = db.userStatsDao().getUserStatsFlow()

    suspend fun getOrInitializeStats(): UserStats {
        val existing = db.userStatsDao().getUserStatsDirect()
        if (existing != null) return existing
        
        val simpleFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = simpleFormat.format(Date())
        val newStats = UserStats(
            id = 1,
            xp = 0,
            level = 1,
            waterIntakeMl = 0,
            sleepDurationHours = 0f,
            consecutiveDaysActive = 1,
            lastActiveDate = today
        )
        db.userStatsDao().insertOrUpdateStats(newStats)
        return newStats
    }

    suspend fun updateStats(stats: UserStats) {
        db.userStatsDao().insertOrUpdateStats(stats)
    }

    suspend fun addXp(amount: Int): Int {
        val current = getOrInitializeStats()
        var newXp = current.xp + amount
        var newLevel = current.level
        
        // Gamified check: level up is every 100 XP
        while (newXp >= 100) {
            newXp -= 100
            newLevel++
        }
        
        val updated = current.copy(xp = newXp, level = newLevel)
        updateStats(updated)
        return newLevel // Returns level in case a level-up animation is triggered
    }

    suspend fun addWater(ml: Int) {
        val current = getOrInitializeStats()
        val updated = current.copy(waterIntakeMl = (current.waterIntakeMl + ml).coerceAtLeast(0))
        updateStats(updated)
    }

    suspend fun setSleep(hours: Float) {
        val current = getOrInitializeStats()
        val updated = current.copy(sleepDurationHours = hours)
        updateStats(updated)
    }

    // Task & Habit Completion Rewards
    suspend fun rewardTaskCompleted() {
        addXp(30) // Complete normal tasks gets 30 XP
    }

    suspend fun rewardHabitCompleted() {
        addXp(15) // Habits gets 15 XP
    }
}
