package com.medatlas.qbank.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyQuestItem(
    val id: String,
    val title: String,
    val current: Int,
    val target: Int,
    val rewardXp: Int
) {
    val completed: Boolean get() = current >= target
    val progress: Float get() = (current.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f)
}

data class RetentionSnapshot(
    val totalXp: Int = 0,
    val level: Int = 1,
    val rankTitle: String = "Intern",
    val xpIntoLevel: Int = 0,
    val xpForNextLevel: Int = 250,
    val streakDays: Int = 1,
    val streakFreezes: Int = 1,
    val currentCombo: Int = 0,
    val bestCombo: Int = 0,
    val lastXpGain: Int = 0,
    val lastEventTick: Long = 0L,
    val todayMcqs: Int = 0,
    val todayCards: Int = 0,
    val todayFocusMins: Int = 0,
    val quests: List<DailyQuestItem> = emptyList(),
    val firebaseEmail: String = "",
    val firebaseSignedIn: Boolean = false,
    val firebaseApiKey: String = ""
) {
    val comboMultiplier: Float
        get() = when {
            currentCombo >= 10 -> 3.0f
            currentCombo >= 5 -> 2.0f
            currentCombo >= 3 -> 1.5f
            else -> 1.0f
        }
    val levelProgress: Float
        get() = (xpIntoLevel.toFloat() / xpForNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f)
}

/**
 * MedAtlas OS v14.0 — Duolingo + Instagram Habit Retention Engine & Optional Firebase Auth REST Bridge.
 * 100% offline-first (zero compile-time google-services.json dependency) with instant local persistence
 * plus optional runtime Firebase Auth email/password sign-in via Identity Toolkit REST API.
 */
class RetentionEngine(context: Context) {
    private val prefs = context.getSharedPreferences("medatlas_retention_v14", Context.MODE_PRIVATE)
    private val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun todayKey(): String = dayFmt.format(Date())

    private fun yesterdayKey(): String = dayFmt.format(Date(System.currentTimeMillis() - 86_400_000L))

    private fun ensureDayRolledOver() {
        val today = todayKey()
        val storedDay = prefs.getString("today_key", "") ?: ""
        if (storedDay != today) {
            val prevActive = prefs.getString("last_active_day", "") ?: ""
            var streak = prefs.getInt("streak_days", 0)
            var freezes = prefs.getInt("streak_freezes", 1)
            if (prevActive.isNotBlank() && prevActive != today && prevActive != yesterdayKey()) {
                if (freezes > 0 && streak > 0) {
                    freezes -= 1
                } else {
                    streak = 0
                }
            }
            prefs.edit()
                .putString("today_key", today)
                .putInt("today_mcqs", 0)
                .putInt("today_cards", 0)
                .putInt("today_focus_mins", 0)
                .putInt("streak_days", streak)
                .putInt("streak_freezes", freezes)
                .apply()
        }
    }

    private fun touchActiveStreak() {
        ensureDayRolledOver()
        val today = todayKey()
        val lastActive = prefs.getString("last_active_day", "") ?: ""
        if (lastActive != today) {
            val prevStreak = prefs.getInt("streak_days", 0)
            val nextStreak = if (lastActive == yesterdayKey() || prevStreak == 0) prevStreak + 1 else 1
            var freezes = prefs.getInt("streak_freezes", 1)
            if (nextStreak > 0 && nextStreak % 7 == 0) freezes = (freezes + 1).coerceAtMost(3)
            prefs.edit()
                .putString("last_active_day", today)
                .putInt("streak_days", nextStreak)
                .putInt("streak_freezes", freezes)
                .apply()
        }
    }

    fun snapshot(lastXpGain: Int = 0, eventTick: Long = 0L): RetentionSnapshot {
        ensureDayRolledOver()
        val xp = prefs.getInt("total_xp", 0)
        val level = (xp / 250) + 1
        val xpIntoLevel = xp % 250
        val rankTitle = when {
            level >= 15 -> "Apex Consultant"
            level >= 10 -> "Attending"
            level >= 7 -> "Chief Resident"
            level >= 5 -> "Senior Resident"
            level >= 3 -> "Resident"
            else -> "Intern"
        }
        val todayMcqs = prefs.getInt("today_mcqs", 0)
        val todayCards = prefs.getInt("today_cards", 0)
        val todayFocus = prefs.getInt("today_focus_mins", 0)
        val bestCombo = prefs.getInt("best_combo", 0)
        val curCombo = prefs.getInt("current_combo", 0)

        val quests = listOf(
            DailyQuestItem("q_mcq", "Solve 15 MCQs", todayMcqs, 15, 75),
            DailyQuestItem("q_fc", "Review 10 Flashcards", todayCards, 10, 50),
            DailyQuestItem("q_combo", "Hit 5-Answer Combo", maxOf(curCombo, bestCombo), 5, 60),
            DailyQuestItem("q_focus", "15m Deep Focus", todayFocus, 15, 65)
        )

        return RetentionSnapshot(
            totalXp = xp,
            level = level,
            rankTitle = rankTitle,
            xpIntoLevel = xpIntoLevel,
            xpForNextLevel = 250,
            streakDays = prefs.getInt("streak_days", 1).coerceAtLeast(1),
            streakFreezes = prefs.getInt("streak_freezes", 1),
            currentCombo = curCombo,
            bestCombo = bestCombo,
            lastXpGain = lastXpGain,
            lastEventTick = eventTick,
            todayMcqs = todayMcqs,
            todayCards = todayCards,
            todayFocusMins = todayFocus,
            quests = quests,
            firebaseEmail = prefs.getString("fb_email", "") ?: "",
            firebaseSignedIn = !prefs.getString("fb_uid", "").isNullOrBlank(),
            firebaseApiKey = prefs.getString("fb_api_key", "") ?: ""
        )
    }

