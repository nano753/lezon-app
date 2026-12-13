package com.example.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

private val Context.offlinePrefsDataStore by preferencesDataStore(name = "lezon_offline_settings")

enum class OfflineQuantityOption(val count: Int) {
    THIRTY(30),
    SIXTY(60),
    ONE_TWENTY(120);

    companion object {
        fun fromCount(value: Int): OfflineQuantityOption {
            return entries.firstOrNull { it.count == value } ?: THIRTY
        }
    }
}

@Serializable
data class OfflineVideoRecord(
    val id: String,
    val authorId: String,
    val localFilePath: String,
    val remoteVideoUrl: String,
    val posterUri: String = "",
    val caption: String,
    val hashtags: List<String> = emptyList(),
    val audio: String = "Áudio original do vídeo",
    val visibility: String = "public",
    val likes: Int = 0,
    val shares: Int = 0,
    val sizeMB: Int = 0,
    val createdAt: String = "",
    val filterSaturate: Int = 100,
    val filterBrightness: Int = 100,
    val filterContrast: Int = 100,
    val overlayText: String = "",
    val sticker: String = ""
)

data class OfflineStorageSnapshot(
    val cacheBytes: Long = 0L,
    val offlineBytes: Long = 0L,
    val offlineVideoCount: Int = 0,
    val offlineTargetCount: Int = 30,
    val autoDownloadOnWifi: Boolean = true,
    val defaultVideoVisibility: String = "public",
    val notifyUnreadMessages: Boolean = true,
    val notifyAppUpdates: Boolean = true,
    val isDownloading: Boolean = false,
    val downloadProgressText: String = "",
    val offlineVideos: List<VideoEntity> = emptyList(),
    val offlineLocalUris: Map<String, String> = emptyMap()
)

class OfflineStorageManager(private val context: Context) {

    private object Keys {
        val OFFLINE_TARGET_COUNT = intPreferencesKey("offline_target_count")
        val AUTO_DOWNLOAD_WIFI = booleanPreferencesKey("auto_download_wifi")
        val DEFAULT_VIDEO_VISIBILITY = stringPreferencesKey("default_video_visibility")
        val NOTIFY_UNREAD_MESSAGES = booleanPreferencesKey("notify_unread_messages")
        val NOTIFY_APP_UPDATES = booleanPreferencesKey("notify_app_updates")
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val syncMutex = Mutex()
    private val offlineDir = File(context.filesDir, "offline_videos").apply { mkdirs() }
    private val indexFile = File(offlineDir, "offline_index.json")

    private val _state = MutableStateFlow(OfflineStorageSnapshot())
    val state: StateFlow<OfflineStorageSnapshot> = _state.asStateFlow()

    val targetCountFlow: Flow<Int> = context.offlinePrefsDataStore.data.map { prefs ->
        OfflineQuantityOption.fromCount(prefs[Keys.OFFLINE_TARGET_COUNT] ?: 30).count
    }

    val autoWifiFlow: Flow<Boolean> = context.offlinePrefsDataStore.data.map { prefs ->
        prefs[Keys.AUTO_DOWNLOAD_WIFI] ?: true
    }

    val defaultVisibilityFlow: Flow<String> = context.offlinePrefsDataStore.data.map { prefs ->
        val raw = prefs[Keys.DEFAULT_VIDEO_VISIBILITY] ?: "public"
        if (raw in setOf("public", "followers", "private")) raw else "public"
    }

    val notifyUnreadMessagesFlow: Flow<Boolean> = context.offlinePrefsDataStore.data.map { prefs ->
        prefs[Keys.NOTIFY_UNREAD_MESSAGES] ?: true
    }

    val notifyAppUpdatesFlow: Flow<Boolean> = context.offlinePrefsDataStore.data.map { prefs ->
        prefs[Keys.NOTIFY_APP_UPDATES] ?: true
    }

