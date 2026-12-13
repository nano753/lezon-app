package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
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
import com.example.ui.theme.LezonPurple
import com.example.ui.viewmodel.LezonUiState
import com.example.ui.viewmodel.ProfileTab
import com.example.util.LezonShareHelper

@OptIn(ExperimentalLayoutApi::class)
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

    val showSkeleton = (uiState.isInitialSyncing || uiState.isRefreshing) && uiState.users.isEmpty()
    if (showSkeleton) {
        ProfileLoadingSkeleton(modifier = modifier)
        return
    }

    val ownVideos = remember(uiState.videos, user.id) {
        uiState.videos.filter { it.authorId == user.id && !it.removed }
    }
    val savedVideos = remember(uiState.videos, uiState.savedVideoIds) {
        uiState.videos.filter { it.id in uiState.savedVideoIds && !it.removed }
    }
    val shownVideos = if (uiState.profileTab == ProfileTab.SAVED) savedVideos else ownVideos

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
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    LezonIconCircleButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Abrir configurações",
                        onClick = onOpenSettings,
                        size = 44.dp,
                        modifier = Modifier.testTag("profile_settings_icon_button")
                    )
                }
                UserAvatar(
                    user = user,
                    size = 96.dp,
                    fontSize = 32.sp,
                    borderWidth = 3.dp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = user.name,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black
                    )
                    if (user.verified) {
                        VerifiedBadge(size = 20.dp)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "@${user.username}",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (user.verified) {
                        VerifiedBadge(size = 15.dp)
                    }
                    if (user.role == "admin") {
                        Text(
                            text = "• administrador",
                            color = LezonMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                if (user.city.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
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
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = user.bio.ifBlank { "Conta LEZON de ${user.city.ifBlank { "Portel/PA" }}" },
                    color = Color(0xFFE8E8F2),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(34.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileStatItem(
                        value = formatNumberPtBr(uiState.followingCount(user.id)),
                        label = "Seguindo"
                    )
                    ProfileStatItem(
                        value = formatNumberPtBr(uiState.followerCount(user.id)),
                        label = "Seguidores"
                    )
                    ProfileStatItem(
                        value = formatNumberPtBr(uiState.userLikes(user.id)),
                        label = "Curtidas"
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LezonPrimaryButton(
                        text = "Editar perfil",
                        leadingIcon = Icons.Rounded.Edit,
                        onClick = onOpenEditProfile,
                        height = LezonDimens.CompactButtonHeight,
                        modifier = Modifier.testTag("edit_profile_button")
                    )
                    LezonSecondaryButton(
                        text = "Compartilhar perfil",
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
                        modifier = Modifier.testTag("share_profile_button")
                    )
                    LezonSecondaryButton(
                        text = "Convidar amigos",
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
                        modifier = Modifier.testTag("invite_friends_button")
                    )
                    LezonSecondaryButton(
                        text = "Configurações",
                        leadingIcon = Icons.Rounded.Settings,
                        onClick = onOpenSettings,
                        height = LezonDimens.CompactButtonHeight,
                        modifier = Modifier.testTag("profile_settings_button")
                    )
                    LezonSecondaryButton(
                        text = "Sair",
                        leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                        onClick = onLogout,
                        height = LezonDimens.CompactButtonHeight,
                        modifier = Modifier.testTag("logout_button")
                    )
                }

                if (user.role == "admin") {
                    Spacer(modifier = Modifier.height(18.dp))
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

        item {
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                ProfileTabButton(
                    title = "Meus vídeos",
                    selected = uiState.profileTab == ProfileTab.VIDEOS,
                    onClick = { onSelectTab(ProfileTab.VIDEOS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_tab_videos")
                )
                ProfileTabButton(
                    title = "Salvos",
                    selected = uiState.profileTab == ProfileTab.SAVED,
                    onClick = { onSelectTab(ProfileTab.SAVED) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_tab_saved")
                )
            }
            HorizontalDivider(color = LezonLine)
        }

        if (shownVideos.isEmpty()) {
            item {
                LezonEmptyState(
                    illustration = if (uiState.profileTab == ProfileTab.SAVED) {
                        LezonEmptyIllustration.SAVED
                    } else {
                        LezonEmptyIllustration.VIDEOS
                    },
                    title = if (uiState.profileTab == ProfileTab.SAVED) {
                        "Nenhum vídeo salvo ainda"
                    } else {
                        "Seu perfil ainda está vazio"
                    },
                    subtitle = if (uiState.profileTab == ProfileTab.SAVED) {
                        "Toque no ícone de salvar em qualquer vídeo do feed para vê-lo aqui."
                    } else {
                        "Toque no botão + abaixo e compartilhe momentos de Portel com a galera."
                    }
                )
            }
        } else {
            val rows = shownVideos.chunked(3)
            items(rows) { rowVideos ->
                VideoGridRow(
                    videos = rowVideos,
                    usernameFor = { uiState.userById(it.authorId).username },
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
            fontWeight = FontWeight.Black
        )
        Text(
            text = label,
            color = LezonMuted,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ProfileTabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = if (selected) Color.White else LezonMuted,
            fontWeight = FontWeight.Black,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(if (selected) LezonLime else Color.Transparent)
        )
    }
}
