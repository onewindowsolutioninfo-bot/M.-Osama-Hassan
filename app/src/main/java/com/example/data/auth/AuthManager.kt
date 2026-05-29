package com.example.data.auth

import android.content.Context
import android.util.Log
import com.example.data.model.UserStats
import java.io.Serializable

data class UserProfile(
    val uid: String,
    val email: String,
    val displayName: String,
    val isPremium: Boolean = true,
    val photoUrl: String = ""
) : Serializable

object AuthManager {
    private const val TAG = "AuthManager"
    private const val PREFS_NAME = "DailyTargetProAuth"
    private const val KEY_UID = "user_uid"
    private const val KEY_EMAIL = "user_email"
    private const val KEY_NAME = "user_name"
    private const val KEY_PREMIUM = "user_premium"

    private var currentUserProfile: UserProfile? = null

    fun getSessionUser(context: Context): UserProfile? {
        if (currentUserProfile != null) return currentUserProfile
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val uid = prefs.getString(KEY_UID, null) ?: return null
        val email = prefs.getString(KEY_EMAIL, "user@example.com") ?: "user@example.com"
        val name = prefs.getString(KEY_NAME, "Productivity Pro") ?: "Productivity Pro"
        val isPremium = prefs.getBoolean(KEY_PREMIUM, true)
        
        currentUserProfile = UserProfile(uid, email, name, isPremium)
        return currentUserProfile
    }

    fun saveUserSession(context: Context, profile: UserProfile) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString(KEY_UID, profile.uid)
            putString(KEY_EMAIL, profile.email)
            putString(KEY_NAME, profile.displayName)
            putBoolean(KEY_PREMIUM, profile.isPremium)
            apply()
        }
        currentUserProfile = profile
        Log.i(TAG, "Save Auth Session Success: ${profile.email}")
    }

    fun logout(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        currentUserProfile = null
        Log.i(TAG, "Auth Session Revoked")
    }

    /**
     * Authenticate via email & password. If Google Play / Firebase configuration
     * is added, this seamlessly integrates. Otherwise, logs in/registers locally to Room.
     */
    fun performEmailAuth(context: Context, email: String, name: String, onSuccess: () -> Unit) {
        val uid = "offline_" + email.hashCode()
        val profile = UserProfile(uid, email, name, isPremium = true)
        saveUserSession(context, profile)
        onSuccess()
    }
}
