package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.Habit
import com.example.data.model.Task
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Models for Gemini API Requests/Responses using Moshi Converter ---

data class ContentModel(val parts: List<TextPartModel>)
data class TextPartModel(val text: String)
data class GeminiRequest(val contents: List<ContentModel>)

data class GeminiResponse(val candidates: List<ResponseCandidate>?)
data class ResponseCandidate(val content: ContentModel?)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun getSuggestions(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiManager {
    private const val TAG = "GeminiManager"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val api: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    /**
     * Fetch AI tips and motivational suggestions based on current tasks count and habits streak.
     */
    suspend fun getAiProductivityTips(tasks: List<Task>, habits: List<Habit>, level: Int): String {
        val apiKey = BuildConfig.GEMINI_API_KEY

        // Check if API key is not configured or is the default placeholder
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY" || apiKey.contains("PLACEHOLDER")) {
            Log.w(TAG, "Gemini API Key is not configured. Falling back to local intelligence.")
            return getOfflineMotivationalTip(tasks, habits, level)
        }

        val completedTasks = tasks.count { it.status == "Done" }
        val activeTasks = tasks.size - completedTasks
        val totalHabits = habits.size
        val bestStreak = habits.maxOfOrNull { it.currentStreak } ?: 0

        val prompt = """
            You are a hyper-intelligent AI productivity coach for 'Daily Target Pro'.
            Current stats model:
            - Active tasks: $activeTasks
            - Completed tasks today: $completedTasks
            - Habits: $totalHabits (Max Streak: $bestStreak days)
            - Productivity Level: $level
            
            Based on these stats, provide exactly 3 bullet points of highly specific, actionable, encouraging productivity coaching. Keep the bullet points short (15-20 words max each) and extremely motivating. Do not use markdown tags other than bullet points (*). Make it sound professional, crisp, and slightly game-like!
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(ContentModel(parts = listOf(TextPartModel(text = prompt))))
        )

        return try {
            val response = api.getSuggestions(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: getOfflineMotivationalTip(tasks, habits, level)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect to Gemini API: ${e.message}")
            getOfflineMotivationalTip(tasks, habits, level)
        }
    }

    private fun getOfflineMotivationalTip(tasks: List<Task>, habits: List<Habit>, level: Int): String {
        val activeCount = tasks.count { it.status != "Done" }
        val doneCount = tasks.count { it.status == "Done" }
        return when {
            activeCount == 0 && doneCount > 0 -> {
                "• All Daily Targets cleared! You are on absolute fire today.\n• Use this window to explore habits or recharge.\n• Tomorrow's preview: Maintain this momentum for bonus level XP!"
            }
            activeCount > 3 -> {
                "• High task density detected (Level $level). Prioritize your top 3 'Impact Goals' now.\n• Use the Pomodoro timer for 25-minute concentrated sprints.\n• Water reminder: Stay energized by logging your hydration goals!"
            }
            habits.any { it.currentStreak >= 3 } -> {
                "• Your routines look robust! A habit streak of ${habits.maxOf { it.currentStreak }} is highly disciplined.\n• Keep completing habit cards to gain passive level upgrades.\n• Consistency is the ultimate power. Block out any distraction."
            }
            else -> {
                "• Welcome to Daily Target Pro. Start your session by tackling a high-priority work item.\n• Keep tasks granular - small, steady targets trigger massive long-term output.\n• Log focus minutes to trigger real-time brain power updates."
            }
        }
    }
}
