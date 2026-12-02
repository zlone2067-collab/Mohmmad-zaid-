package com.example.data.security

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.eduSphereDataStore by preferencesDataStore(name = "edusphere_session")

data class SessionPreferences(
    val activeUserId: String? = null,
    val activeSchoolId: String? = null,
    val sessionToken: String? = null,
    val apiBaseUrl: String = "",
    val darkModeEnabled: Boolean = false,
    val preferredLanguageCode: String = "en",
    val lastSyncedAt: Long = 0L
)

class SessionManager(private val context: Context) {
    private object Keys {
        val USER_ID = stringPreferencesKey("active_user_id")
        val SCHOOL_ID = stringPreferencesKey("active_school_id")
        val SESSION_TOKEN = stringPreferencesKey("session_token")
        val API_BASE_URL = stringPreferencesKey("api_base_url")
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val LANGUAGE = stringPreferencesKey("preferred_language")
        val LAST_SYNCED = longPreferencesKey("last_synced_at")
    }

    val sessionFlow: Flow<SessionPreferences> = context.eduSphereDataStore.data.map { prefs ->
        SessionPreferences(
            activeUserId = prefs[Keys.USER_ID],
            activeSchoolId = prefs[Keys.SCHOOL_ID],
            sessionToken = prefs[Keys.SESSION_TOKEN],
            apiBaseUrl = prefs[Keys.API_BASE_URL] ?: "",
            darkModeEnabled = prefs[Keys.DARK_MODE] ?: false,
            preferredLanguageCode = prefs[Keys.LANGUAGE] ?: "en",
            lastSyncedAt = prefs[Keys.LAST_SYNCED] ?: 0L
        )
    }

    suspend fun saveSession(userId: String, schoolId: String, token: String) {
        context.eduSphereDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.SCHOOL_ID] = schoolId
            prefs[Keys.SESSION_TOKEN] = token
        }
    }

    suspend fun switchActiveSchool(schoolId: String) {
        context.eduSphereDataStore.edit { prefs ->
            prefs[Keys.SCHOOL_ID] = schoolId
        }
    }

    suspend fun clearSession() {
        context.eduSphereDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.SCHOOL_ID)
            prefs.remove(Keys.SESSION_TOKEN)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.eduSphereDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setLanguage(code: String) {
        context.eduSphereDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = code
        }
    }

    suspend fun setApiBaseUrl(url: String) {
        context.eduSphereDataStore.edit { prefs ->
            prefs[Keys.API_BASE_URL] = url.trim()
        }
    }

    suspend fun markSynced(timestamp: Long = System.currentTimeMillis()) {
        context.eduSphereDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED] = timestamp
        }
    }
}