    suspend fun refreshStats() = withContext(Dispatchers.IO) {
        val target = targetCountFlow.first()
        val autoWifi = autoWifiFlow.first()
        val defaultVisibility = defaultVisibilityFlow.first()
        val notifyMessages = notifyUnreadMessagesFlow.first()
        val notifyUpdates = notifyAppUpdatesFlow.first()
        val records = readRecords().filter { File(it.localFilePath).exists() }
        writeRecords(records)

        val cacheBytes = calculateDirectorySize(context.cacheDir) +
            (context.externalCacheDir?.let { calculateDirectorySize(it) } ?: 0L)
        val offlineBytes = calculateDirectorySize(offlineDir) -
            if (indexFile.exists()) indexFile.length() else 0L

        val mappedVideos = records.map { rec ->
            val localUri = Uri.fromFile(File(rec.localFilePath)).toString()
            VideoEntity(
                id = rec.id,
                authorId = rec.authorId,
                videoUri = localUri,
                posterUri = rec.posterUri,
                caption = rec.caption,
                hashtags = rec.hashtags,
                audio = rec.audio,
                visibility = rec.visibility,
                likes = rec.likes,
                shares = rec.shares,
                sizeMB = rec.sizeMB,
                createdAt = rec.createdAt,
                filterSaturate = rec.filterSaturate,
                filterBrightness = rec.filterBrightness,
                filterContrast = rec.filterContrast,
                overlayText = rec.overlayText,
                sticker = rec.sticker,
                removed = false
            )
        }
        val uriMap = records.associate { rec ->
            rec.id to Uri.fromFile(File(rec.localFilePath)).toString()
        }

        _state.value = _state.value.copy(
            cacheBytes = cacheBytes.coerceAtLeast(0L),
            offlineBytes = offlineBytes.coerceAtLeast(0L),
            offlineVideoCount = records.size,
            offlineTargetCount = target,
            autoDownloadOnWifi = autoWifi,
            defaultVideoVisibility = defaultVisibility,
            notifyUnreadMessages = notifyMessages,
            notifyAppUpdates = notifyUpdates,
            offlineVideos = mappedVideos,
            offlineLocalUris = uriMap
        )
    }

