package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.local.CommentEntity
import com.example.data.local.FollowEntity
import com.example.data.local.MessageEntity
import com.example.data.local.OfflineStorageManager
import com.example.data.local.OfflineStorageSnapshot
import com.example.data.local.ReportEntity
import com.example.data.local.SessionStore
import com.example.data.local.SupabaseSession
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import com.example.data.remote.PerfilUpdateRequest
import com.example.data.remote.R2UploadService
import com.example.data.remote.SupabaseService
import com.example.data.remote.VideoInsertRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed class AuthResult {
    data class Success(val userId: String, val message: String) : AuthResult()
    data class EmailConfirmationRequired(val message: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

data class VideoPickMetadata(
    val localFilePath: String,
    val previewUri: String,
    val posterUri: String,
    val sizeMB: Int,
    val durationSeconds: Long,
    val displayName: String
)

data class SupabaseSnapshot(
    val users: List<UserEntity> = emptyList(),
    val videos: List<VideoEntity> = emptyList(),
    val follows: List<FollowEntity> = emptyList(),
    val likedVideoIds: Set<String> = emptySet(),
    val savedVideoIds: Set<String> = emptySet(),
    val comments: List<CommentEntity> = emptyList(),
    val reports: List<ReportEntity> = emptyList(),
    val messages: List<MessageEntity> = emptyList()
)

class LezonRepository(
    private val context: Context,
    private val sessionStore: SessionStore,
    private val supabase: SupabaseService = SupabaseService(sessionStore),
    private val r2UploadService: R2UploadService = R2UploadService(),
    private val offlineStorage: OfflineStorageManager = OfflineStorageManager(context)
) {
    companion object {
        const val SAMPLE_VIDEO_URL =
            "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4"
    }

    val isSupabaseConfigured: Boolean
        get() = supabase.isConfigured

    val isR2SignerConfigured: Boolean
        get() = r2UploadService.isSignerConfigured

    val sessionFlow: Flow<SupabaseSession?> = sessionStore.sessionFlow

    val offlineState: StateFlow<OfflineStorageSnapshot> = offlineStorage.state

    private val _snapshot = MutableStateFlow(SupabaseSnapshot())
    val snapshot: StateFlow<SupabaseSnapshot> = _snapshot.asStateFlow()

    suspend fun refreshAll(): Result<Unit> = runCatching {
        offlineStorage.refreshStats()
        val token = supabase.getValidAccessToken()
        if (token == null) {
            if (_snapshot.value.videos.isEmpty() && offlineStorage.state.value.offlineVideos.isNotEmpty()) {
                _snapshot.value = _snapshot.value.copy(
                    videos = offlineStorage.state.value.offlineVideos
                )
            }
            error("Sessão expirada. Entre novamente na sua conta.")
        }
        val session = sessionStore.sessionFlow.firstOrNull()
            ?: error("Sessão não encontrada.")
        val sessionUserId = session.userId

        val previous = _snapshot.value

        val (
            perfisRes,
            adminIdsRes,
            videosRes,
            curtidasRes,
            comentariosRes,
            seguidoresRes,
            salvosRes,
            mensagensRes,
            denunciasRes
        ) = coroutineScope {
            val perfisDef = async { runCatching { supabase.fetchPerfis(token) } }
            val adminsDef = async { runCatching { supabase.fetchAdminIds(token) } }
            val videosDef = async { runCatching { supabase.fetchVideos(token) } }
            val curtidasDef = async { runCatching { supabase.fetchCurtidas(token) } }
            val comentariosDef = async { runCatching { supabase.fetchComentarios(token) } }
            val seguidoresDef = async { runCatching { supabase.fetchSeguidores(token) } }
            val salvosDef = async { runCatching { supabase.fetchVideosSalvos(sessionUserId, token) } }
            val mensagensDef = async { runCatching { supabase.fetchMensagens(sessionUserId, token) } }
            val denunciasDef = async { runCatching { supabase.fetchDenuncias(token) } }
            RefreshResults(
                perfis = perfisDef.await(),
                adminIds = adminsDef.await(),
                videos = videosDef.await(),
                curtidas = curtidasDef.await(),
                comentarios = comentariosDef.await(),
                seguidores = seguidoresDef.await(),
                salvos = salvosDef.await(),
                mensagens = mensagensDef.await(),
                denuncias = denunciasDef.await()
            )
        }

        val adminIds = adminIdsRes.getOrDefault(
            previous.users.filter { it.role == "admin" }.map { it.id }.toSet()
        )

        var perfis = perfisRes.getOrNull()
        if (perfis != null && perfis.none { it.id == sessionUserId } && session.email.isNotBlank()) {
            runCatching {
                supabase.ensurePerfilExists(
                    userId = sessionUserId,
                    name = session.email.substringBefore("@").ifBlank { "Usuário" },
                    username = supabase.buildSafeUsername(session.email, sessionUserId),
                    city = "Portel/PA",
                    accessToken = token
                )
            }
            perfis = runCatching { supabase.fetchPerfis(token) }.getOrNull() ?: perfis
        }

        val mappedUsers = perfis?.map { dto ->
            UserEntity(
                id = dto.id,
                name = dto.nome,
                username = dto.usuario,
                fotoUrl = dto.fotoUrl,
                bio = dto.bio,
                city = dto.cidade,
                color = dto.corAvatar,
                role = if (dto.id in adminIds) "admin" else "user",
                blocked = dto.bloqueado,
                verified = dto.verificado
            )
        } ?: previous.users

        val currentPerfil = mappedUsers.firstOrNull { it.id == sessionUserId }
        if (currentPerfil?.blocked == true) {
            supabase.signOut()
            _snapshot.value = SupabaseSnapshot()
            error("Esta conta foi bloqueada pelo administrador.")
        }

        val curtidas = curtidasRes.getOrNull()
        val likesCountByVideo = curtidas?.groupingBy { it.videoId }?.eachCount()
        val mappedVideos = videosRes.getOrNull()?.map { dto ->
            VideoEntity(
                id = dto.id,
                authorId = dto.donoId,
                videoUri = dto.videoUrl,
                posterUri = dto.capaUrl,
                caption = dto.legenda,
                hashtags = dto.hashtags,
                audio = dto.audio,
                visibility = dto.visibilidade,
                likes = likesCountByVideo?.get(dto.id)
                    ?: previous.videos.firstOrNull { it.id == dto.id }?.likes
                    ?: 0,
                shares = dto.compartilhamentos,
                sizeMB = dto.tamanhoMb,
                createdAt = dto.criadoEm,
                filterSaturate = dto.filtroSaturacao,
                filterBrightness = dto.filtroBrilho,
                filterContrast = dto.filtroContraste,
                overlayText = dto.textoSobreVideo,
                sticker = dto.adesivo,
                removed = dto.removido
            )
        } ?: previous.videos.ifEmpty { offlineStorage.state.value.offlineVideos }

        _snapshot.value = SupabaseSnapshot(
            users = mappedUsers,
            videos = mappedVideos,
            follows = seguidoresRes.getOrNull()?.map {
                FollowEntity(it.seguidorId, it.seguidoId)
            } ?: previous.follows,
            likedVideoIds = curtidas
                ?.filter { it.usuarioId == sessionUserId }
                ?.map { it.videoId }
                ?.toSet()
                ?: previous.likedVideoIds,
            savedVideoIds = salvosRes.getOrNull()
                ?.map { it.videoId }
                ?.toSet()
                ?: previous.savedVideoIds,
            comments = comentariosRes.getOrNull()?.map {
                CommentEntity(
                    id = it.id,
                    videoId = it.videoId,
                    authorId = it.autorId,
                    text = it.texto,
                    createdAt = it.criadoEm
                )
            } ?: previous.comments,
            reports = denunciasRes.getOrNull()?.map {
                ReportEntity(
                    id = it.id,
                    videoId = it.videoId,
                    reporterId = it.denuncianteId,
                    reason = it.motivo,
                    details = it.detalhes,
                    status = it.status,
                    createdAt = it.criadoEm
                )
            } ?: previous.reports,
            messages = mensagensRes.getOrNull()?.map {
                MessageEntity(
                    id = it.id,
                    senderId = it.remetenteId,
                    receiverId = it.destinatarioId,
                    text = it.texto,
                    read = it.lida,
                    createdAt = it.criadoEm
                )
            } ?: previous.messages
        )
    }

    suspend fun login(email: String, password: String): AuthResult {
        return try {
            val cleanEmail = email.trim().lowercase()
            if (cleanEmail.isBlank() || password.isBlank()) {
                return AuthResult.Error("Preencha e-mail e senha.")
            }
            val session = supabase.signInWithPassword(cleanEmail, password)
            val refreshOutcome = refreshAll()
            val refreshErr = refreshOutcome.exceptionOrNull()
            if (refreshErr?.message?.contains("bloqueada", ignoreCase = true) == true) {
                return AuthResult.Error(refreshErr.message!!)
            }
            val nome = _snapshot.value.users.firstOrNull { it.id == session.userId }?.name
                ?.takeIf { it.isNotBlank() }
                ?: cleanEmail.substringBefore("@").ifBlank { "usuário" }
            AuthResult.Success(
                userId = session.userId,
                message = "Bem-vindo de volta, $nome! 👋"
            )
        } catch (e: Exception) {
            AuthResult.Error(
                com.example.util.LezonErrorMapper.toFriendlyMessage(
                    e,
                    "Não foi possível entrar agora. Confira seus dados e tente novamente."
                )
            )
        }
    }

    suspend fun register(
        name: String,
        username: String,
        city: String,
        email: String,
        password: String
    ): AuthResult {
        val cleanName = name.trim()
        val cleanUsername = username.trim().lowercase().removePrefix("@")
        val cleanCity = city.trim().ifBlank { "Portel/PA" }
        val cleanEmail = email.trim().lowercase()

        if (cleanName.isBlank()) return AuthResult.Error("Informe seu nome.")
        if (!cleanUsername.matches(Regex("[a-z0-9._]{2,24}"))) {
            return AuthResult.Error("Use apenas letras, números, ponto ou _ no @usuário.")
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return AuthResult.Error("Informe um e-mail válido.")
        }
        if (password.length < 6) {
            return AuthResult.Error("A senha precisa ter pelo menos 6 caracteres.")
        }

        return try {
            val (session, needsEmailConfirmation) = supabase.signUp(
                name = cleanName,
                username = cleanUsername,
                city = cleanCity,
                email = cleanEmail,
                password = password
            )
            if (needsEmailConfirmation || session == null) {
                AuthResult.EmailConfirmationRequired(
                    "Conta criada! Enviamos um link de confirmação para $cleanEmail."
                )
            } else {
                refreshAll()
                AuthResult.Success(
                    userId = session.userId,
                    message = "Conta criada! Seu @$cleanUsername é seu, sem depender do chip 🎉"
                )
            }
        } catch (e: Exception) {
            AuthResult.Error(
                com.example.util.LezonErrorMapper.toFriendlyMessage(
                    e,
                    "Não foi possível criar a conta agora. Tente novamente."
                )
            )
        }
    }

    suspend fun recoverPassword(email: String): Result<Unit> = runCatching {
        val clean = email.trim().lowercase()
        require(
            clean.isNotBlank() &&
                android.util.Patterns.EMAIL_ADDRESS.matcher(clean).matches()
        ) {
            "Informe um e-mail válido."
        }
        supabase.recoverPassword(clean)
    }

    suspend fun logout() {
        supabase.signOut()
        _snapshot.value = SupabaseSnapshot()
    }

    suspend fun updateProfile(
        userId: String,
        name: String,
        username: String,
        city: String,
        photoUrl: String,
        bio: String,
        color: String
    ): Result<Unit> = runCatching {
        val cleanName = name.trim()
        val cleanUsername = username.trim().lowercase().removePrefix("@")
        val cleanCity = city.trim().ifBlank { "Portel/PA" }
        require(cleanName.isNotBlank()) { "Informe seu nome." }
        require(cleanUsername.matches(Regex("[a-z0-9._]{2,24}"))) {
            "Use apenas letras, números, ponto ou _ no @usuário."
        }
        val cleanPhoto = photoUrl.trim()
        require(cleanPhoto.isEmpty() || cleanPhoto.startsWith("https://")) {
            "A URL da foto deve começar com https://"
        }

        val token = supabase.getValidAccessToken()
            ?: error("Sessão expirada. Entre novamente.")
        supabase.updatePerfil(
            userId = userId,
            request = PerfilUpdateRequest(
                nome = cleanName,
                usuario = cleanUsername,
                fotoUrl = cleanPhoto,
                corAvatar = color,
                bio = bio.trim(),
                cidade = cleanCity
            ),
            accessToken = token
        )
        refreshAll().getOrThrow()
    }

    suspend fun toggleLike(userId: String, videoId: String): Result<Unit> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        val currentlyLiked = videoId in _snapshot.value.likedVideoIds
        if (currentlyLiked) {
            supabase.unlikeVideo(videoId, userId, token)
        } else {
            supabase.likeVideo(videoId, userId, token)
        }
        refreshAll().getOrThrow()
    }

    suspend fun toggleSave(userId: String, videoId: String): Result<Boolean> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        val currentlySaved = videoId in _snapshot.value.savedVideoIds
        if (currentlySaved) {
            supabase.unsaveVideo(videoId, userId, token)
        } else {
            supabase.saveVideo(videoId, userId, token)
        }
        refreshAll().getOrThrow()
        !currentlySaved
    }

    suspend fun incrementShare(videoId: String): Result<Unit> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        supabase.incrementShare(videoId, token)
        refreshAll().getOrThrow()
    }

    suspend fun toggleFollow(followerId: String, targetUserId: String): Result<Boolean> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        val currentlyFollowing = _snapshot.value.follows.any {
            it.followerId == followerId && it.followingId == targetUserId
        }
        if (currentlyFollowing) {
            supabase.unfollow(followerId, targetUserId, token)
        } else {
            supabase.follow(followerId, targetUserId, token)
        }
        refreshAll().getOrThrow()
        !currentlyFollowing
    }

    suspend fun addComment(videoId: String, authorId: String, text: String): Result<Unit> = runCatching {
        val clean = text.trim()
        if (clean.isBlank()) return@runCatching
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        supabase.addComment(videoId, authorId, clean, token)
        refreshAll().getOrThrow()
    }

    suspend fun submitReport(
        videoId: String,
        reporterId: String,
        reason: String,
        details: String
    ): Result<Unit> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        supabase.submitReport(videoId, reporterId, reason, details.trim(), token)
        refreshAll().getOrThrow()
    }

    suspend fun copyPickedVideoToAppStorage(uri: Uri): Result<VideoPickMetadata> =
        withContext(Dispatchers.IO) {
            runCatching {
                val videosDir = File(context.filesDir, "videos").apply { mkdirs() }
                val thumbsDir = File(context.filesDir, "thumbs").apply { mkdirs() }
                val videoId = "vid_${System.currentTimeMillis()}"
                val destFile = File(videosDir, "$videoId.mp4")

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Não foi possível abrir o vídeo selecionado.")

                val sizeBytes = destFile.length()
                val sizeMB = ((sizeBytes / (1024 * 1024)).toInt()).coerceAtLeast(1)

                var durationSeconds = 0L
                var posterUri = ""
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(destFile.absolutePath)
                    val durationMs = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_DURATION
                    )?.toLongOrNull() ?: 0L
                    durationSeconds = durationMs / 1000L
                    val frame = retriever.getFrameAtTime(
                        500_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    ) ?: retriever.frameAtTime
                    if (frame != null) {
                        val thumbFile = File(thumbsDir, "$videoId.jpg")
                        FileOutputStream(thumbFile).use { out ->
                            frame.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        }
                        frame.recycle()
                        posterUri = Uri.fromFile(thumbFile).toString()
                    }
                } catch (_: Exception) {
                    // Thumbnail opcional
                } finally {
                    retriever.release()
                }

                VideoPickMetadata(
                    localFilePath = destFile.absolutePath,
                    previewUri = Uri.fromFile(destFile).toString(),
                    posterUri = posterUri,
                    sizeMB = sizeMB,
                    durationSeconds = durationSeconds,
                    displayName = destFile.name
                )
            }
        }

    /** Lê tamanho, duração e capa de um vídeo já gravado no armazenamento do app. */
    suspend fun inspectLocalVideo(filePath: String): Result<VideoPickMetadata> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(filePath)
                require(file.exists() && file.length() > 0) { "Vídeo gravado não encontrado." }
                val thumbsDir = File(context.filesDir, "thumbs").apply { mkdirs() }
                val sizeMB = ((file.length() / (1024 * 1024)).toInt()).coerceAtLeast(1)
                var durationSeconds = 0L
                var posterUri = ""
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    val durationMs = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_DURATION
                    )?.toLongOrNull() ?: 0L
                    durationSeconds = durationMs / 1000L
                    val frame = retriever.getFrameAtTime(
                        500_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    ) ?: retriever.frameAtTime
                    if (frame != null) {
                        val thumbFile = File(thumbsDir, "${file.nameWithoutExtension}.jpg")
                        FileOutputStream(thumbFile).use { out ->
                            frame.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        }
                        frame.recycle()
                        posterUri = Uri.fromFile(thumbFile).toString()
                    }
                } catch (_: Exception) {
                    // Capa opcional
                } finally {
                    retriever.release()
                }
                VideoPickMetadata(
                    localFilePath = file.absolutePath,
                    previewUri = Uri.fromFile(file).toString(),
                    posterUri = posterUri,
                    sizeMB = sizeMB,
                    durationSeconds = durationSeconds,
                    displayName = file.name
                )
            }
        }

    suspend fun publishVideo(
        authorId: String,
        localFilePath: String,
        remoteVideoUrl: String,
        r2SignedPutUrl: String,
        r2PublicUrl: String,
        captionInput: String,
        hashtagsInput: String,
        overlayText: String,
        sticker: String,
        filterSaturate: Int,
        filterBrightness: Int,
        filterContrast: Int,
        audio: String,
        visibility: String,
        sizeMB: Int
    ): Result<VideoEntity> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")

        val finalVideoUrl = when {
            localFilePath.isNotBlank() -> {
                val file = File(localFilePath)
                when {
                    r2UploadService.isSignerConfigured -> {
                        r2UploadService.requestSignedUrlAndUpload(
                            localFile = file,
                            contentType = "video/mp4",
                            supabaseAccessToken = token
                        ).getOrThrow().publicVideoUrl
                    }
                    r2SignedPutUrl.isNotBlank() -> {
                        r2UploadService.uploadToSignedUrl(
                            localFile = file,
                            signedPutUrl = r2SignedPutUrl,
                            publicVideoUrl = r2PublicUrl,
                            contentType = "video/mp4"
                        ).getOrThrow().publicVideoUrl
                    }
                    else -> {
                        error(
                            "Configure R2_SIGN_ENDPOINT nos Segredos ou informe uma URL assinada do Cloudflare R2 para enviar o vídeo."
                        )
                    }
                }
            }
            remoteVideoUrl.startsWith("https://") -> remoteVideoUrl
            else -> error("Escolha um vídeo ou use o vídeo de exemplo.")
        }

        val caption = captionInput.trim().ifBlank { "Novo vídeo na LEZON 📍 Portel/PA" }
        val tags = hashtagsInput.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .take(8)
            .ifEmpty { listOf("#Portel", "#LEZON") }

        val inserted = supabase.insertVideo(
            request = VideoInsertRequest(
                donoId = authorId,
                legenda = caption,
                hashtags = tags,
                videoUrl = finalVideoUrl,
                capaUrl = "",
                audio = audio,
                visibilidade = visibility,
                textoSobreVideo = overlayText.trim(),
                adesivo = sticker,
                filtroSaturacao = filterSaturate,
                filtroBrilho = filterBrightness,
                filtroContraste = filterContrast,
                tamanhoMb = sizeMB
            ),
            accessToken = token
        )
        refreshAll().getOrThrow()

        VideoEntity(
            id = inserted.id,
            authorId = inserted.donoId,
            videoUri = inserted.videoUrl,
            posterUri = inserted.capaUrl,
            caption = inserted.legenda,
            hashtags = inserted.hashtags,
            audio = inserted.audio,
            visibility = inserted.visibilidade,
            likes = 0,
            shares = inserted.compartilhamentos,
            sizeMB = inserted.tamanhoMb,
            createdAt = inserted.criadoEm,
            filterSaturate = inserted.filtroSaturacao,
            filterBrightness = inserted.filtroBrilho,
            filterContrast = inserted.filtroContraste,
            overlayText = inserted.textoSobreVideo,
            sticker = inserted.adesivo,
            removed = inserted.removido
        )
    }

    suspend fun sendMessage(senderId: String, receiverId: String, text: String): Result<Unit> =
        runCatching {
            val clean = text.trim()
            if (clean.isBlank()) return@runCatching
            val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
            supabase.sendMessage(senderId, receiverId, clean, token)
            refreshAll().getOrThrow()
        }

    suspend fun markConversationRead(partnerId: String, currentUserId: String) {
        runCatching {
            val hasUnread = _snapshot.value.messages.any {
                it.senderId == partnerId && it.receiverId == currentUserId && !it.read
            }
            if (!hasUnread) return
            val token = supabase.getValidAccessToken() ?: return
            supabase.markMessagesRead(partnerId, currentUserId, token)
            refreshAll()
        }
    }

    suspend fun toggleBlockUser(userId: String): Result<UserEntity> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        val current = _snapshot.value.users.firstOrNull { it.id == userId }
            ?: error("Usuário não encontrado.")
        val updated = supabase.setPerfilBloqueado(userId, !current.blocked, token)
        refreshAll().getOrThrow()
        current.copy(blocked = updated.bloqueado)
    }

    suspend fun toggleVerifyUser(userId: String): Result<UserEntity> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        val current = _snapshot.value.users.firstOrNull { it.id == userId }
            ?: error("Usuário não encontrado.")
        val updated = supabase.setPerfilVerificado(userId, !current.verified, token)
        refreshAll().getOrThrow()
        current.copy(verified = updated.verificado)
    }

    suspend fun resolveReportKeepVideo(reportId: String): Result<Unit> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        supabase.resolveReport(reportId, token)
        refreshAll().getOrThrow()
    }

    suspend fun removeVideo(videoId: String): Result<Unit> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        supabase.markVideoRemoved(videoId, token)
        refreshAll().getOrThrow()
    }

    suspend fun removeReportedVideo(reportId: String, videoId: String): Result<Unit> = runCatching {
        val token = supabase.getValidAccessToken() ?: error("Sessão expirada.")
        supabase.resolveReport(reportId, token)
        supabase.markVideoRemoved(videoId, token)
        refreshAll().getOrThrow()
    }

    suspend fun refreshStorageStats() {
        offlineStorage.refreshStats()
        if (_snapshot.value.videos.isEmpty() && offlineStorage.state.value.offlineVideos.isNotEmpty()) {
            _snapshot.value = _snapshot.value.copy(videos = offlineStorage.state.value.offlineVideos)
        }
    }

    suspend fun clearAppCache(): Result<Long> = offlineStorage.clearAppCache()

    suspend fun setOfflineTargetCount(count: Int) {
        offlineStorage.setOfflineTargetCount(count)
    }

    suspend fun setAutoDownloadOnWifi(enabled: Boolean) {
        offlineStorage.setAutoDownloadOnWifi(enabled)
    }

    suspend fun setDefaultVideoVisibility(visibility: String) {
        offlineStorage.setDefaultVideoVisibility(visibility)
    }

    suspend fun setNotifyUnreadMessages(enabled: Boolean) {
        offlineStorage.setNotifyUnreadMessages(enabled)
    }

    suspend fun setNotifyAppUpdates(enabled: Boolean) {
        offlineStorage.setNotifyAppUpdates(enabled)
    }

    suspend fun downloadOfflineVideosNow(videos: List<VideoEntity>): Result<Int> =
        offlineStorage.downloadVideos(videos, forceDownload = true)

    suspend fun clearOfflineVideos(): Result<Unit> = offlineStorage.clearOfflineVideos()

    suspend fun maybeAutoDownloadOnWifi() {
        val currentVideos = _snapshot.value.videos.filter { !it.removed && it.visibility == "public" }
        offlineStorage.maybeAutoDownloadOnWifi(currentVideos)
    }
}

private data class RefreshResults(
    val perfis: Result<List<com.example.data.remote.PerfilDto>>,
    val adminIds: Result<Set<String>>,
    val videos: Result<List<com.example.data.remote.VideoDto>>,
    val curtidas: Result<List<com.example.data.remote.CurtidaDto>>,
    val comentarios: Result<List<com.example.data.remote.ComentarioDto>>,
    val seguidores: Result<List<com.example.data.remote.SeguidorDto>>,
    val salvos: Result<List<com.example.data.remote.VideoSalvoDto>>,
    val mensagens: Result<List<com.example.data.remote.MensagemDto>>,
    val denuncias: Result<List<com.example.data.remote.DenunciaDto>>
)
