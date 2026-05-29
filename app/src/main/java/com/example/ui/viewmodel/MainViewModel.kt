package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.speech.RecognizerIntent
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiManager
import com.example.data.auth.AuthManager
import com.example.data.auth.UserProfile
import com.example.data.local.AppDatabase
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.Task
import com.example.data.model.UserStats
import com.example.data.repository.AppRepository
import com.example.notification.AlarmScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = AppRepository(db)

    // --- Authentication State ---
    private val _userState = MutableStateFlow<UserProfile?>(null)
    val userState: StateFlow<UserProfile?> = _userState.asStateFlow()

    private val _isLoginLoading = MutableStateFlow(false)
    val isLoginLoading: StateFlow<Boolean> = _isLoginLoading.asStateFlow()

    // --- Task & Habit Data Streams ---
    val allTasks: StateFlow<List<Task>> = repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHabits: StateFlow<List<Habit>> = repository.allHabits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusSessions: StateFlow<List<FocusSession>> = repository.focusSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userStats: StateFlow<UserStats?> = repository.userStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Filter States ---
    val selectedCategoryFilter = MutableStateFlow("All")
    val selectedPriorityFilter = MutableStateFlow("All")
    val selectedCalendarDate = MutableStateFlow<Long>(System.currentTimeMillis())

    // --- AI Intelligence State ---
    private val _aiTipsState = MutableStateFlow("• Load stats to receive personalized AI recommendations.\n• Build the direct connection using your secure AI Studio environment.")
    val aiTipsState: StateFlow<String> = _aiTipsState.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

    // --- Pomodoro State Engine ---
    private val _pomodoroSecondsRemaining = MutableStateFlow(25 * 60)
    val pomodoroSecondsRemaining: StateFlow<Int> = _pomodoroSecondsRemaining.asStateFlow()

    private val _pomodoroState = MutableStateFlow("IDLE") // IDLE, ACTIVE, PAUSED, BREAK
    val pomodoroState: StateFlow<String> = _pomodoroState.asStateFlow()

    private var pomodoroJob: Job? = null

    // --- UI Configurations ---
    val darkThemeEnabled = MutableStateFlow(true)
    val appLanguage = MutableStateFlow("en") // en, es, bn, ar

    init {
        // Attempt to load existing user authenticated session
        _userState.value = AuthManager.getSessionUser(application)
        
        // Setup initial user stats
        viewModelScope.launch {
            repository.getOrInitializeStats()
        }
    }

    // --- Authentication Methods ---
    fun registerOrLogin(name: String, email: String) {
        _isLoginLoading.value = true
        viewModelScope.launch {
            delay(1000) // Beautiful simulated network response ripple
            AuthManager.performEmailAuth(getApplication(), email, name) {
                _userState.value = AuthManager.getSessionUser(getApplication())
                _isLoginLoading.value = false
            }
        }
    }

    fun logout() {
        AuthManager.logout(getApplication())
        _userState.value = null
    }

    // --- Task Management Methods ---
    fun addTask(title: String, desc: String, dueDate: Long, category: String, priority: String, repeat: String, isExactReminder: Boolean) {
        viewModelScope.launch {
            val task = Task(
                title = title,
                description = desc,
                dueDate = dueDate,
                category = category,
                priority = priority,
                repeatOption = repeat,
                status = "In Progress",
                exactReminderEnabled = isExactReminder
            )
            val insertedId = repository.insertTask(task)
            
            // If smart exact reminder alarm is requested, schedule it
            if (isExactReminder) {
                AlarmScheduler.scheduleReminder(
                    getApplication(),
                    insertedId,
                    "Daily Target: $title",
                    "High priority task under $category due now! Tap to open.",
                    dueDate
                )
            }
            
            // Build AI suggestions again with modified tasks list
            generateAiProductivityTips()
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task)
            
            // Adjust exact alarm scheduler conditions
            if (task.exactReminderEnabled && task.status != "Done") {
                AlarmScheduler.scheduleReminder(
                    getApplication(),
                    task.id,
                    "Daily Target: ${task.title}",
                    "Your pending task is due. Start right away!",
                    task.dueDate
                )
            } else {
                AlarmScheduler.cancelReminder(getApplication(), task.id)
            }

            // Reward gamified completion logic if done
            if (task.status == "Done") {
                repository.rewardTaskCompleted()
            }
            generateAiProductivityTips()
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
            AlarmScheduler.cancelReminder(getApplication(), task.id)
            generateAiProductivityTips()
        }
    }

    // --- Habit Management Methods ---
    fun addHabit(name: String, category: String, frequency: String) {
        viewModelScope.launch {
            val habit = Habit(
                name = name,
                category = category,
                frequency = frequency,
                targetDays = if (frequency == "Daily") 7 else 4,
                completedDays = 0,
                currentStreak = 0
            )
            repository.insertHabit(habit)
            generateAiProductivityTips()
        }
    }

    fun completeHabitToday(habit: Habit) {
        viewModelScope.launch {
            val simpleFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val todayStr = simpleFormat.format(Date())

            if (habit.lastCompletedDate == todayStr) {
                // Already completed today, skip to avoid double counting
                return@launch
            }

            val newStreak = habit.currentStreak + 1
            val newCompleted = habit.completedDays + 1
            val updated = habit.copy(
                completedDays = newCompleted,
                currentStreak = newStreak,
                lastCompletedDate = todayStr
            )
            repository.updateHabit(updated)
            repository.rewardHabitCompleted()
            generateAiProductivityTips()
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
            generateAiProductivityTips()
        }
    }

    // --- Active Metrics Upgrades ---
    fun drinkWater(ml: Int = 250) {
        viewModelScope.launch {
            repository.addWater(ml)
            repository.addXp(5) // Dynamic 5 XP bonus for staying hydrated!
        }
    }

    fun logSleep(hours: Float) {
        viewModelScope.launch {
            repository.setSleep(hours)
            repository.addXp(10) // Custom 10 XP bonus for healthy sleep logging
        }
    }

    // --- Pomodoro Focus Timer State Controllers ---
    fun startPomodoro() {
        if (_pomodoroState.value == "ACTIVE") return
        
        _pomodoroState.value = "ACTIVE"
        pomodoroJob = viewModelScope.launch {
            while (_pomodoroSecondsRemaining.value > 0 && _pomodoroState.value == "ACTIVE") {
                delay(1000)
                _pomodoroSecondsRemaining.value--
            }
            if (_pomodoroSecondsRemaining.value == 0) {
                onPomodoroFinished()
            }
        }
    }

    fun pausePomodoro() {
        _pomodoroState.value = "PAUSED"
        pomodoroJob?.cancel()
    }

    fun resetPomodoro() {
        pausePomodoro()
        _pomodoroSecondsRemaining.value = 25 * 60
        _pomodoroState.value = "IDLE"
    }

    private fun onPomodoroFinished() {
        viewModelScope.launch {
            _pomodoroState.value = "BREAK"
            _pomodoroSecondsRemaining.value = 5 * 60 // 5-minute restorative cycle
            
            // Record focus minutes into session database
            val session = FocusSession(
                title = "Pomodoro Sprint",
                timestamp = System.currentTimeMillis(),
                durationMinutes = 25,
                isCompleted = true
            )
            repository.insertFocusSession(session)
            repository.addXp(40) // Giant +40 XP reinforcement for 25-min focus sessions!
        }
    }

    // --- AI Suggestion Generator Connector ---
    fun generateAiProductivityTips() {
        _isAiLoading.value = true
        viewModelScope.launch {
            val tips = GeminiManager.getAiProductivityTips(
                allTasks.value,
                allHabits.value,
                userStats.value?.level ?: 1
            )
            _aiTipsState.value = tips
            _isAiLoading.value = false
        }
    }

    // --- Voice Input Parsing Simulation ---
    fun parseVoiceCommand(text: String) {
        // e.g., "Task read books today priority high" -> Parse task and add instantly
        val lowercase = text.lowercase()
        if (lowercase.startsWith("task ") || lowercase.startsWith("add ")) {
            val titlePart = text.substringAfter("task ").substringAfter("add ")
            addTask(
                title = titlePart.capitalize(),
                desc = "Created via custom voice dictation",
                dueDate = System.currentTimeMillis() + 86400000,
                category = "Personal",
                priority = "High",
                repeat = "Once",
                isExactReminder = false
            )
        } else if (lowercase.startsWith("water")) {
            drinkWater(250)
        }
    }

    // --- Export Tasks as PDF ---
    fun exportTasksToPdf(context: Context) {
        viewModelScope.launch {
            try {
                val pdfDocument = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(300, 600, 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas: Canvas = page.canvas
                val paint = Paint()

                // Draw Background Glass Design Context
                paint.color = android.graphics.Color.DKGRAY
                canvas.drawRect(0f, 0f, 300f, 600f, paint)

                paint.color = android.graphics.Color.CYAN
                paint.textSize = 14f
                canvas.drawText("DAILY TARGET PRO REPORT", 30f, 40f, paint)

                paint.color = android.graphics.Color.WHITE
                paint.textSize = 8f
                val stats = userStats.value
                canvas.drawText("Player Profile Stats: Level ${stats?.level ?: 1} | XP ${stats?.xp ?: 0}", 30f, 60f, paint)
                
                var yPos = 90f
                paint.color = android.graphics.Color.LTGRAY
                canvas.drawText("PENDING PRODUCTIVITY TARGETS:", 30f, yPos, paint)
                yPos += 15f

                paint.color = android.graphics.Color.WHITE
                allTasks.value.take(15).forEach { task ->
                    canvas.drawText("- [${task.status}] ${task.title} (${task.priority})", 30f, yPos, paint)
                    yPos += 14f
                }

                pdfDocument.finishPage(page)

                // Save report into standard external Documents / cache folder
                val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "Weekly_Productivity_Report.pdf")
                pdfDocument.writeTo(FileOutputStream(file))
                pdfDocument.close()

                Toast.makeText(context, "PDF Report exported successfully: Documents folder", Toast.LENGTH_LONG).show()
                Log.i("PDFExport", "PDF layout saved perfectly to path: ${file.absolutePath}")
            } catch (e: Exception) {
                Log.e("PDFExport", "Failed exporting targets to report PDF: ${e.message}")
                Toast.makeText(context, "Export error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
