package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionStore
import com.example.data.local.formatStorageSizePtBr
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.AppVersionInfo
import com.example.data.repository.AuthResult
import com.example.data.repository.LezonRepository
import com.example.util.LezonErrorMapper
import com.example.util.LezonShareHelper
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LezonViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionStore = SessionStore(application)
    private val updateChecker = AppUpdateChecker(application.applicationContext)
    private val repository = LezonRepository(
        context = application.applicationContext,
        sessionStore = sessionStore
    )

    private val localUi = MutableStateFlow(
        LocalUiControls(
            isSupabaseConfigured = repository.isSupabaseConfigured,
            isR2SignerConfigured = repository.isR2SignerConfigured
        )
    )
    private var toastJob: Job? = null
    private var publishJob: Job? = null
    private var pendingPublishDraft: CreateVideoDraft? = null
    private var pendingPublishAuthorId: String = ""
    private var initialRefreshUserId: String = ""

    init {
        viewModelScope.launch {
            repository.loadCachedFeed()
            repository.refreshStorageStats()
            val defaultVis = repository.offlineState.value.defaultVideoVisibility
            localUi.update {
                it.copy(createDraft = it.createDraft.copy(visibility = defaultVis))
            }
        }
        viewModelScope.launch {
            val update = updateChecker.checkForUpdate()
            if (update != null) {
                localUi.update { it.copy(availableUpdate = update) }
            }
        }
        viewModelScope.launch {
            repository.sessionFlow.collect { session ->
                val userId = session?.userId.orEmpty()
                val email = session?.email.orEmpty()
                localUi.update {
                    it.copy(
                        currentUserId = userId,
                        sessionEmail = email,
                        isReady = true
                    )
                }
                if (
                    userId.isNotBlank() &&
                    repository.isSupabaseConfigured &&
                    initialRefreshUserId != userId
                ) {
                    initialRefreshUserId = userId
                    launch {
                        localUi.update { it.copy(isInitialSyncing = true, loadErrorMessage = null) }
                        repository.refreshAll()
                            .onSuccess {
                                localUi.update { it.copy(isInitialSyncing = false, loadErrorMessage = null) }
                                repository.maybeAutoDownloadOnWifi()
                            }
                            .onFailure { err ->
                                val msg = LezonErrorMapper.toFriendlyMessage(
                                    err,
                                    "Não foi possível carregar os vídeos agora. Verifique sua internet."
                                )
                                localUi.update {
                                    it.copy(isInitialSyncing = false, loadErrorMessage = msg)
                                }
                                if (msg.contains("bloqueada", ignoreCase = true) ||
                                    msg.contains("expirada", ignoreCase = true)
                                ) {
                                    showToast(msg)
                                }
                            }
                    }
                }
            }
        }
    }

    val uiState: StateFlow<LezonUiState> = combine(
        repository.snapshot,
        repository.offlineState,
        localUi
    ) { snapshot, offline, controls ->
        LezonUiState(
            isReady = controls.isReady,
            isSupabaseConfigured = controls.isSupabaseConfigured,
            isR2SignerConfigured = controls.isR2SignerConfigured,
            isAuthLoading = controls.isAuthLoading,
            isRefreshing = controls.isRefreshing,
            isInitialSyncing = controls.isInitialSyncing,
            loadErrorMessage = controls.loadErrorMessage,
            currentUserId = controls.currentUserId,
            sessionEmail = controls.sessionEmail,
            users = snapshot.users,
            videos = snapshot.videos,
            follows = snapshot.follows,
            likedVideoIds = snapshot.likedVideoIds,
            savedVideoIds = snapshot.savedVideoIds,
            comments = snapshot.comments,
            reports = snapshot.reports,
            messages = snapshot.messages,
            feedTab = controls.feedTab,
            profileTab = controls.profileTab,
            searchQuery = controls.searchQuery,
            activePartnerId = controls.activePartnerId,
            commentsSheetVideoId = controls.commentsSheetVideoId,
            reportModalVideoId = controls.reportModalVideoId,
            isEditProfileOpen = controls.isEditProfileOpen,
            jumpToVideoId = controls.jumpToVideoId,
            createDraft = controls.createDraft,
            offlineStorage = offline,
            apkShareDownload = controls.apkShareDownload,
            publishUpload = controls.publishUpload,
            availableUpdate = controls.availableUpdate,
            isUpdateDismissedInSession = controls.isUpdateDismissedInSession,
            toastMessage = controls.toastMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LezonUiState(
            isSupabaseConfigured = repository.isSupabaseConfigured,
            isR2SignerConfigured = repository.isR2SignerConfigured
        )
    )

    fun showToast(message: String) {
        toastJob?.cancel()
        localUi.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(3500)
            localUi.update { it.copy(toastMessage = null) }
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        localUi.update { it.copy(toastMessage = null) }
    }

    fun refreshData() {
        if (!repository.isSupabaseConfigured) {
            showToast("Configure SUPABASE_URL e SUPABASE_ANON_KEY nos Segredos.")
            return
        }
        viewModelScope.launch {
            localUi.update { it.copy(isRefreshing = true, loadErrorMessage = null) }
            repository.refreshAll()
                .onSuccess {
                    localUi.update { it.copy(loadErrorMessage = null) }
                    repository.maybeAutoDownloadOnWifi()
                }
                .onFailure { err ->
                    val msg = LezonErrorMapper.toFriendlyMessage(
                        err,
                        "Não foi possível atualizar os dados agora."
                    )
                    localUi.update { it.copy(loadErrorMessage = msg) }
                    showToast(msg)
                }
            repository.refreshStorageStats()
            localUi.update { it.copy(isRefreshing = false) }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            localUi.update { it.copy(isAuthLoading = true) }
            when (val result = repository.login(email, password)) {
                is AuthResult.Success -> {
                    localUi.update {
                        it.copy(
                            currentUserId = result.userId,
                            sessionEmail = email.trim().lowercase(),
                            feedTab = FeedTab.FOR_YOU,
                            isAuthLoading = false
                        )
                    }
                    showToast(result.message)
                }
                is AuthResult.EmailConfirmationRequired -> {
                    localUi.update { it.copy(isAuthLoading = false) }
                    showToast(result.message)
                }
                is AuthResult.Error -> {
                    localUi.update { it.copy(isAuthLoading = false) }
                    showToast(result.message)
                }
            }
        }
    }

    fun register(name: String, username: String, birthDateIso: String, photoUri: String, email: String, password: String) {
        viewModelScope.launch {
            localUi.update { it.copy(isAuthLoading = true) }
            when (val result = repository.register(name, username, "Portel/PA", email, password, birthDateIso, photoUri)) {
                is AuthResult.Success -> {
                    localUi.update {
                        it.copy(
                            currentUserId = result.userId,
                            sessionEmail = email.trim().lowercase(),
                            feedTab = FeedTab.FOR_YOU,
                            isAuthLoading = false
                        )
                    }
                    showToast(result.message)
                }
                is AuthResult.EmailConfirmationRequired -> {
                    localUi.update { it.copy(isAuthLoading = false) }
                    showToast(result.message)
                }
                is AuthResult.Error -> {
                    localUi.update { it.copy(isAuthLoading = false) }
                    showToast(result.message)
                }
            }
        }
    }

    fun checkUsername(username: String, callback: (Boolean?) -> Unit) {
        viewModelScope.launch {
            repository.checkUsernameAvailable(username)
                .onSuccess { callback(it) }
                .onFailure { callback(null) }
        }
    }

    fun recoverPassword(email: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            localUi.update { it.copy(isAuthLoading = true) }
            repository.recoverPassword(email)
                .onSuccess {
                    showToast("Se esse e-mail estiver cadastrado, você vai receber um e-mail para criar uma nova senha. Verifique também o spam.")
                    onDone()
                }
                .onFailure { err ->
                    val message = err.message.orEmpty()
                    val safeMessage = when {
                        "válido" in message || "Configure" in message -> message
                        else -> "Não foi possível enviar agora. Verifique sua conexão e tente novamente."
                    }
                    showToast(safeMessage)
                }
            localUi.update { it.copy(isAuthLoading = false) }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            localUi.update {
                it.copy(
                    currentUserId = "",
                    sessionEmail = "",
                    activePartnerId = null,
                    commentsSheetVideoId = null,
                    reportModalVideoId = null,
                    isEditProfileOpen = false
                )
            }
            showToast("Você saiu da conta. Até já!")
        }
    }

    fun setFeedTab(tab: FeedTab) {
        localUi.update { it.copy(feedTab = tab) }
    }

    fun setProfileTab(tab: ProfileTab) {
        localUi.update { it.copy(profileTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        localUi.update { it.copy(searchQuery = query) }
    }

    fun toggleLike(videoId: String) {
        val userId = uiState.value.currentUserId
        if (userId.isBlank()) return
        viewModelScope.launch {
            repository.toggleLike(userId, videoId).onFailure { err ->
                showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível curtir agora."))
            }
        }
    }

    fun toggleSave(videoId: String) {
        val userId = uiState.value.currentUserId
        if (userId.isBlank()) return
        viewModelScope.launch {
            repository.toggleSave(userId, videoId)
                .onSuccess { saved ->
                    showToast(if (saved) "Vídeo salvo no seu perfil." else "Vídeo removido dos salvos.")
                }
                .onFailure { err ->
                    showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível salvar agora."))
                }
        }
    }

    fun onVideoShared(videoId: String) {
        viewModelScope.launch {
            repository.incrementShare(videoId)
        }
    }

    fun toggleFollow(targetUserId: String) {
        val currentId = uiState.value.currentUserId
        if (currentId.isBlank() || currentId == targetUserId) return
        val targetUsername = uiState.value.userById(targetUserId).username
        viewModelScope.launch {
            repository.toggleFollow(currentId, targetUserId)
                .onSuccess { nowFollowing ->
                    showToast(
                        if (nowFollowing) "Agora você segue @$targetUsername."
                        else "Você deixou de seguir @$targetUsername."
                    )
                }
                .onFailure { err ->
                    showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível atualizar seguidores."))
                }
        }
    }

    fun openComments(videoId: String) {
        localUi.update { it.copy(commentsSheetVideoId = videoId) }
    }

    fun closeComments() {
        localUi.update { it.copy(commentsSheetVideoId = null) }
    }

    fun addComment(text: String) {
        val videoId = uiState.value.commentsSheetVideoId ?: return
        val authorId = uiState.value.currentUserId
        if (text.isBlank() || authorId.isBlank()) return
        viewModelScope.launch {
            repository.addComment(videoId, authorId, text).onFailure { err ->
                showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível enviar o comentário."))
            }
        }
    }

    fun openReport(videoId: String) {
        localUi.update { it.copy(reportModalVideoId = videoId) }
    }

    fun closeReport() {
        localUi.update { it.copy(reportModalVideoId = null) }
    }

    fun submitReport(reason: String, details: String) {
        val videoId = uiState.value.reportModalVideoId ?: return
        val reporterId = uiState.value.currentUserId
        viewModelScope.launch {
            repository.submitReport(videoId, reporterId, reason, details)
                .onSuccess {
                    localUi.update { it.copy(reportModalVideoId = null) }
                    showToast("Denúncia enviada. Obrigado por ajudar a cuidar da LEZON.")
                }
                .onFailure { err ->
                    showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível enviar a denúncia."))
                }
        }
    }

    fun openEditProfile() {
        localUi.update { it.copy(isEditProfileOpen = true) }
    }

    fun closeEditProfile() {
        localUi.update { it.copy(isEditProfileOpen = false) }
    }

    fun saveProfile(
        name: String,
        username: String,
        city: String,
        photoUrl: String,
        bio: String,
        color: String
    ) {
        val userId = uiState.value.currentUserId
        if (userId.isBlank()) return
        viewModelScope.launch {
            repository.updateProfile(userId, name, username, city, photoUrl, bio, color)
                .onSuccess {
                    localUi.update { it.copy(isEditProfileOpen = false) }
                    showToast("Perfil atualizado com sucesso.")
                }
                .onFailure { err ->
                    showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível atualizar o perfil."))
                }
        }
    }

    fun openChatWithUser(partnerId: String) {
        val currentId = uiState.value.currentUserId
        if (partnerId.isBlank() || partnerId == currentId) return
        localUi.update { it.copy(activePartnerId = partnerId) }
        viewModelScope.launch {
            repository.markConversationRead(partnerId, currentId)
        }
    }

    fun closeChat() {
        localUi.update { it.copy(activePartnerId = null) }
    }

    fun sendChatMessage(text: String) {
        val partnerId = uiState.value.activePartnerId ?: return
        val fromId = uiState.value.currentUserId
        if (text.isBlank() || fromId.isBlank()) return
        viewModelScope.launch {
            repository.sendMessage(fromId, partnerId, text).onFailure { err ->
                showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível enviar a mensagem."))
            }
        }
    }

    fun jumpToVideo(videoId: String) {
        localUi.update {
            it.copy(
                feedTab = FeedTab.FOR_YOU,
                jumpToVideoId = videoId
            )
        }
    }

    fun consumeJumpToVideo() {
        localUi.update { it.copy(jumpToVideoId = null) }
    }

    fun onVideoPickedFromGallery(uri: Uri) {
        localUi.update {
            it.copy(createDraft = it.createDraft.copy(isProcessingPick = true))
        }
        viewModelScope.launch {
            val result = repository.copyPickedVideoToAppStorage(uri)
            result.onSuccess { meta ->
                localUi.update {
                    it.copy(
                        createDraft = it.createDraft.copy(
                            localFilePath = meta.localFilePath,
                            previewUri = meta.previewUri,
                            remoteVideoUrl = "",
                            posterUri = meta.posterUri,
                            isSampleVideo = false,
                            sizeMB = meta.sizeMB,
                            fileHint = "${meta.displayName} • ${meta.sizeMB} MB pronto para envio ao Cloudflare R2.",
                            isProcessingPick = false
                        )
                    )
                }
                if (meta.durationSeconds > 180) {
                    showToast("Esse vídeo passa de 3 minutos. Corte antes de publicar.")
                }
            }.onFailure {
                localUi.update {
                    it.copy(createDraft = it.createDraft.copy(isProcessingPick = false))
                }
                showToast("Não consegui carregar o vídeo escolhido.")
            }
        }
    }

    fun onVideoRecorded(filePath: String) {
        localUi.update {
            it.copy(createDraft = it.createDraft.copy(isProcessingPick = true))
        }
        viewModelScope.launch {
            repository.inspectLocalVideo(filePath)
                .onSuccess { meta ->
                    localUi.update {
                        it.copy(
                            createDraft = it.createDraft.copy(
                                localFilePath = meta.localFilePath,
                                previewUri = meta.previewUri,
                                remoteVideoUrl = "",
                                posterUri = meta.posterUri,
                                isSampleVideo = false,
                                sizeMB = meta.sizeMB,
                                fileHint = "Vídeo gravado • ${meta.sizeMB} MB pronto para publicar.",
                                isProcessingPick = false
                            )
                        )
                    }
                }
                .onFailure {
                    localUi.update {
                        it.copy(createDraft = it.createDraft.copy(isProcessingPick = false))
                    }
                    showToast("Não consegui carregar o vídeo gravado.")
                }
        }
    }

    fun useSampleVideo() {
        localUi.update {
            it.copy(
                createDraft = it.createDraft.copy(
                    localFilePath = "",
                    previewUri = LezonRepository.SAMPLE_VIDEO_URL,
                    remoteVideoUrl = LezonRepository.SAMPLE_VIDEO_URL,
                    posterUri = "",
                    isSampleVideo = true,
                    sizeMB = 1,
                    fileHint = "Vídeo de exemplo selecionado (endereço salvo no Supabase)."
                )
            )
        }
    }

    fun updateDraftR2SignedPutUrl(value: String) {
        localUi.update { it.copy(createDraft = it.createDraft.copy(r2SignedPutUrl = value)) }
    }

    fun updateDraftR2PublicUrl(value: String) {
        localUi.update { it.copy(createDraft = it.createDraft.copy(r2PublicUrl = value)) }
    }

    fun updateDraftCaption(value: String) {
        localUi.update { it.copy(createDraft = it.createDraft.copy(caption = value.take(220))) }
    }

    fun updateDraftHashtags(value: String) {
        localUi.update { it.copy(createDraft = it.createDraft.copy(hashtags = value)) }
    }

    fun updateDraftOverlayText(value: String) {
        localUi.update { it.copy(createDraft = it.createDraft.copy(overlayText = value.take(60))) }
    }

    fun updateDraftSticker(value: String) {
        localUi.update { it.copy(createDraft = it.createDraft.copy(sticker = value)) }
    }

    fun updateDraftFilters(saturate: Int? = null, brightness: Int? = null, contrast: Int? = null) {
        localUi.update {
            val d = it.createDraft
            it.copy(
                createDraft = d.copy(
                    filterSaturate = saturate ?: d.filterSaturate,
                    filterBrightness = brightness ?: d.filterBrightness,
                    filterContrast = contrast ?: d.filterContrast
                )
            )
        }
    }

    fun resetDraftFilters() {
        localUi.update {
            it.copy(
                createDraft = it.createDraft.copy(
                    filterSaturate = 100,
                    filterBrightness = 100,
                    filterContrast = 100
                )
            )
        }
    }

    fun updateDraftAudio(value: String) {
        localUi.update { it.copy(createDraft = it.createDraft.copy(audio = value)) }
    }

    fun updateDraftVisibility(value: String) {
        localUi.update { it.copy(createDraft = it.createDraft.copy(visibility = value)) }
    }

    fun publishDraft(onPublished: (String) -> Unit) {
        val draft = uiState.value.createDraft
        val authorId = uiState.value.currentUserId
        if (draft.previewUri.isBlank()) {
            showToast("Escolha um vídeo ou use o vídeo de exemplo.")
            return
        }
        if (authorId.isBlank()) return
        if (publishJob?.isActive == true) {
            showToast("Seu vídeo já está sendo publicado.")
            onPublished("")
            return
        }
        pendingPublishDraft = draft
        pendingPublishAuthorId = authorId
        startPublishUpload(draft, authorId)
        onPublished("")
    }

    fun retryPublishUpload() {
        val draft = pendingPublishDraft ?: return
        val authorId = pendingPublishAuthorId.ifBlank { uiState.value.currentUserId }
        if (authorId.isBlank() || publishJob?.isActive == true) return
        startPublishUpload(draft, authorId)
    }

    fun dismissPublishUpload() {
        if (publishJob?.isActive == true) return
        localUi.update { it.copy(publishUpload = null) }
    }

    private fun startPublishUpload(draft: CreateVideoDraft, authorId: String) {
        localUi.update {
            it.copy(
                publishUpload = PublishUploadState(
                    progress = 0.02f, stage = "Preparando o envio",
                    thumbnailUri = draft.posterUri.ifBlank { draft.previewUri }
                ),
                createDraft = it.createDraft.copy(isPublishing = true)
            )
        }
        publishJob = viewModelScope.launch {
            repository.publishVideo(
                authorId = authorId,
                localFilePath = draft.localFilePath,
                remoteVideoUrl = draft.remoteVideoUrl,
                r2SignedPutUrl = draft.r2SignedPutUrl,
                r2PublicUrl = draft.r2PublicUrl,
                captionInput = draft.caption,
                hashtagsInput = draft.hashtags,
                overlayText = draft.overlayText,
                sticker = draft.sticker,
                filterSaturate = draft.filterSaturate,
                filterBrightness = draft.filterBrightness,
                filterContrast = draft.filterContrast,
                audio = draft.audio,
                visibility = draft.visibility,
                sizeMB = draft.sizeMB,
                onProgress = { progress, stage ->
                    localUi.update { controls ->
                        controls.copy(publishUpload = controls.publishUpload?.copy(
                            progress = progress.coerceIn(0f, 1f), stage = stage,
                            errorMessage = null, isSuccess = false
                        ))
                    }
                }
            ).onSuccess { created ->
                val defaultVis = repository.offlineState.value.defaultVideoVisibility
                pendingPublishDraft = null
                localUi.update {
                    it.copy(
                        createDraft = CreateVideoDraft(visibility = defaultVis),
                        feedTab = FeedTab.FOR_YOU,
                        jumpToVideoId = created.id,
                        publishUpload = PublishUploadState(
                            progress = 1f, stage = "Vídeo publicado",
                            thumbnailUri = draft.posterUri.ifBlank { draft.previewUri },
                            isSuccess = true
                        )
                    )
                }
                showToast("Vídeo publicado na LEZON!")
                launch { repository.refreshAll() }
                delay(3500)
                localUi.update { controls ->
                    if (controls.publishUpload?.isSuccess == true) controls.copy(publishUpload = null) else controls
                }
            }.onFailure { err ->
                val message = LezonErrorMapper.toFriendlyMessage(
                    err, "Não foi possível publicar o vídeo agora."
                )
                localUi.update {
                    it.copy(
                        createDraft = it.createDraft.copy(isPublishing = false),
                        publishUpload = PublishUploadState(
                            progress = it.publishUpload?.progress,
                            stage = "Não deu para publicar",
                            thumbnailUri = draft.posterUri.ifBlank { draft.previewUri },
                            errorMessage = message
                        )
                    )
                }
            }
        }
    }

    fun toggleBlockUser(userId: String) {
        viewModelScope.launch {
            repository.toggleBlockUser(userId)
                .onSuccess { updated ->
                    showToast(
                        if (updated.blocked) "@${updated.username} foi bloqueado."
                        else "@${updated.username} foi desbloqueado."
                    )
                }
                .onFailure { err ->
                    showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível atualizar o usuário."))
                }
        }
    }

    fun toggleVerifyUser(userId: String) {
        if (uiState.value.currentUser?.role != "admin") {
            showToast("Somente administradores podem verificar contas.")
            return
        }
        viewModelScope.launch {
            repository.toggleVerifyUser(userId)
                .onSuccess { updated ->
                    showToast(
                        if (updated.verified) "@${updated.username} agora tem selo verificado!"
                        else "Verificação removida de @${updated.username}."
                    )
                }
                .onFailure { err ->
                    showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível atualizar a verificação."))
                }
        }
    }

    fun resolveReportKeepVideo(reportId: String) {
        viewModelScope.launch {
            repository.resolveReportKeepVideo(reportId)
                .onSuccess { showToast("Denúncia resolvida e vídeo mantido.") }
                .onFailure { err ->
                    showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível resolver a denúncia."))
                }
        }
    }

    fun removeReportedVideo(reportId: String, videoId: String) {
        viewModelScope.launch {
            repository.removeReportedVideo(reportId, videoId)
                .onSuccess { showToast("Vídeo removido da LEZON.") }
                .onFailure { err ->
                    showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível remover o vídeo."))
                }
        }
    }

    fun removeVideo(videoId: String) {
        viewModelScope.launch {
            repository.removeVideo(videoId)
                .onSuccess { showToast("Vídeo removido da LEZON.") }
                .onFailure { err ->
                    showToast(LezonErrorMapper.toFriendlyMessage(err, "Não foi possível remover o vídeo."))
                }
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            repository.refreshStorageStats()
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            repository.clearAppCache()
                .onSuccess { freedBytes ->
                    val label = formatStorageSizePtBr(freedBytes)
                    showToast("Cache limpo ($label liberados).")
                }
                .onFailure {
                    showToast("Não foi possível limpar o cache agora.")
                }
        }
    }

    fun setOfflineTargetCount(count: Int) {
        viewModelScope.launch {
            repository.setOfflineTargetCount(count)
            repository.maybeAutoDownloadOnWifi()
            showToast("Limite offline definido para $count vídeos no Wi-Fi.")
        }
    }

    fun setAutoDownloadOnWifi(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoDownloadOnWifi(enabled)
            if (enabled) {
                repository.maybeAutoDownloadOnWifi()
            }
        }
    }

    fun setDefaultVideoVisibility(visibility: String) {
        viewModelScope.launch {
            repository.setDefaultVideoVisibility(visibility)
            localUi.update {
                it.copy(createDraft = it.createDraft.copy(visibility = visibility))
            }
            val label = when (visibility) {
                "followers" -> "Somente seguidores"
                "private" -> "Somente eu"
                else -> "Todo mundo"
            }
            showToast("Visibilidade padrão definida para: $label.")
        }
    }

    fun setNotifyUnreadMessages(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotifyUnreadMessages(enabled)
            showToast(
                if (enabled) "Avisos de mensagens ativados."
                else "Avisos de mensagens desativados."
            )
        }
    }

    fun setNotifyAppUpdates(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotifyAppUpdates(enabled)
            showToast(
                if (enabled) "Avisos de atualização ativados."
                else "Avisos de atualização desativados."
            )
        }
    }

    fun checkForUpdatesManually() {
        viewModelScope.launch {
            val update = updateChecker.checkForUpdate(ignoreDismissal = true)
            if (update != null) {
                localUi.update {
                    it.copy(availableUpdate = update, isUpdateDismissedInSession = false)
                }
                showToast("Nova versão ${update.versaoNome} disponível!")
            } else {
                showToast("Você já está usando a versão mais recente da LEZON.")
            }
        }
    }

    fun downloadOfflineVideosNow() {
        if (uiState.value.offlineStorage.isDownloading) return
        val candidates = uiState.value.visibleFeedVideos(preferOffline = false).ifEmpty {
            uiState.value.videos.filter { !it.removed && it.visibility == "public" }
        }
        viewModelScope.launch {
            repository.downloadOfflineVideosNow(candidates)
                .onSuccess { savedCount ->
                    showToast(
                        if (savedCount == 1) "1 vídeo salvo para assistir sem internet."
                        else "$savedCount vídeos salvos para assistir sem internet."
                    )
                }
                .onFailure { err ->
                    showToast(
                        LezonErrorMapper.toFriendlyMessage(
                            err,
                            "Não foi possível baixar os vídeos offline agora."
                        )
                    )
                }
        }
    }

    fun clearOfflineVideos() {
        viewModelScope.launch {
            repository.clearOfflineVideos()
                .onSuccess {
                    showToast("Vídeos offline apagados do aparelho.")
                }
                .onFailure {
                    showToast("Não foi possível apagar os vídeos offline agora.")
                }
        }
    }

    fun dismissOptionalUpdate() {
        localUi.update { it.copy(isUpdateDismissedInSession = true) }
        viewModelScope.launch {
            updateChecker.recordOptionalDismissal()
        }
    }

    fun openUpdateDownload(url: String) {
        val opened = updateChecker.openDownloadLink(getApplication(), url)
        if (!opened) {
            showToast("Não foi possível abrir o link de atualização.")
        }
    }

    fun downloadAndShareApkFile(onApkReady: (File) -> Unit) {
        if (localUi.value.apkShareDownload.isDownloading) return
        localUi.update {
            it.copy(apkShareDownload = ApkShareDownloadState(isDownloading = true))
        }
        viewModelScope.launch {
            var lastUiUpdateBytes = 0L
            LezonShareHelper.downloadLatestApk(getApplication()) { downloaded, total ->
                if (downloaded - lastUiUpdateBytes >= 64 * 1024L || (total > 0L && downloaded >= total)) {
                    lastUiUpdateBytes = downloaded
                    localUi.update {
                        it.copy(
                            apkShareDownload = ApkShareDownloadState(
                                isDownloading = true,
                                downloadedBytes = downloaded,
                                totalBytes = total
                            )
                        )
                    }
                }
            }.onSuccess { apkFile ->
                localUi.update { it.copy(apkShareDownload = ApkShareDownloadState()) }
                onApkReady(apkFile)
            }.onFailure { err ->
                localUi.update { it.copy(apkShareDownload = ApkShareDownloadState()) }
                showToast(
                    LezonErrorMapper.toFriendlyMessage(
                        err,
                        "Não foi possível baixar o aplicativo agora. Verifique sua internet."
                    )
                )
            }
        }
    }
}

private data class LocalUiControls(
    val isReady: Boolean = false,
    val isSupabaseConfigured: Boolean = false,
    val isR2SignerConfigured: Boolean = false,
    val isAuthLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isInitialSyncing: Boolean = false,
    val loadErrorMessage: String? = null,
    val currentUserId: String = "",
    val sessionEmail: String = "",
    val feedTab: FeedTab = FeedTab.FOR_YOU,
    val profileTab: ProfileTab = ProfileTab.VIDEOS,
    val searchQuery: String = "",
    val activePartnerId: String? = null,
    val commentsSheetVideoId: String? = null,
    val reportModalVideoId: String? = null,
    val isEditProfileOpen: Boolean = false,
    val jumpToVideoId: String? = null,
    val createDraft: CreateVideoDraft = CreateVideoDraft(),
    val apkShareDownload: ApkShareDownloadState = ApkShareDownloadState(),
    val publishUpload: PublishUploadState? = null,
    val availableUpdate: AppVersionInfo? = null,
    val isUpdateDismissedInSession: Boolean = false,
    val toastMessage: String? = null
)
