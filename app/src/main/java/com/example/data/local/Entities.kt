package com.example.data.local

data class UserEntity(
    val id: String,
    val name: String,
    val username: String,
    val email: String = "",
    val fotoUrl: String = "",
    val bio: String = "",
    val city: String = "Portel/PA",
    val color: String = "lime",
    val role: String = "user",
    val blocked: Boolean = false,
    val verified: Boolean = false
)

data class VideoEntity(
    val id: String,
    val authorId: String,
    val videoUri: String,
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
    val sticker: String = "",
    val removed: Boolean = false
)

data class FollowEntity(
    val followerId: String,
    val followingId: String
)

data class CommentEntity(
    val id: String,
    val videoId: String,
    val authorId: String,
    val text: String,
    val createdAt: String
)

data class ReportEntity(
    val id: String,
    val videoId: String,
    val reporterId: String,
    val reason: String,
    val details: String,
    val status: String,
    val createdAt: String
)

data class MessageEntity(
    val id: String,
    val senderId: String,
    val receiverId: String,
    val text: String,
    val read: Boolean,
    val createdAt: String
)

data class ConversationSummary(
    val partnerId: String,
    val partner: UserEntity,
    val lastMessageText: String,
    val lastCreatedAt: String,
    val unreadCount: Int
)
