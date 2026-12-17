package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gamevault_prefs")

enum class AppLanguage(val code: String) {
    AR("ar"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: AR
    }
}

enum class AccentOption(val key: String, val primaryHex: Long, val secondaryHex: Long) {
    CYAN("CYAN", 0xFF00E5FF, 0xFFB14DFF),
    PURPLE("PURPLE", 0xFFB14DFF, 0xFF00E5FF),
    PINK("PINK", 0xFFFF3DA5, 0xFFB14DFF),
    GREEN("GREEN", 0xFF2EE59D, 0xFF00E5FF);

    companion object {
        fun fromKey(key: String?): AccentOption =
            entries.firstOrNull { it.key == key } ?: CYAN
    }
}

data class UserPrefs(
    val language: AppLanguage = AppLanguage.AR,
    val accent: AccentOption = AccentOption.CYAN,
    val onboardingDone: Boolean = false,
    val playerName: String = "لاعب الخزنة",
    val playerTitle: String = "مستكشف الألعاب",
    val avatarId: String = "neon_controller",
    val avatarUri: String = "",
    val showcasedBadges: List<String> = listOf("first_game", "streak_3", "night_owl"),
    val weeklyGoalMinutes: Int = 600,
    val notificationsEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val hapticsEnabled: Boolean = true,
    val soundsEnabled: Boolean = true,
    val pinCode: String = "",
    val biometricEnabled: Boolean = false,
    val aiWeeklySummary: String = "",
    val aiSummaryUpdatedAt: Long = 0L,
    val seenUnlockedBadges: Set<String> = emptySet(),
    val lastCelebratedLevel: Int = 1,
    val libraryGridColumns: Int = 2,
    val libraryListView: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ACCENT = stringPreferencesKey("accent")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val PLAYER_TITLE = stringPreferencesKey("player_title")
        val AVATAR_ID = stringPreferencesKey("avatar_id")
        val AVATAR_URI = stringPreferencesKey("avatar_uri")
        val SHOWCASED_BADGES = stringPreferencesKey("showcased_badges")
        val WEEKLY_GOAL_MINUTES = intPreferencesKey("weekly_goal_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SOUNDS_ENABLED = booleanPreferencesKey("sounds_enabled")
        val PIN_CODE = stringPreferencesKey("pin_code")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AI_WEEKLY_SUMMARY = stringPreferencesKey("ai_weekly_summary")
        val AI_SUMMARY_UPDATED_AT = longPreferencesKey("ai_summary_updated_at")
        val SEEN_UNLOCKED_BADGES = stringPreferencesKey("seen_unlocked_badges")
        val LAST_CELEBRATED_LEVEL = intPreferencesKey("last_celebrated_level")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val LIST_VIEW = booleanPreferencesKey("list_view")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            language = AppLanguage.fromCode(p[Keys.LANGUAGE]),
            accent = AccentOption.fromKey(p[Keys.ACCENT]),
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            playerName = p[Keys.PLAYER_NAME] ?: "لاعب الخزنة",
            playerTitle = p[Keys.PLAYER_TITLE] ?: "مستكشف الألعاب",
            avatarId = p[Keys.AVATAR_ID] ?: "neon_controller",
            avatarUri = p[Keys.AVATAR_URI] ?: "",
            showcasedBadges = p[Keys.SHOWCASED_BADGES]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: listOf("first_game", "streak_3", "night_owl"),
            weeklyGoalMinutes = p[Keys.WEEKLY_GOAL_MINUTES] ?: 600,
            notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: false,
            reminderHour = p[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = p[Keys.REMINDER_MINUTE] ?: 0,
            hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
            soundsEnabled = p[Keys.SOUNDS_ENABLED] ?: true,
            pinCode = p[Keys.PIN_CODE] ?: "",
            biometricEnabled = p[Keys.BIOMETRIC_ENABLED] ?: false,
            aiWeeklySummary = p[Keys.AI_WEEKLY_SUMMARY] ?: "",
            aiSummaryUpdatedAt = p[Keys.AI_SUMMARY_UPDATED_AT] ?: 0L,
            seenUnlockedBadges = p[Keys.SEEN_UNLOCKED_BADGES]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                ?: emptySet(),
            lastCelebratedLevel = p[Keys.LAST_CELEBRATED_LEVEL] ?: 1,
            libraryGridColumns = (p[Keys.GRID_COLUMNS] ?: 2).coerceIn(2, 3),
            libraryListView = p[Keys.LIST_VIEW] ?: false
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setAccent(accent: AccentOption) {
        context.dataStore.edit { it[Keys.ACCENT] = accent.key }
    }

    suspend fun completeOnboarding(name: String, title: String, avatarId: String, avatarUri: String) {
        context.dataStore.edit {
            it[Keys.ONBOARDING_DONE] = true
            it[Keys.PLAYER_NAME] = name.ifBlank { "لاعب الخزنة" }
            it[Keys.PLAYER_TITLE] = title.ifBlank { "مستكشف الألعاب" }
            it[Keys.AVATAR_ID] = avatarId
            it[Keys.AVATAR_URI] = avatarUri
        }
    }

    suspend fun updateProfile(name: String, title: String, avatarId: String, avatarUri: String, showcasedBadges: List<String>) {
        context.dataStore.edit {
            it[Keys.PLAYER_NAME] = name.ifBlank { "لاعب الخزنة" }
            it[Keys.PLAYER_TITLE] = title.ifBlank { "مستكشف الألعاب" }
            it[Keys.AVATAR_ID] = avatarId
            it[Keys.AVATAR_URI] = avatarUri
            it[Keys.SHOWCASED_BADGES] = showcasedBadges.take(3).joinToString(",")
        }
    }

    suspend fun setWeeklyGoalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.WEEKLY_GOAL_MINUTES] = minutes.coerceIn(30, 10080) }
    }

    suspend fun setReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.NOTIFICATIONS_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour
            it[Keys.REMINDER_MINUTE] = minute
        }
    }

    suspend fun setFeedbackSettings(haptics: Boolean, sounds: Boolean) {
        context.dataStore.edit {
            it[Keys.HAPTICS_ENABLED] = haptics
            it[Keys.SOUNDS_ENABLED] = sounds
        }
    }

    suspend fun setSecurityLock(pinCode: String, biometricEnabled: Boolean) {
        context.dataStore.edit {
            it[Keys.PIN_CODE] = pinCode
            it[Keys.BIOMETRIC_ENABLED] = biometricEnabled
        }
    }

    suspend fun setAiWeeklySummary(summary: String) {
        context.dataStore.edit {
            it[Keys.AI_WEEKLY_SUMMARY] = summary
            it[Keys.AI_SUMMARY_UPDATED_AT] = System.currentTimeMillis()
        }
    }

    suspend fun markBadgesAndLevelSeen(badges: Set<String>, level: Int) {
        context.dataStore.edit {
            it[Keys.SEEN_UNLOCKED_BADGES] = badges.joinToString(",")
            it[Keys.LAST_CELEBRATED_LEVEL] = level
        }
    }

    suspend fun setLibraryViewMode(isList: Boolean, columns: Int) {
        context.dataStore.edit {
            it[Keys.LIST_VIEW] = isList
            it[Keys.GRID_COLUMNS] = columns.coerceIn(2, 3)
        }
    }

    suspend fun resetAllPreferences() {
        context.dataStore.edit { it.clear() }
    }
}
