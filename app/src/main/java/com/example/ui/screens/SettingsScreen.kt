package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.data.local.OfflineQuantityOption
import com.example.data.local.formatStorageSizePtBr
import com.example.ui.components.LezonDangerButton
import com.example.ui.components.LezonDimens
import com.example.ui.components.LezonLogoMark
import com.example.ui.components.LezonNoticeBanner
import com.example.ui.components.LezonPageHeader
import com.example.ui.components.LezonPrimaryButton
import com.example.ui.components.LezonSecondaryButton
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDanger
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPurple
import com.example.ui.viewmodel.LezonUiState
import com.example.util.LezonShareHelper

@Composable
fun SettingsScreen(
    uiState: LezonUiState,
    onBack: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onRecoverPassword: (email: String, onDone: () -> Unit) -> Unit,
    onRefreshStorageStats: () -> Unit,
    onClearAppCache: () -> Unit,
    onSelectOfflineQuantity: (Int) -> Unit,
    onToggleAutoWifi: (Boolean) -> Unit,
    onDownloadOfflineNow: () -> Unit,
    onClearOfflineVideos: () -> Unit,
    onSetDefaultVisibility: (String) -> Unit,
    onSetNotifyUnreadMessages: (Boolean) -> Unit,
    onSetNotifyAppUpdates: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        onRefreshStorageStats()
    }

    val context = LocalContext.current
    val currentUser = uiState.currentUser
    val offline = uiState.offlineStorage

    var showVisibilityDialog by rememberSaveable { mutableStateOf(false) }
    var showOfflineQuantityDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacyInfoDialog by rememberSaveable { mutableStateOf(false) }
    var showStorageDetailDialog by rememberSaveable { mutableStateOf(false) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    var showPasswordResetDialog by rememberSaveable { mutableStateOf(false) }
    var passwordResetSent by rememberSaveable { mutableStateOf(false) }
    var showClearOfflineDialog by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    val defaultVisibilityLabel = when (offline.defaultVideoVisibility) {
        "followers" -> "Somente seguidores"
        "private" -> "Somente eu"
        else -> "Todo mundo"
    }

    val totalDeviceBytes = offline.cacheBytes + offline.offlineBytes

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            horizontal = LezonDimens.ScreenHorizontalPadding,
            vertical = LezonDimens.ScreenVerticalPadding
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            LezonPageHeader(
                eyebrow = "CONFIGURAÇÕES",
                title = "Preferências",
                trailing = {
                    LezonSecondaryButton(
                        text = "Voltar",
                        leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                        onClick = onBack,
                        height = LezonDimens.CompactButtonHeight,
                        modifier = Modifier.testTag("settings_back_button")
                    )
                }
            )
        }

        // Grupo 1: Conta
        item {
            SettingsGroupSection(title = "Conta") {
                if (currentUser != null) {
                    SettingsRowItem(
                        icon = Icons.Rounded.Person,
                        iconTint = LezonLime,
                        title = "Perfil e @usuário",
                        subtitle = "${currentUser.name} • @${currentUser.username}",
                        onClick = onOpenEditProfile,
                        testTag = "settings_edit_profile_row"
                    )
                    HorizontalDivider(color = LezonLine)
                    if (uiState.sessionEmail.isNotBlank()) {
                        SettingsRowItem(
                            icon = Icons.Rounded.LockReset,
                            iconTint = LezonPurple,
                            title = "Alterar senha",
                            subtitle = "Enviar link de redefinição para ${uiState.sessionEmail}",
                            onClick = {
                                passwordResetSent = false
                                showPasswordResetDialog = true
                            },
                            testTag = "settings_password_reset_row"
                        )
                        HorizontalDivider(color = LezonLine)
                    }
                    SettingsRowItem(
                        icon = Icons.Rounded.PersonAdd,
                        iconTint = LezonLime,
                        title = "Convidar amigos",
                        subtitle = "Compartilhe o link da LEZON com @${currentUser.username}",
                        onClick = {
                            LezonShareHelper.shareText(
                                context = context,
                                subject = "Convite LEZON @${currentUser.username}",
                                text = LezonShareHelper.buildInviteShareText(currentUser),
                                chooserTitle = "Convidar amigos para a LEZON"
                            )
                        },
                        testTag = "settings_invite_friends_button"
                    )
                    HorizontalDivider(color = LezonLine)
                }

                if (currentUser?.role == "admin") {
                    SettingsRowItem(
                        icon = Icons.Rounded.AdminPanelSettings,
                        iconTint = LezonLime,
                        title = "Painel do administrador",
                        subtitle = "Verificação, denúncias, usuários e APK",
                        onClick = onOpenAdmin,
                        testTag = "settings_admin_entry"
                    )
                    HorizontalDivider(color = LezonLine)
                }

                SettingsRowItem(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    iconTint = LezonDanger,
                    title = "Sair da conta",
                    subtitle = "Encerrar sessão neste aparelho",
                    titleColor = Color(0xFFFFB3BA),
                    onClick = { showLogoutDialog = true },
                    testTag = "settings_logout_button"
                )
            }
        }

        // Grupo 2: Privacidade
        item {
            SettingsGroupSection(title = "Privacidade") {
                SettingsRowItem(
                    icon = Icons.Rounded.Visibility,
                    iconTint = LezonPurple,
                    title = "Visibilidade padrão dos vídeos",
                    subtitle = defaultVisibilityLabel,
                    onClick = { showVisibilityDialog = true },
                    testTag = "settings_default_visibility_row"
                )
                HorizontalDivider(color = LezonLine)
                SettingsRowItem(
                    icon = Icons.Rounded.Shield,
                    iconTint = LezonLime,
                    title = "Proteção da conta e comunidade",
                    subtitle = "Sua conta não depende do chip do celular",
                    onClick = { showPrivacyInfoDialog = true },
                    testTag = "settings_privacy_info_row"
                )
            }
        }

        // Grupo 3: Notificações
        item {
            SettingsGroupSection(title = "Notificações") {
                SettingsSwitchRowItem(
                    icon = Icons.Rounded.MarkChatUnread,
                    iconTint = LezonLime,
                    title = "Mensagens não lidas",
                    subtitle = "Mostrar contador de novas conversas na barra inferior",
                    checked = offline.notifyUnreadMessages,
                    onCheckedChange = onSetNotifyUnreadMessages,
                    testTag = "settings_notify_messages_switch"
                )
                HorizontalDivider(color = LezonLine)
                SettingsSwitchRowItem(
                    icon = Icons.Rounded.NotificationsActive,
                    iconTint = LezonPurple,
                    title = "Avisos de atualização",
                    subtitle = "Exibir aviso quando houver nova versão da LEZON",
                    checked = offline.notifyAppUpdates,
                    onCheckedChange = onSetNotifyAppUpdates,
                    testTag = "settings_notify_updates_switch"
                )
            }
        }

        // Grupo 4: Vídeos offline
        item {
            SettingsGroupSection(
                title = "Vídeos offline",
                headerTrailing = "${formatStorageSizePtBr(offline.offlineBytes)} • ${offline.offlineVideoCount} vídeo(s)",
                headerTrailingTestTag = "settings_offline_size_text"
            ) {
                SettingsSwitchRowItem(
                    icon = Icons.Rounded.Wifi,
                    iconTint = LezonPurple,
                    title = "Baixar automaticamente no Wi-Fi",
                    subtitle = "Mantém seus vídeos prontos mesmo sem internet",
                    checked = offline.autoDownloadOnWifi,
                    onCheckedChange = onToggleAutoWifi,
                    testTag = "offline_wifi_switch"
                )
                HorizontalDivider(color = LezonLine)
                SettingsRowItem(
                    icon = Icons.Rounded.VideoLibrary,
                    iconTint = LezonLime,
                    title = "Quantidade para baixar no Wi-Fi",
                    subtitle = "${offline.offlineTargetCount} vídeos (~${formatNumberPtBr(uiState.estimatedOfflineOptionMb(offline.offlineTargetCount))} MB)",
                    onClick = { if (!offline.isDownloading) showOfflineQuantityDialog = true },
                    testTag = "settings_offline_quantity_row"
                )
                HorizontalDivider(color = LezonLine)
                SettingsRowItem(
                    icon = Icons.Rounded.DownloadForOffline,
                    iconTint = LezonLime,
                    title = if (offline.isDownloading) "Baixando vídeos offline..." else "Baixar vídeos offline agora",
                    subtitle = if (offline.isDownloading) {
                        offline.downloadProgressText.ifBlank { "Preparando arquivos..." }
                    } else {
                        "Salvar até ${offline.offlineTargetCount} vídeos no celular"
                    },
                    onClick = { if (!offline.isDownloading) onDownloadOfflineNow() },
                    trailingContent = if (offline.isDownloading) {
                        {
                            CircularProgressIndicator(
                                color = LezonLime,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    } else null,
                    testTag = "download_offline_now_button"
                )
                HorizontalDivider(color = LezonLine)
                SettingsRowItem(
                    icon = Icons.Rounded.DeleteOutline,
                    iconTint = LezonDanger,
                    title = "Apagar vídeos offline",
                    subtitle = if (offline.offlineVideoCount > 0) {
                        "Liberar ${formatStorageSizePtBr(offline.offlineBytes)} do aparelho"
                    } else {
                        "Nenhum vídeo offline salvo no momento"
                    },
                    titleColor = if (offline.offlineVideoCount > 0) Color(0xFFFFB3BA) else LezonMuted,
                    onClick = {
                        if (offline.offlineVideoCount > 0 && !offline.isDownloading) {
                            showClearOfflineDialog = true
                        }
                    },
                    testTag = "clear_offline_videos_button"
                )
            }
        }

        // Grupo 5: Armazenamento
        item {
            SettingsGroupSection(
                title = "Armazenamento",
                headerTrailing = formatStorageSizePtBr(totalDeviceBytes)
            ) {
                SettingsRowItem(
                    icon = Icons.Rounded.CleaningServices,
                    iconTint = LezonLime,
                    title = "Limpar cache do aplicativo",
                    subtitle = "${formatStorageSizePtBr(offline.cacheBytes)} em arquivos temporários",
                    subtitleTestTag = "settings_cache_size_text",
                    onClick = onClearAppCache,
                    testTag = "clear_cache_button"
                )
                HorizontalDivider(color = LezonLine)
                SettingsRowItem(
                    icon = Icons.Rounded.Storage,
                    iconTint = LezonPurple,
                    title = "Resumo do armazenamento",
                    subtitle = "Cache + ${offline.offlineVideoCount} vídeo(s) offline",
                    onClick = { showStorageDetailDialog = true },
                    testTag = "settings_storage_detail_row"
                )
            }
        }

        // Grupo 6: Sobre
        item {
            SettingsGroupSection(title = "Sobre") {
                SettingsRowItem(
                    icon = Icons.Rounded.Info,
                    iconTint = LezonLime,
                    title = "Versão do aplicativo",
                    subtitle = BuildConfig.VERSION_NAME,
                    subtitleTestTag = "settings_app_version_text",
                    onClick = { showAboutDialog = true },
                    testTag = "settings_about_row"
                )
                HorizontalDivider(color = LezonLine)
                SettingsRowItem(
                    icon = Icons.Rounded.SystemUpdate,
                    iconTint = LezonPurple,
                    title = "Verificar atualizações",
                    subtitle = "Procurar nova versão da LEZON",
                    onClick = onCheckUpdates,
                    testTag = "settings_check_updates_row"
                )
                HorizontalDivider(color = LezonLine)
                SettingsRowItem(
                    icon = Icons.Rounded.Share,
                    iconTint = LezonLime,
                    title = "Compartilhar a LEZON",
                    subtitle = "Enviar link oficial de download",
                    onClick = {
                        val text = if (currentUser != null) {
                            LezonShareHelper.buildInviteShareText(currentUser)
                        } else {
                            "Baixe a LEZON e descubra vídeos de Portel: ${LezonShareHelper.downloadUrl()}"
                        }
                        LezonShareHelper.shareText(
                            context = context,
                            subject = "Baixe a LEZON",
                            text = text,
                            chooserTitle = "Compartilhar a LEZON"
                        )
                    },
                    testTag = "settings_share_app_row"
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Dialog: Visibilidade padrão
    if (showVisibilityDialog) {
        val options = listOf(
            "public" to "Todo mundo",
            "followers" to "Somente seguidores",
            "private" to "Somente eu"
        )
        Dialog(onDismissRequest = { showVisibilityDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Visibilidade padrão",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Escolha quem poderá ver seus próximos vídeos por padrão ao publicar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LezonMuted
                    )
                    options.forEach { (value, label) ->
                        val selected = offline.defaultVideoVisibility == value
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) LezonPanel2 else Color.Transparent)
                                .clickable {
                                    onSetDefaultVisibility(value)
                                    showVisibilityDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    onSetDefaultVisibility(value)
                                    showVisibilityDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = LezonLime,
                                    unselectedColor = LezonMuted
                                )
                            )
                            Text(
                                text = label,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                    LezonSecondaryButton(
                        text = "Fechar",
                        onClick = { showVisibilityDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Dialog: Quantidade offline
    if (showOfflineQuantityDialog) {
        Dialog(onDismissRequest = { showOfflineQuantityDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Vídeos offline no Wi-Fi",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Quantos vídeos manter salvos no celular para assistir sem internet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LezonMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OfflineQuantityOption.entries.forEach { option ->
                            val selected = offline.offlineTargetCount == option.count
                            val approxMb = uiState.estimatedOfflineOptionMb(option.count)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) LezonLime.copy(alpha = 0.14f) else LezonBg,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) LezonLime else LezonLine
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onSelectOfflineQuantity(option.count)
                                        showOfflineQuantityDialog = false
                                    }
                                    .testTag("offline_option_${option.count}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${option.count} vídeos",
                                        color = if (selected) LezonLime else Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "~${formatNumberPtBr(approxMb)} MB",
                                        color = LezonMuted,
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    LezonSecondaryButton(
                        text = "Fechar",
                        onClick = { showOfflineQuantityDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Dialog: Redefinir senha
    if (showPasswordResetDialog) {
        Dialog(onDismissRequest = { showPasswordResetDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Alterar senha",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    if (passwordResetSent) {
                        LezonNoticeBanner(
                            text = "Se esse e-mail estiver cadastrado, você vai receber um e-mail para criar uma nova senha. Verifique também o spam."
                        )
                        LezonPrimaryButton(
                            text = "Entendi",
                            onClick = { showPasswordResetDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Enviaremos um link de redefinição de senha para ${uiState.sessionEmail}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LezonMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LezonSecondaryButton(
                                text = "Cancelar",
                                onClick = { showPasswordResetDialog = false },
                                modifier = Modifier.weight(1f)
                            )
                            LezonPrimaryButton(
                                text = "Enviar link",
                                onClick = {
                                    onRecoverPassword(uiState.sessionEmail) {
                                        passwordResetSent = true
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog: Privacidade e comunidade
    if (showPrivacyInfoDialog) {
        Dialog(onDismissRequest = { showPrivacyInfoDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Privacidade e conta",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    LezonNoticeBanner(
                        text = "Seus dados de conta pertencem a você e não dependem do chip do celular. Vídeos offline nunca são enviados ao servidor."
                    )
                    Text(
                        text = "Você também pode escolher quem vê cada vídeo ao publicar e denunciar conteúdos que não respeitem a comunidade.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LezonMuted
                    )
                    LezonPrimaryButton(
                        text = "Entendi",
                        onClick = { showPrivacyInfoDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Dialog: Detalhe armazenamento
    if (showStorageDetailDialog) {
        Dialog(onDismissRequest = { showStorageDetailDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Armazenamento no celular",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    StorageSummaryRow("Cache temporário", formatStorageSizePtBr(offline.cacheBytes))
                    HorizontalDivider(color = LezonLine)
                    StorageSummaryRow(
                        "Vídeos offline (${offline.offlineVideoCount})",
                        formatStorageSizePtBr(offline.offlineBytes)
                    )
                    HorizontalDivider(color = LezonLine)
                    StorageSummaryRow("Total usado pela LEZON", formatStorageSizePtBr(totalDeviceBytes), highlight = true)
                    LezonSecondaryButton(
                        text = "Limpar cache agora",
                        leadingIcon = Icons.Rounded.CleaningServices,
                        onClick = {
                            onClearAppCache()
                            showStorageDetailDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LezonPrimaryButton(
                        text = "Fechar",
                        onClick = { showStorageDetailDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Dialog: Confirmar apagar offline
    if (showClearOfflineDialog) {
        Dialog(onDismissRequest = { showClearOfflineDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Apagar vídeos offline?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Isso libera ${formatStorageSizePtBr(offline.offlineBytes)} no seu celular. Seus vídeos publicados na conta não serão apagados.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LezonMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LezonSecondaryButton(
                            text = "Cancelar",
                            onClick = { showClearOfflineDialog = false },
                            modifier = Modifier.weight(1f)
                        )
                        LezonDangerButton(
                            text = "Apagar",
                            onClick = {
                                showClearOfflineDialog = false
                                onClearOfflineVideos()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // Dialog: Sobre a LEZON
    if (showAboutDialog) {
        Dialog(onDismissRequest = { showAboutDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LezonLogoMark(modifier = Modifier.size(68.dp))
                    Text(
                        text = "LEZON",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Versão ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelLarge,
                        color = LezonLime
                    )
                    Text(
                        text = "Vídeos curtos de Portel/PA e da região, com sua conta independente de chip e entrega rápida via Supabase e Cloudflare R2.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LezonMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LezonPrimaryButton(
                        text = "Fechar",
                        onClick = { showAboutDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Dialog: Confirmar sair
    if (showLogoutDialog) {
        Dialog(onDismissRequest = { showLogoutDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Sair da conta?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Você poderá entrar novamente quando quiser usando seu e-mail e senha.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LezonMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LezonSecondaryButton(
                            text = "Cancelar",
                            onClick = { showLogoutDialog = false },
                            modifier = Modifier.weight(1f)
                        )
                        LezonDangerButton(
                            text = "Sair",
                            onClick = {
                                showLogoutDialog = false
                                onLogout()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupSection(
    title: String,
    headerTrailing: String? = null,
    headerTrailingTestTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                color = LezonLime,
                style = MaterialTheme.typography.labelSmall
            )
            if (!headerTrailing.isNullOrBlank()) {
                Text(
                    text = headerTrailing,
                    color = LezonMuted,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = if (headerTrailingTestTag != null) {
                        Modifier.testTag(headerTrailingTestTag)
                    } else {
                        Modifier
                    }
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(LezonDimens.CardRadius),
            color = LezonPanel,
            border = BorderStroke(1.dp, LezonLine),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    titleColor: Color = Color.White,
    subtitleTestTag: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(LezonDimens.IconStandardSize)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = titleColor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (subtitleTestTag != null) Modifier.testTag(subtitleTestTag) else Modifier
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = LezonMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRowItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(LezonDimens.IconStandardSize)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = LezonDarkText,
                checkedTrackColor = LezonLime,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = LezonPanel2
            ),
            modifier = Modifier.testTag(testTag)
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = LezonMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun StorageSummaryRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (highlight) Color.White else LezonMuted,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            color = if (highlight) LezonLime else Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}
