package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lezonDataStore by preferencesDataStore(name = "lezon_supabase_session")

data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSec: Long,
    val userId: String,
    val email: String
)

class SessionStore(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("supabase_access_token")
        val REFRESH_TOKEN = stringPreferencesKey("supabase_refresh_token")
        val EXPIRES_AT = longPreferencesKey("supabase_expires_at")
        val USER_ID = stringPreferencesKey("supabase_user_id")
        val EMAIL = stringPreferencesKey("supabase_email")
    }

    val sessionFlow: Flow<SupabaseSession?> = context.lezonDataStore.data.map { prefs ->
        val access = prefs[Keys.ACCESS_TOKEN].orEmpty()
        val refresh = prefs[Keys.REFRESH_TOKEN].orEmpty()
        val expiresAt = prefs[Keys.EXPIRES_AT] ?: 0L
        val userId = prefs[Keys.USER_ID].orEmpty()
        val email = prefs[Keys.EMAIL].orEmpty()
        if (access.isBlank() || userId.isBlank()) null
        else SupabaseSession(
            accessToken = access,
            refreshToken = refresh,
            expiresAtEpochSec = expiresAt,
            userId = userId,
            email = email
        )
    }

    suspend fun saveSession(session: SupabaseSession) {
        context.lezonDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.EXPIRES_AT] = session.expiresAtEpochSec
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
        }
    }

    suspend fun clearSession() {
        context.lezonDataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.EXPIRES_AT)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.EMAIL)
        }
    }
}
