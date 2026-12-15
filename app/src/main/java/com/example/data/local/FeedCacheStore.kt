package com.example.data.local

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Cache local só de conteúdo público, para o feed abrir instantâneo. */
class FeedCacheStore(private val context: Context) {
    private val file: File get() = File(context.filesDir, "lezon_feed_cache.json")

    data class CachedFeed(
        val users: List<UserEntity>,
        val videos: List<VideoEntity>,
        val comments: List<CommentEntity>,
        val follows: List<FollowEntity>
    )

    suspend fun load(): CachedFeed? = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists() || file.length() == 0L) return@runCatching null
            val root = JSONObject(file.readText())
            val users = root.optJSONArray("users").objects().map {
                UserEntity(
                    id = it.optString("id"), name = it.optString("name"),
                    username = it.optString("username"), fotoUrl = it.optString("fotoUrl"),
                    bio = it.optString("bio"), city = it.optString("city", "Portel/PA"),
                    color = it.optString("color", "purple"), role = it.optString("role", "user"),
                    blocked = it.optBoolean("blocked"), verified = it.optBoolean("verified")
                )
            }.filter { it.id.isNotBlank() }
            val videos = root.optJSONArray("videos").objects().map {
                VideoEntity(
                    id = it.optString("id"), authorId = it.optString("authorId"),
                    videoUri = it.optString("videoUri"), posterUri = it.optString("posterUri"),
                    caption = it.optString("caption"),
                    hashtags = it.optJSONArray("hashtags").strings(),
                    audio = it.optString("audio", "Áudio original do vídeo"),
                    visibility = "public", likes = it.optInt("likes"), shares = it.optInt("shares"),
                    sizeMB = it.optInt("sizeMB"), createdAt = it.optString("createdAt"),
                    filterSaturate = it.optInt("filterSaturate", 100),
                    filterBrightness = it.optInt("filterBrightness", 100),
                    filterContrast = it.optInt("filterContrast", 100),
                    overlayText = it.optString("overlayText"), sticker = it.optString("sticker"),
                    removed = false
                )
            }.filter { it.id.isNotBlank() && it.videoUri.startsWith("https://") }
            val comments = root.optJSONArray("comments").objects().map {
                CommentEntity(it.optString("id"), it.optString("videoId"), it.optString("authorId"),
                    it.optString("text"), it.optString("createdAt"))
            }.filter { it.id.isNotBlank() }
            val follows = root.optJSONArray("follows").objects().map {
                FollowEntity(it.optString("followerId"), it.optString("followingId"))
            }.filter { it.followerId.isNotBlank() && it.followingId.isNotBlank() }
            if (videos.isEmpty() && users.isEmpty()) null else CachedFeed(users, videos, comments, follows)
        }.getOrNull()
    }

    suspend fun save(users: List<UserEntity>, videos: List<VideoEntity>,
                     comments: List<CommentEntity>, follows: List<FollowEntity>) =
        withContext(Dispatchers.IO) {
            runCatching {
                val publicVideos = videos.filter { !it.removed && it.visibility == "public" }.take(80)
                val root = JSONObject()
                root.put("users", JSONArray().apply { users.take(300).forEach { u -> put(JSONObject()
                    .put("id", u.id).put("name", u.name).put("username", u.username)
                    .put("fotoUrl", u.fotoUrl).put("bio", u.bio).put("city", u.city)
                    .put("color", u.color).put("role", u.role).put("blocked", u.blocked)
                    .put("verified", u.verified)) } })
                root.put("videos", JSONArray().apply { publicVideos.forEach { v -> put(JSONObject()
                    .put("id", v.id).put("authorId", v.authorId).put("videoUri", v.videoUri)
                    .put("posterUri", v.posterUri).put("caption", v.caption)
                    .put("hashtags", JSONArray(v.hashtags)).put("audio", v.audio)
                    .put("likes", v.likes).put("shares", v.shares).put("sizeMB", v.sizeMB)
                    .put("createdAt", v.createdAt).put("filterSaturate", v.filterSaturate)
                    .put("filterBrightness", v.filterBrightness).put("filterContrast", v.filterContrast)
                    .put("overlayText", v.overlayText).put("sticker", v.sticker)) } })
                root.put("comments", JSONArray().apply { comments.takeLast(600).forEach { c -> put(JSONObject()
                    .put("id", c.id).put("videoId", c.videoId).put("authorId", c.authorId)
                    .put("text", c.text).put("createdAt", c.createdAt)) } })
                root.put("follows", JSONArray().apply { follows.take(2000).forEach { f -> put(JSONObject()
                    .put("followerId", f.followerId).put("followingId", f.followingId)) } })
                val tmp = File(context.filesDir, "lezon_feed_cache.tmp")
                tmp.writeText(root.toString())
                if (file.exists()) file.delete()
                tmp.renameTo(file)
            }
            Unit
        }

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
}
