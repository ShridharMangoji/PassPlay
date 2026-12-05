package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.PackId
import com.example.data.model.VibeLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "passplay_prefs")

data class AppSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val tiltControlsEnabled: Boolean = true,
    val languageCode: String = "en",
    val animationsEnabled: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val defaultVibeLevel: VibeLevel = VibeLevel.CHILL,
    val profanityFilterEnabled: Boolean = true,
    val localizedContentEnabled: Boolean = true
)

data class AppFlags(
    val onboardingDone: Boolean = false,
    val ageConfirmed: Boolean = false,
    val spicyConfirmed: Boolean = false,
    val consentDone: Boolean = false,
    val completedSessionsCount: Int = 0,
    val lastAppOpenAdTime: Long = 0L,
    val lastGroupId: Long = 0L,
    val lastReviewPromptTime: Long = 0L,
    val launchCount: Int = 0
)

data class Entitlements(
    val ownedSkus: Set<String> = emptySet()
) {
    val isAllAccess: Boolean get() = ownedSkus.contains(PackId.SKU_ALL_ACCESS)
    val adsRemoved: Boolean get() = isAllAccess || ownedSkus.contains(PackId.SKU_REMOVE_ADS)

    fun hasPack(packId: PackId): Boolean {
        if (packId == PackId.CLASSIC) return true
        return isAllAccess || ownedSkus.contains(packId.sku)
    }

    fun hasPackById(id: String): Boolean = hasPack(PackId.fromId(id))
}

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val SOUND = booleanPreferencesKey("sound_enabled")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val TILT = booleanPreferencesKey("tilt_controls_enabled")
        val LANGUAGE = stringPreferencesKey("language_code")
        val ANIMATIONS = booleanPreferencesKey("animations_enabled")
        val KEEP_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val VIBE = stringPreferencesKey("default_vibe_level")
        val PROFANITY = booleanPreferencesKey("profanity_filter_enabled")
        val LOCALIZED_CONTENT = booleanPreferencesKey("localized_content_enabled")

        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val AGE_CONFIRMED = booleanPreferencesKey("age_confirmed")
        val SPICY_CONFIRMED = booleanPreferencesKey("spicy_confirmed")
        val CONSENT_DONE = booleanPreferencesKey("consent_done")
        val SESSIONS_COMPLETED = intPreferencesKey("completed_sessions_count")
        val LAST_APP_OPEN = longPreferencesKey("last_app_open_ad_time")
        val LAST_GROUP_ID = longPreferencesKey("last_group_id")
        val LAST_REVIEW_PROMPT = longPreferencesKey("last_review_prompt_time")
        val LAUNCH_COUNT = intPreferencesKey("launch_count")
        val ENTITLEMENTS = stringSetPreferencesKey("entitlements")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            soundEnabled = p[Keys.SOUND] ?: true,
            vibrationEnabled = p[Keys.VIBRATION] ?: true,
            tiltControlsEnabled = p[Keys.TILT] ?: true,
            languageCode = p[Keys.LANGUAGE] ?: "en",
            animationsEnabled = p[Keys.ANIMATIONS] ?: true,
            keepScreenAwake = p[Keys.KEEP_AWAKE] ?: true,
            defaultVibeLevel = VibeLevel.fromId(p[Keys.VIBE] ?: VibeLevel.CHILL.id),
            profanityFilterEnabled = p[Keys.PROFANITY] ?: true,
            localizedContentEnabled = p[Keys.LOCALIZED_CONTENT] ?: true
        )
    }

    val flagsFlow: Flow<AppFlags> = context.dataStore.data.map { p ->
        AppFlags(
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            ageConfirmed = p[Keys.AGE_CONFIRMED] ?: false,
            spicyConfirmed = p[Keys.SPICY_CONFIRMED] ?: false,
            consentDone = p[Keys.CONSENT_DONE] ?: false,
            completedSessionsCount = p[Keys.SESSIONS_COMPLETED] ?: 0,
            lastAppOpenAdTime = p[Keys.LAST_APP_OPEN] ?: 0L,
            lastGroupId = p[Keys.LAST_GROUP_ID] ?: 0L,
            lastReviewPromptTime = p[Keys.LAST_REVIEW_PROMPT] ?: 0L,
            launchCount = p[Keys.LAUNCH_COUNT] ?: 0
        )
    }

    val entitlementsFlow: Flow<Entitlements> = context.dataStore.data.map { p ->
        Entitlements(ownedSkus = p[Keys.ENTITLEMENTS] ?: emptySet())
    }

    suspend fun getFlagsOnce(): AppFlags = flagsFlow.first()
    suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()
    suspend fun getEntitlementsOnce(): Entitlements = entitlementsFlow.first()

    suspend fun setSoundEnabled(value: Boolean) { context.dataStore.edit { it[Keys.SOUND] = value } }
    suspend fun setVibrationEnabled(value: Boolean) { context.dataStore.edit { it[Keys.VIBRATION] = value } }
    suspend fun setTiltEnabled(value: Boolean) { context.dataStore.edit { it[Keys.TILT] = value } }
    suspend fun setLanguageCode(code: String) { context.dataStore.edit { it[Keys.LANGUAGE] = code } }
    suspend fun setAnimationsEnabled(value: Boolean) { context.dataStore.edit { it[Keys.ANIMATIONS] = value } }
    suspend fun setKeepScreenAwake(value: Boolean) { context.dataStore.edit { it[Keys.KEEP_AWAKE] = value } }
    suspend fun setDefaultVibeLevel(level: VibeLevel) { context.dataStore.edit { it[Keys.VIBE] = level.id } }
    suspend fun setProfanityFilter(value: Boolean) { context.dataStore.edit { it[Keys.PROFANITY] = value } }
    suspend fun setLocalizedContentEnabled(value: Boolean) { context.dataStore.edit { it[Keys.LOCALIZED_CONTENT] = value } }

    suspend fun markOnboardingDone() { context.dataStore.edit { it[Keys.ONBOARDING_DONE] = true } }
    suspend fun markAgeConfirmed() { context.dataStore.edit { it[Keys.AGE_CONFIRMED] = true } }
    suspend fun markSpicyConfirmed() { context.dataStore.edit { it[Keys.SPICY_CONFIRMED] = true } }
    suspend fun markConsentDone() { context.dataStore.edit { it[Keys.CONSENT_DONE] = true } }

    suspend fun incrementLaunchCount(): Int {
        var next = 1
        context.dataStore.edit {
            next = (it[Keys.LAUNCH_COUNT] ?: 0) + 1
            it[Keys.LAUNCH_COUNT] = next
        }
        return next
    }

    suspend fun recordSessionCompleted(): Int {
        var count = 1
        context.dataStore.edit {
            count = (it[Keys.SESSIONS_COMPLETED] ?: 0) + 1
            it[Keys.SESSIONS_COMPLETED] = count
        }
        return count
    }

    suspend fun recordAppOpenShown(nowMillis: Long) {
        context.dataStore.edit { it[Keys.LAST_APP_OPEN] = nowMillis }
    }

    suspend fun recordReviewPrompted(nowMillis: Long) {
        context.dataStore.edit { it[Keys.LAST_REVIEW_PROMPT] = nowMillis }
    }

    suspend fun setLastGroupId(id: Long) {
        context.dataStore.edit { it[Keys.LAST_GROUP_ID] = id }
    }

    suspend fun updateEntitlements(ownedSkus: Set<String>) {
        context.dataStore.edit { it[Keys.ENTITLEMENTS] = ownedSkus }
    }

    suspend fun addEntitlement(sku: String) {
        context.dataStore.edit {
            val current = it[Keys.ENTITLEMENTS] ?: emptySet()
            it[Keys.ENTITLEMENTS] = current + sku
        }
    }

    suspend fun resetAllPreferencesPreserveEntitlements() {
        context.dataStore.edit { prefs ->
            val savedEntitlements = prefs[Keys.ENTITLEMENTS] ?: emptySet()
            val savedAge = prefs[Keys.AGE_CONFIRMED] ?: false
            val savedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false
            prefs.clear()
            prefs[Keys.ENTITLEMENTS] = savedEntitlements
            prefs[Keys.AGE_CONFIRMED] = savedAge
            prefs[Keys.ONBOARDING_DONE] = savedOnboarding
        }
    }
}
