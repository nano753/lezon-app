package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.local.VideoEntity
import com.example.ui.components.LezonDimens
import com.example.ui.components.LezonEmptyIllustration
import com.example.ui.components.LezonEmptyState
import com.example.ui.components.LezonIconCircleButton
import com.example.ui.components.LezonPrimaryButton
import com.example.ui.components.LezonSecondaryButton
import com.example.ui.components.ProfileLoadingSkeleton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPink
import com.example.ui.theme.LezonPurple
import com.example.ui.viewmodel.LezonUiState
import com.example.ui.viewmodel.ProfileTab
import com.example.util.LezonShareHelper

/** Abas visuais do perfil. GRADE e VIDEOS mostram os vídeos próprios (grade ou lista). */
private enum class ProfileViewTab { GRADE, SALVOS, VIDEOS }

/** Destaque real: hashtag presente nos vídeos do próprio perfil. */
private data class ProfileHighlight(
    val key: String,
    val label: String,
    val videoCount: Int,
    val coverVideo: VideoEntity
)

private fun normalizeHashtagKey(raw: String): String =
    raw.trim().removePrefix("#").lowercase()

private fun hashtagLabel(raw: String): String {
    val clean = raw.trim().removePrefix("#")
    return if (clean.isBlank()) "" else "#$clean"
}

