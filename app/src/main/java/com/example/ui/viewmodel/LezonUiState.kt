package com.example.ui.viewmodel

import com.example.data.local.CommentEntity
import com.example.data.local.ConversationSummary
import com.example.data.local.FollowEntity
import com.example.data.local.MessageEntity
import com.example.data.local.OfflineStorageSnapshot
import com.example.data.local.ReportEntity
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import com.example.data.remote.AppVersionInfo
import kotlin.math.roundToInt

enum class FeedTab {
    FOLLOWING,
    FOR_YOU
}

enum class ProfileTab {
    VIDEOS,
    SAVED
}

data class CreateVideoDraft(
    val localFilePath: String = "",
    val previewUri: String = "",
    val remoteVideoUrl: String = "",
    val posterUri: String = "",
    val r2SignedPutUrl: String = "",
    val r2PublicUrl: String = "",
    val isSampleVideo: Boolean = false,
    val fileHint: String = "Os arquivos de vídeo vão para o Cloudflare R2. No Supabase fica apenas o endereço.",
    val sizeMB: Int = 18,
    val caption: String = "",
    val hashtags: String = "",
    val overlayText: String = "",
    val sticker: String = "",
    val filterSaturate: Int = 100,
    val filterBrightness: Int = 100,
    val filterContrast: Int = 100,
    val audio: String = "Áudio original do vídeo",
    val visibility: String = "public",
    val isProcessingPick: Boolean = false,
    val isPublishing: Boolean = false
)

