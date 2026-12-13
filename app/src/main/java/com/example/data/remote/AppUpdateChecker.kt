package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private val Context.updatePrefsDataStore by preferencesDataStore(name = "lezon_app_update_prefs")

@Serializable
data class AppVersionInfo(
    val versao: Int = 0,
    val versaoNome: String = "",
    val obrigatoria: Boolean = false,
    val mensagem: String = "",
    val linkDownload: String = ""
)

class AppUpdateChecker(private val context: Context) {

    companion object {
        const val CURRENT_APP_VERSION = 6
        private const val VERSION_ENDPOINT = "https://lezon-r2.lfagundes192168.workers.dev/version"
        private const val THREE_DAYS_MS = 3L * 24L * 60L * 60L * 1000L
    }

    private object Keys {
        val DISMISSED_AT_MS = longPreferencesKey("optional_update_dismissed_at_ms")
    }

    private val json = Json {
        ignoreUnknownKeys = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(ignoreDismissal: Boolean = false): AppVersionInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(VERSION_ENDPOINT)
                .get()
                .build()

            val info = client.newCall(request).execute().use { res ->
                if (!res.isSuccessful) return@runCatching null
                val body = res.body?.string().orEmpty()
                if (body.isBlank()) return@runCatching null
                json.decodeFromString<AppVersionInfo>(body)
            } ?: return@runCatching null

            if (info.versao <= CURRENT_APP_VERSION) return@runCatching null
            if (!info.linkDownload.trim().startsWith("https://")) return@runCatching null

            if (!info.obrigatoria && !ignoreDismissal) {
                val dismissedAt = context.updatePrefsDataStore.data.first()[Keys.DISMISSED_AT_MS] ?: 0L
                val elapsed = System.currentTimeMillis() - dismissedAt
                if (dismissedAt > 0L && elapsed in 0L until THREE_DAYS_MS) {
                    return@runCatching null
                }
            }

            info
        }.getOrNull()
    }

    suspend fun recordOptionalDismissal() {
        context.updatePrefsDataStore.edit { prefs ->
            prefs[Keys.DISMISSED_AT_MS] = System.currentTimeMillis()
        }
    }

    fun openDownloadLink(context: Context, rawUrl: String): Boolean {
        val cleanUrl = rawUrl.trim()
        if (!cleanUrl.startsWith("https://")) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
    }
}