@Composable
fun ProfileScreen(
    uiState: LezonUiState,
    onSelectTab: (ProfileTab) -> Unit,
    onOpenEditProfile: () -> Unit,
    onCloseEditProfile: () -> Unit,
    onSaveProfile: (name: String, username: String, city: String, photoUrl: String, bio: String, color: String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
    onJumpToVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val user = uiState.currentUser ?: return
    val context = LocalContext.current

    var viewTabName by rememberSaveable(user.id) {
        mutableStateOf(
            if (uiState.profileTab == ProfileTab.SAVED) ProfileViewTab.SALVOS.name
            else ProfileViewTab.GRADE.name
        )
    }
    val viewTab = ProfileViewTab.entries.firstOrNull { it.name == viewTabName } ?: ProfileViewTab.GRADE

    // Se o estado global mudar para Salvos (ex.: navegação externa), acompanha.
    // Voltar para VIDEOS no estado global não apaga a escolha grade/lista da pessoa.
    LaunchedEffect(uiState.profileTab) {
        if (uiState.profileTab == ProfileTab.SAVED) {
            viewTabName = ProfileViewTab.SALVOS.name
        } else if (viewTabName == ProfileViewTab.SALVOS.name) {
            viewTabName = ProfileViewTab.GRADE.name
        }
    }

    var selectedHighlightKey by rememberSaveable(user.id) { mutableStateOf<String?>(null) }

    val ownVideos = remember(uiState.videos, user.id) {
        uiState.videos
            .filter { it.authorId == user.id && !it.removed }
            .sortedByDescending { it.createdAt }
    }
    val savedVideos = remember(uiState.videos, uiState.savedVideoIds) {
        uiState.videos.filter { it.id in uiState.savedVideoIds && !it.removed }
    }

    // Destaques derivados só das hashtags reais dos vídeos do próprio perfil.
    val highlights = remember(ownVideos) {
        val byKey = linkedMapOf<String, MutableList<VideoEntity>>()
        val labelByKey = mutableMapOf<String, String>()
        ownVideos.forEach { video ->
            video.hashtags.forEach { raw ->
                val key = normalizeHashtagKey(raw)
                if (key.isNotBlank()) {
                    byKey.getOrPut(key) { mutableListOf() }.add(video)
                    if (key !in labelByKey) labelByKey[key] = hashtagLabel(raw)
                }
            }
        }
        byKey.entries
            .map { (key, videos) ->
                ProfileHighlight(
                    key = key,
                    label = labelByKey[key] ?: "#$key",
                    videoCount = videos.distinctBy { it.id }.size,
                    coverVideo = videos.maxByOrNull { it.likes } ?: videos.first()
                )
            }
            .sortedWith(compareByDescending<ProfileHighlight> { it.videoCount }.thenBy { it.label })
            .take(12)
    }

    // Se a hashtag selecionada sumir (vídeo apagado), limpa o filtro sozinho.
    val activeHighlight = highlights.firstOrNull { it.key == selectedHighlightKey }
    LaunchedEffect(highlights, selectedHighlightKey) {
        if (selectedHighlightKey != null && activeHighlight == null) {
            selectedHighlightKey = null
        }
    }

    val filteredOwnVideos = remember(ownVideos, activeHighlight) {
        if (activeHighlight == null) ownVideos
        else ownVideos.filter { video ->
            video.hashtags.any { normalizeHashtagKey(it) == activeHighlight.key }
        }
    }
    val shownVideos = if (viewTab == ProfileViewTab.SALVOS) savedVideos else filteredOwnVideos

    val showSkeleton = (uiState.isInitialSyncing || uiState.isRefreshing) && uiState.users.isEmpty()
    if (showSkeleton) {
        ProfileLoadingSkeleton(modifier = modifier)
        return
    }

    fun selectViewTab(tab: ProfileViewTab) {
        viewTabName = tab.name
        onSelectTab(if (tab == ProfileViewTab.SALVOS) ProfileTab.SAVED else ProfileTab.VIDEOS)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            horizontal = LezonDimens.ScreenHorizontalPadding,
            vertical = LezonDimens.ScreenVerticalPadding
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Barra superior estilo Instagram: @usuário + selo, configurações à direita.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "@${user.username}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (user.verified) {
                        VerifiedBadge(size = 19.dp)
                    }
                    if (user.role == "admin") {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = LezonLime.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, LezonLime.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "administrador",
                                color = LezonLime,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    LezonIconCircleButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Abrir configurações",
                        onClick = onOpenSettings,
                        size = 44.dp,
                        modifier = Modifier.testTag("profile_settings_icon_button")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Foto grande com anel em degradê + números reais ao lado.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(98.dp)
                            .clip(CircleShape)
                            .border(
                                width = 3.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(LezonLime, LezonPurple, LezonPink)
                                ),
                                shape = CircleShape
                            )
                            .padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatar(
                            user = user,
                            size = 88.dp,
                            fontSize = 30.sp,
                            borderWidth = 0.dp
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileStatItem(
                            value = formatNumberPtBr(ownVideos.size),
                            label = "Publicações"
                        )
                        ProfileStatItem(
                            value = formatNumberPtBr(uiState.followerCount(user.id)),
                            label = "Seguidores"
                        )
                        ProfileStatItem(
                            value = formatNumberPtBr(uiState.followingCount(user.id)),
                            label = "Seguindo"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = user.name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (user.verified) {
                        VerifiedBadge(size = 17.dp)
                    }
                }
                if (user.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = user.bio,
                        color = Color(0xFFE8E8F2),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (user.city.isNotBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = LezonLime,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = user.city,
                            color = LezonLime,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Curtidas reais somadas dos vídeos do perfil.
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = LezonPanel2,
                    border = BorderStroke(1.dp, LezonLine)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = LezonPink,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${formatNumberPtBr(uiState.userLikes(user.id))} curtidas nos seus vídeos",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    LezonPrimaryButton(
                        text = "Editar perfil",
                        leadingIcon = Icons.Rounded.Edit,
                        onClick = onOpenEditProfile,
                        height = LezonDimens.CompactButtonHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_profile_button")
                    )
                    LezonSecondaryButton(
                        text = "Compartilhar",
                        leadingIcon = Icons.Rounded.Share,
                        onClick = {
                            LezonShareHelper.shareText(
                                context = context,
                                subject = "LEZON @${user.username}",
                                text = LezonShareHelper.buildProfileShareText(user),
                                chooserTitle = "Compartilhar perfil na LEZON"
                            )
                        },
                        height = LezonDimens.CompactButtonHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_profile_button")
                    )
                }
                Spacer(modifier = Modifier.height(9.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    LezonSecondaryButton(
                        text = "Convidar",
                        leadingIcon = Icons.Rounded.GroupAdd,
                        contentColor = LezonLime,
                        borderColor = LezonLime.copy(alpha = 0.5f),
                        onClick = {
                            LezonShareHelper.shareText(
                                context = context,
                                subject = "Convite LEZON @${user.username}",
                                text = LezonShareHelper.buildInviteShareText(user),
                                chooserTitle = "Convidar amigos para a LEZON"
                            )
                        },
                        height = LezonDimens.CompactButtonHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("invite_friends_button")
                    )
                    LezonSecondaryButton(
                        text = "Ajustes",
                        leadingIcon = Icons.Rounded.Settings,
                        onClick = onOpenSettings,
                        height = LezonDimens.CompactButtonHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_settings_button")
                    )
                    LezonSecondaryButton(
                        text = "Sair",
                        leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                        onClick = onLogout,
                        height = LezonDimens.CompactButtonHeight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("logout_button")
                    )
                }

                if (user.role == "admin") {
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, LezonLime.copy(alpha = 0.4f)),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        LezonLime.copy(alpha = 0.14f),
                                        LezonPurple.copy(alpha = 0.18f)
                                    )
                                )
                            )
                            .clickable(onClick = onOpenAdmin)
                            .testTag("profile_admin_entry")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LezonLime.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = LezonLime,
                                    modifier = Modifier.size(LezonDimens.IconStandardSize)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Painel do administrador",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Usuários, vídeos, denúncias, armazenamento e APK",
                                    color = LezonMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = LezonLime,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (highlights.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Destaques",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    item {
                        HighlightCircle(
                            label = "Todos",
                            countLabel = "${ownVideos.size}",
                            coverVideo = ownVideos.firstOrNull(),
                            selected = activeHighlight == null,
                            testTag = "profile_highlight_all",
                            onClick = { selectedHighlightKey = null }
                        )
                    }
                    items(highlights, key = { it.key }) { highlight ->
                        HighlightCircle(
                            label = highlight.label,
                            countLabel = "${highlight.videoCount}",
                            coverVideo = highlight.coverVideo,
                            selected = activeHighlight?.key == highlight.key,
                            testTag = "profile_highlight_${highlight.key}",
                            onClick = {
                                if (activeHighlight?.key == highlight.key) {
                                    selectedHighlightKey = null
                                } else {
                                    selectedHighlightKey = highlight.key
                                    // Destaque é dos vídeos próprios: sai da aba Salvos.
                                    if (viewTab == ProfileViewTab.SALVOS) {
                                        selectViewTab(ProfileViewTab.GRADE)
                                    }
                                }
                            }
                        )
                    }
                }
                if (activeHighlight != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LezonLime.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, LezonLime.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clickable { selectedHighlightKey = null }
                            .testTag("profile_highlight_clear")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Mostrando ${activeHighlight.label} • ${filteredOwnVideos.size} " +
                                    if (filteredOwnVideos.size == 1) "vídeo" else "vídeos",
                                color = LezonLime,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpar filtro de destaque",
                                tint = LezonLime,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                ProfileTabButton(
                    title = "Grade",
                    icon = Icons.Rounded.GridView,
                    selected = viewTab == ProfileViewTab.GRADE,
                    onClick = { selectViewTab(ProfileViewTab.GRADE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_tab_videos")
                )
                ProfileTabButton(
                    title = "Salvos",
                    icon = Icons.Rounded.Bookmark,
                    selected = viewTab == ProfileViewTab.SALVOS,
                    onClick = { selectViewTab(ProfileViewTab.SALVOS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_tab_saved")
                )
                ProfileTabButton(
                    title = "Vídeos",
                    icon = Icons.Rounded.SmartDisplay,
                    selected = viewTab == ProfileViewTab.VIDEOS,
                    onClick = { selectViewTab(ProfileViewTab.VIDEOS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_tab_videos_list")
                )
            }
            HorizontalDivider(color = LezonLine)
        }

        if (shownVideos.isEmpty()) {
            item {
                LezonEmptyState(
                    illustration = if (viewTab == ProfileViewTab.SALVOS) {
                        LezonEmptyIllustration.SAVED
                    } else {
                        LezonEmptyIllustration.VIDEOS
                    },
                    title = when {
                        viewTab == ProfileViewTab.SALVOS -> "Nenhum vídeo salvo ainda"
                        activeHighlight != null -> "Nenhum vídeo em ${activeHighlight.label}"
                        else -> "Seu perfil ainda está vazio"
                    },
                    subtitle = when {
                        viewTab == ProfileViewTab.SALVOS ->
                            "Toque no ícone de salvar em qualquer vídeo do feed para vê-lo aqui."
                        activeHighlight != null ->
                            "Toque em Todos nos destaques para ver todas as suas publicações."
                        else ->
                            "Toque no botão + abaixo e compartilhe momentos de Portel com a galera."
                    }
                )
            }
        } else if (viewTab == ProfileViewTab.VIDEOS) {
            items(shownVideos, key = { it.id }) { video ->
                ProfileVideoListRow(
                    video = video,
                    onClick = { onJumpToVideo(video.id) }
                )
            }
        } else {
            val rows = shownVideos.chunked(3)
            items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowVideos ->
                ProfileGridRow(
                    videos = rowVideos,
                    onVideoClick = onJumpToVideo
                )
            }
        }
    }

    if (uiState.isEditProfileOpen) {
        val colorOptions = listOf(
            "lime" to "Verde-limão",
            "purple" to "Roxo",
            "pink" to "Rosa",
            "blue" to "Azul",
            "orange" to "Laranja"
        )
        var editName by rememberSaveable(user.id, uiState.isEditProfileOpen) { mutableStateOf(user.name) }
        var editUsername by rememberSaveable(user.id, uiState.isEditProfileOpen) { mutableStateOf(user.username) }
        var editCity by rememberSaveable(user.id, uiState.isEditProfileOpen) { mutableStateOf(user.city) }
        var editPhotoUrl by rememberSaveable(user.id, uiState.isEditProfileOpen) { mutableStateOf(user.fotoUrl) }
        var editBio by rememberSaveable(user.id, uiState.isEditProfileOpen) { mutableStateOf(user.bio) }
        var editColor by rememberSaveable(user.id, uiState.isEditProfileOpen) { mutableStateOf(user.color) }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = LezonLime,
            unfocusedBorderColor = LezonLine,
            focusedContainerColor = LezonBg,
            unfocusedContainerColor = LezonBg,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = LezonLime,
            unfocusedLabelColor = LezonMuted,
            cursorColor = LezonLime
        )

        Dialog(onDismissRequest = onCloseEditProfile) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Editar perfil",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it.take(40) },
                        label = { Text("Nome") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_name_input")
                    )
                    OutlinedTextField(
                        value = editUsername,
                        onValueChange = { editUsername = it.take(24) },
                        label = { Text("@usuário") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_username_input")
                    )
                    OutlinedTextField(
                        value = editCity,
                        onValueChange = { editCity = it.take(40) },
                        label = { Text("Cidade") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_city_input")
                    )
                    OutlinedTextField(
                        value = editPhotoUrl,
                        onValueChange = { editPhotoUrl = it },
                        label = { Text("Foto (URL https:// opcional)") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_photo_input")
                    )
                    OutlinedTextField(
                        value = editBio,
                        onValueChange = { editBio = it.take(160) },
                        label = { Text("Bio") },
                        minLines = 2,
                        maxLines = 4,
                        colors = fieldColors,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_bio_input")
                    )
                    LezonDropdownField(
                        label = "Cor do avatar",
                        selectedLabel = colorOptions.firstOrNull { it.first == editColor }?.second ?: "Verde-limão",
                        options = colorOptions,
                        onSelect = { editColor = it }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LezonSecondaryButton(
                            text = "Cancelar",
                            onClick = onCloseEditProfile,
                            height = LezonDimens.CompactButtonHeight,
                            modifier = Modifier.weight(1f)
                        )
                        LezonPrimaryButton(
                            text = "Salvar",
                            onClick = {
                                onSaveProfile(editName, editUsername, editCity, editPhotoUrl, editBio, editColor)
                            },
                            height = LezonDimens.CompactButtonHeight,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_profile_save_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
        Text(
            text = label,
            color = LezonMuted,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1
        )
    }
}

@Composable
private fun ProfileTabButton(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = title
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 11.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) LezonLime else LezonMuted,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = title,
                color = if (selected) Color.White else LezonMuted,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(if (selected) LezonLime else Color.Transparent)
        )
    }
}

@Composable
private fun HighlightCircle(
    label: String,
    countLabel: String,
    coverVideo: VideoEntity?,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                this.selected = selected
                contentDescription = "Destaque $label, $countLabel vídeos"
            }
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.size(66.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(
                        width = if (selected) 2.5.dp else 1.5.dp,
                        brush = if (selected) {
                            Brush.linearGradient(colors = listOf(LezonLime, LezonPurple))
                        } else {
                            Brush.linearGradient(colors = listOf(LezonLine, LezonLine))
                        },
                        shape = CircleShape
                    )
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(LezonPurple.copy(alpha = 0.75f), LezonPanel2)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                if (coverVideo != null && coverVideo.posterUri.isNotBlank()) {
                    AsyncImage(
                        model = coverVideo.posterUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = label.removePrefix("#").take(1).uppercase().ifBlank { "#" },
                        color = LezonLime,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp
                    )
                }
                }
            }
            // Contagem real de vídeos do destaque.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(if (selected) LezonLime else LezonPanel2)
                    .border(1.dp, LezonBg, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = countLabel,
                    color = if (selected) Color(0xFF101018) else Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = if (selected) LezonLime else Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ProfileGridRow(
    videos: List<VideoEntity>,
    onVideoClick: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        videos.forEach { video ->
            ProfileGridTile(
                video = video,
                onClick = { onVideoClick(video.id) },
                modifier = Modifier.weight(1f)
            )
        }
        repeat(3 - videos.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfileGridTile(
    video: VideoEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(6.dp))
            .background(LezonPanel2)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = "Assistir vídeo: ${video.caption.ifBlank { "sem legenda" }}"
            }
            .testTag("grid_video_${video.id}")
    ) {
        VideoCover(video = video, modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 7.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = formatNumberPtBr(video.likes),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProfileVideoListRow(
    video: VideoEntity,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LezonPanel)
            .border(1.dp, LezonLine, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("profile_video_row_${video.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 58.dp, height = 76.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(LezonPanel2),
            contentAlignment = Alignment.Center
        ) {
            VideoCover(video = video, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = LezonLime,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.caption.ifBlank { "Vídeo sem legenda" },
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (video.hashtags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = video.hashtags.joinToString(" ") { hashtagLabel(it) },
                    color = LezonLime,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = LezonPink,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formatNumberPtBr(video.likes),
                        color = LezonMuted,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = LezonMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formatNumberPtBr(video.shares),
                        color = LezonMuted,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = LezonMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** Capa do vídeo: poster real ou degradê roxo/lime com a inicial da legenda. */
@Composable
private fun VideoCover(video: VideoEntity, modifier: Modifier = Modifier) {
    if (video.posterUri.isNotBlank()) {
        AsyncImage(
            model = video.posterUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    colors = listOf(
                        LezonPurple.copy(alpha = 0.85f),
                        Color(0xFF28124D),
                        LezonPanel2
                    )
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = video.caption.trim().take(1).uppercase().ifBlank { "L" },
                color = LezonLime.copy(alpha = 0.9f),
                fontWeight = FontWeight.Black,
                fontSize = 30.sp
            )
        }
    }
}
