package com.radiationsafety.quiz.data

import android.content.Context
import com.radiationsafety.quiz.model.UserProgress
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ProgressStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(): UserProgress {
        val raw = prefs.getString(KEY_PROGRESS, null) ?: return UserProgress()
        return runCatching {
            json.decodeFromString<UserProgress>(raw)
        }.getOrDefault(UserProgress())
    }

    fun save(progress: UserProgress) {
        val encoded = json.encodeToString(progress)
        prefs.edit().putString(KEY_PROGRESS, encoded).apply()
    }

    fun clearAll() {
        prefs.edit().remove(KEY_PROGRESS).apply()
    }

    companion object {
        private const val PREFS_NAME = "radiation_safety_quiz_prefs"
        private const val KEY_PROGRESS = "user_progress_v1"
    }
}