data class PublishUploadState(
    val progress: Float? = null,
    val stage: String = "Enviando o vídeo",
    val thumbnailUri: String = "",
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

data class ApkShareDownloadState(
    val isDownloading: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L
) {
    val progress: Float?
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
}

data class LezonUiState(
    val isReady: Boolean = false,
    val isSupabaseConfigured: Boolean = false,
    val isR2SignerConfigured: Boolean = false,
    val isAuthLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isInitialSyncing: Boolean = false,
    val loadErrorMessage: String? = null,
    val currentUserId: String = "",
    val sessionEmail: String = "",
    val users: List<UserEntity> = emptyList(),
    val videos: List<VideoEntity> = emptyList(),
    val follows: List<FollowEntity> = emptyList(),
    val likedVideoIds: Set<String> = emptySet(),
    val savedVideoIds: Set<String> = emptySet(),
    val comments: List<CommentEntity> = emptyList(),
    val reports: List<ReportEntity> = emptyList(),
    val messages: List<MessageEntity> = emptyList(),
    val feedTab: FeedTab = FeedTab.FOR_YOU,
    val profileTab: ProfileTab = ProfileTab.VIDEOS,
    val searchQuery: String = "",
    val activePartnerId: String? = null,
    val commentsSheetVideoId: String? = null,
    val reportModalVideoId: String? = null,
    val isEditProfileOpen: Boolean = false,
    val jumpToVideoId: String? = null,
    val createDraft: CreateVideoDraft = CreateVideoDraft(),
    val offlineStorage: OfflineStorageSnapshot = OfflineStorageSnapshot(),
    val apkShareDownload: ApkShareDownloadState = ApkShareDownloadState(),
    val publishUpload: PublishUploadState? = null,
    val availableUpdate: AppVersionInfo? = null,
    val isUpdateDismissedInSession: Boolean = false,
    val toastMessage: String? = null
) {
    val visibleUpdateNotice: AppVersionInfo?
        get() {
            val info = availableUpdate ?: return null
            if (info.obrigatoria) return info
            if (!offlineStorage.notifyAppUpdates || isUpdateDismissedInSession) return null
            return info
        }
    val currentUser: UserEntity?
        get() {
            if (currentUserId.isBlank()) return null
            return users.firstOrNull { it.id == currentUserId } ?: UserEntity(
                id = currentUserId,
                name = sessionEmail.substringBefore("@").ifBlank { "Usuário LEZON" },
                username = sessionEmail.substringBefore("@")
                    .lowercase()
                    .replace(Regex("[^a-z0-9._]"), "")
                    .ifBlank { "usuario" },
                email = sessionEmail,
                bio = "",
                city = "Portel/PA",
                color = "purple",
                role = "user",
                blocked = false,
                verified = false
            )
        }

    val isAuthenticated: Boolean
        get() = currentUserId.isNotBlank() && users.firstOrNull { it.id == currentUserId }?.blocked != true

    val conversations: List<ConversationSummary>
        get() {
            if (currentUserId.isBlank()) return emptyList()
            val grouped = messages.groupBy { msg ->
                if (msg.senderId == currentUserId) msg.receiverId else msg.senderId
            }
            return grouped.map { (partnerId, msgs) ->
                val last = msgs.last()
                val unread = msgs.count { it.senderId == partnerId && it.receiverId == currentUserId && !it.read }
                ConversationSummary(
                    partnerId = partnerId,
                    partner = userById(partnerId),
                    lastMessageText = last.text,
                    lastCreatedAt = last.createdAt,
                    unreadCount = unread
                )
            }.sortedByDescending { it.lastCreatedAt }
        }

    val totalUnreadMessages: Int
        get() = conversations.sumOf { it.unreadCount }

    val visibleUnreadMessagesCount: Int
        get() = if (offlineStorage.notifyUnreadMessages) totalUnreadMessages else 0

    fun userById(id: String): UserEntity {
        return users.firstOrNull { it.id == id } ?: UserEntity(
            id = id,
            name = "Usuário",
            username = "usuario",
            bio = "",
            city = "Portel/PA",
            color = "purple",
            role = "user",
            blocked = false,
            verified = false
        )
    }

    fun isFollowing(targetUserId: String): Boolean {
        return follows.any { it.followerId == currentUserId && it.followingId == targetUserId }
    }

    fun followerCount(userId: String): Int {
        return follows.count { it.followingId == userId }
    }

    fun followingCount(userId: String): Int {
        return follows.count { it.followerId == userId }
    }

    fun userLikes(userId: String): Int {
        return videos.filter { it.authorId == userId && !it.removed }.sumOf { it.likes }
    }

    fun commentCount(videoId: String): Int {
        return comments.count { it.videoId == videoId }
    }

    fun visibleFeedVideos(preferOffline: Boolean = true): List<VideoEntity> {
        val localUris = offlineStorage.offlineLocalUris
        return videos.filter { video ->
            val author = userById(video.authorId)
            if (video.removed || author.blocked) return@filter false
            if (video.visibility == "private" && video.authorId != currentUserId) return@filter false
            if (video.visibility == "followers" && video.authorId != currentUserId && !isFollowing(video.authorId)) return@filter false
            if (feedTab == FeedTab.FOLLOWING && video.authorId != currentUserId && !isFollowing(video.authorId)) return@filter false
            true
        }.map { video ->
            val offlineUri = if (preferOffline) localUris[video.id] else null
            if (!offlineUri.isNullOrBlank()) video.copy(videoUri = offlineUri) else video
        }
    }

    fun estimatedOfflineOptionMb(optionCount: Int): Int {
        val sizedVideos = videos.filter { !it.removed && it.sizeMB > 1 }
        val avgMb = if (sizedVideos.isNotEmpty()) {
            sizedVideos.map { it.sizeMB }.average().roundToInt().coerceIn(5, 35)
        } else {
            15
        }
        return avgMb * optionCount
    }

    fun trendingHashtags(): List<String> {
        val counts = mutableMapOf<String, Int>()
        videos.filter { !it.removed }.forEach { video ->
            video.hashtags.forEach { tag ->
                counts[tag] = (counts[tag] ?: 0) + 1
            }
        }
        return counts.entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key }
    }

    fun discoverTrendingVideos(): List<VideoEntity> {
        return videos.filter { video ->
            !video.removed && !userById(video.authorId).blocked && video.visibility == "public"
        }.sortedByDescending { it.likes }
    }
}