    suspend fun clearAppCache(): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val before = calculateDirectorySize(context.cacheDir) +
                (context.externalCacheDir?.let { calculateDirectorySize(it) } ?: 0L)
            deleteDirectoryContents(context.cacheDir)
            context.externalCacheDir?.let { deleteDirectoryContents(it) }
            refreshStats()
            before
        }
    }

    suspend fun setOfflineTargetCount(count: Int) {
        val valid = OfflineQuantityOption.fromCount(count).count
        context.offlinePrefsDataStore.edit { prefs ->
            prefs[Keys.OFFLINE_TARGET_COUNT] = valid
        }
        refreshStats()
    }

    suspend fun setAutoDownloadOnWifi(enabled: Boolean) {
        context.offlinePrefsDataStore.edit { prefs ->
            prefs[Keys.AUTO_DOWNLOAD_WIFI] = enabled
        }
        refreshStats()
    }

    suspend fun setDefaultVideoVisibility(visibility: String) {
        val valid = if (visibility in setOf("public", "followers", "private")) visibility else "public"
        context.offlinePrefsDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_VIDEO_VISIBILITY] = valid
        }
        refreshStats()
    }

    suspend fun setNotifyUnreadMessages(enabled: Boolean) {
        context.offlinePrefsDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_UNREAD_MESSAGES] = enabled
        }
        refreshStats()
    }

    suspend fun setNotifyAppUpdates(enabled: Boolean) {
        context.offlinePrefsDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_APP_UPDATES] = enabled
        }
        refreshStats()
    }

    fun isConnectedToWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    suspend fun maybeAutoDownloadOnWifi(availableVideos: List<VideoEntity>) {
        val autoWifi = autoWifiFlow.first()
        if (!autoWifi || !isConnectedToWifi()) return
        if (availableVideos.isEmpty()) return
        downloadVideos(availableVideos, forceDownload = false)
    }

    suspend fun downloadVideos(
        availableVideos: List<VideoEntity>,
        forceDownload: Boolean = true
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            syncMutex.withLock {
                val targetCount = targetCountFlow.first()
                val candidates = availableVideos
                    .filter { !it.removed && it.videoUri.startsWith("https://") }
                    .take(targetCount)

                if (candidates.isEmpty()) {
                    if (forceDownload) {
                        error("Nenhum vídeo disponível para baixar agora.")
                    }
                    return@withLock 0
                }

                val existingById = readRecords()
                    .filter { File(it.localFilePath).exists() }
                    .associateBy { it.id }
                    .toMutableMap()

                val needed = candidates.filter { it.id !in existingById }
                if (needed.isEmpty()) {
                    // Atualiza metadados locais e limpa vídeos excedentes além do limite
                    val updatedRecords = candidates.mapNotNull { video ->
                        existingById[video.id]?.copy(
                            likes = video.likes,
                            shares = video.shares,
                            caption = video.caption
                        )
                    }
                    pruneUnusedFiles(updatedRecords.map { it.localFilePath }.toSet())
                    writeRecords(updatedRecords)
                    refreshStats()
                    return@withLock updatedRecords.size
                }

                _state.value = _state.value.copy(
                    isDownloading = true,
                    downloadProgressText = "Preparando ${needed.size} vídeo(s)..."
                )

                try {
                    needed.forEachIndexed { index, video ->
                        _state.value = _state.value.copy(
                            downloadProgressText = "Baixando ${index + 1} de ${needed.size}..."
                        )
                        val destFile = File(offlineDir, "${safeFileKey(video.id)}.mp4")
                        val downloaded = downloadSingleVideo(video.videoUri, destFile)
                        if (downloaded) {
                            val sizeMb = ((destFile.length() / (1024 * 1024)).toInt()).coerceAtLeast(1)
                            existingById[video.id] = OfflineVideoRecord(
                                id = video.id,
                                authorId = video.authorId,
                                localFilePath = destFile.absolutePath,
                                remoteVideoUrl = video.videoUri,
                                posterUri = video.posterUri,
                                caption = video.caption,
                                hashtags = video.hashtags,
                                audio = video.audio,
                                visibility = video.visibility,
                                likes = video.likes,
                                shares = video.shares,
                                sizeMB = sizeMb,
                                createdAt = video.createdAt,
                                filterSaturate = video.filterSaturate,
                                filterBrightness = video.filterBrightness,
                                filterContrast = video.filterContrast,
                                overlayText = video.overlayText,
                                sticker = video.sticker
                            )
                        }
                    }

                    val finalRecords = candidates.mapNotNull { existingById[it.id] }
                    pruneUnusedFiles(finalRecords.map { it.localFilePath }.toSet())
                    writeRecords(finalRecords)
                    finalRecords.size
                } finally {
                    _state.value = _state.value.copy(
                        isDownloading = false,
                        downloadProgressText = ""
                    )
                    refreshStats()
                }
            }
        }
    }

    suspend fun clearOfflineVideos(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            syncMutex.withLock {
                deleteDirectoryContents(offlineDir)
                refreshStats()
            }
        }
    }

    private fun downloadSingleVideo(url: String, destFile: File): Boolean {
        if (!url.startsWith("https://")) return false
        val tempFile = File(offlineDir, "${destFile.name}.tmp")
        return try {
            val request = Request.Builder().url(url).get().build()
            downloadClient.newCall(request).execute().use { res ->
                if (!res.isSuccessful) return false
                val body = res.body ?: return false
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            if (tempFile.exists() && tempFile.length() > 0L) {
                if (destFile.exists()) destFile.delete()
                tempFile.renameTo(destFile)
            } else {
                tempFile.delete()
                false
            }
        } catch (_: Exception) {
            tempFile.delete()
            false
        }
    }

    private fun safeFileKey(id: String): String =
        id.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    private fun pruneUnusedFiles(keepPaths: Set<String>) {
        offlineDir.listFiles()?.forEach { file ->
            if (file.name != indexFile.name && file.absolutePath !in keepPaths) {
                file.delete()
            }
        }
    }

    private fun readRecords(): List<OfflineVideoRecord> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<OfflineVideoRecord>>(indexFile.readText())
        }.getOrDefault(emptyList())
    }

    private fun writeRecords(records: List<OfflineVideoRecord>) {
        if (!offlineDir.exists()) offlineDir.mkdirs()
        runCatching {
            indexFile.writeText(json.encodeToString(records))
        }
    }

    private fun calculateDirectorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var total = 0L
        dir.listFiles()?.forEach { child ->
            total += if (child.isDirectory) calculateDirectorySize(child) else child.length()
        }
        return total
    }

    private fun deleteDirectoryContents(dir: File?) {
        if (dir == null || !dir.exists()) return
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                deleteDirectoryContents(child)
            }
            child.delete()
        }
    }
}

fun formatStorageSizePtBr(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    val ptBr = Locale.forLanguageTag("pt-BR")
    return when {
        gb >= 1.0 -> String.format(ptBr, "%.2f GB", gb)
        mb >= 0.1 -> String.format(ptBr, "%.1f MB", mb)
        else -> String.format(ptBr, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}