    fun recordMcqAttempt(isCorrect: Boolean): RetentionSnapshot {
        touchActiveStreak()
        val prevCombo = prefs.getInt("current_combo", 0)
        val nextCombo = if (isCorrect) prevCombo + 1 else 0
        val bestCombo = maxOf(prefs.getInt("best_combo", 0), nextCombo)
        val mult = when {
            nextCombo >= 10 -> 3.0f
            nextCombo >= 5 -> 2.0f
            nextCombo >= 3 -> 1.5f
            else -> 1.0f
        }
        val gain = if (isCorrect) (15 * mult).toInt() else 4
        val nextXp = prefs.getInt("total_xp", 0) + gain
        val nextTodayMcqs = prefs.getInt("today_mcqs", 0) + 1
        prefs.edit()
            .putInt("total_xp", nextXp)
            .putInt("current_combo", nextCombo)
            .putInt("best_combo", bestCombo)
            .putInt("today_mcqs", nextTodayMcqs)
            .apply()
        return snapshot(lastXpGain = gain, eventTick = System.currentTimeMillis())
    }

    fun recordFlashcardReview(grade: Int): RetentionSnapshot {
        touchActiveStreak()
        val gain = if (grade >= 3) 10 else 5
        prefs.edit()
            .putInt("total_xp", prefs.getInt("total_xp", 0) + gain)
            .putInt("today_cards", prefs.getInt("today_cards", 0) + 1)
            .apply()
        return snapshot(lastXpGain = gain, eventTick = System.currentTimeMillis())
    }

    fun recordFocusMinutes(mins: Int): RetentionSnapshot {
        touchActiveStreak()
        val safeMins = mins.coerceAtLeast(1)
        val gain = safeMins * 3
        prefs.edit()
            .putInt("total_xp", prefs.getInt("total_xp", 0) + gain)
            .putInt("today_focus_mins", prefs.getInt("today_focus_mins", 0) + safeMins)
            .apply()
        return snapshot(lastXpGain = gain, eventTick = System.currentTimeMillis())
    }

    /**
     * Optional Firebase Auth REST API Sign-In / Sign-Up (works with any user Firebase project Web API Key).
     */
    suspend fun signInFirebaseRest(
        apiKey: String,
        email: String,
        password: String,
        createAccount: Boolean = false
    ): Result<RetentionSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            val cleanEmail = email.trim()
            require(cleanKey.length >= 16) { "Enter a valid Firebase Web API Key" }
            require(cleanEmail.contains("@")) { "Enter a valid email address" }
            require(password.length >= 6) { "Password must be at least 6 characters" }

            val endpoint = if (createAccount) "accounts:signUp" else "accounts:signInWithPassword"
            val url = URL("https://identitytoolkit.googleapis.com/v1/$endpoint?key=$cleanKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Content-Type", "application/json")
            }
            val payload = JSONObject()
                .put("email", cleanEmail)
                .put("password", password)
                .put("returnSecureToken", true)
                .toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                val msg = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException(msg?.ifBlank { "Firebase Auth HTTP $code" } ?: "Firebase Auth HTTP $code")
            }

            val json = JSONObject(body)
            val uid = json.optString("localId")
            val idToken = json.optString("idToken")
            prefs.edit()
                .putString("fb_api_key", cleanKey)
                .putString("fb_email", cleanEmail)
                .putString("fb_uid", uid)
                .putString("fb_token", idToken)
                .apply()
            snapshot(lastXpGain = 50, eventTick = System.currentTimeMillis())
        }
    }

    fun signOutFirebase(): RetentionSnapshot {
        prefs.edit().remove("fb_uid").remove("fb_token").apply()
        return snapshot()
    }
}
