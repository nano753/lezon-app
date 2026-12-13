package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.formatStorageSizePtBr
import com.example.ui.components.LezonPageHeader
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDanger
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPink
import com.example.ui.theme.LezonPurple
import com.example.ui.theme.LezonVerifiedBlue
import com.example.ui.viewmodel.ApkShareDownloadState
import com.example.ui.viewmodel.LezonUiState
import com.example.util.LezonShareHelper
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

enum class AdminSection(val title: String, val eyebrow: String) {
    DASHBOARD("Painel da LEZON", "ADMINISTRADOR"),
    VERIFY("Verificar contas", "SELO DE VERIFICAÇÃO"),
    BANS("Banimentos", "MODERAÇÃO DE CONTAS"),
    REPORTS("Denúncias", "FILA DE MODERAÇÃO"),
    VIDEOS("Vídeos", "CONTEÚDOS PUBLICADOS"),
    USERS("Usuários", "LISTA COMPLETA"),
    STORAGE("Armazenamento", "CLOUDFLARE R2")
}

private data class AdminMenuTileData(
    val section: AdminSection,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val testTag: String
)

@Composable
fun AdminScreen(
    uiState: LezonUiState,
    onBack: () -> Unit,
    onResolveReportKeepVideo: (String) -> Unit,
    onRemoveReportedVideo: (reportId: String, videoId: String) -> Unit,
    onToggleBlockUser: (String) -> Unit,
    onToggleVerifyUser: (String) -> Unit,
    onRemoveVideo: (String) -> Unit,
    onDownloadAndShareApk: ((File) -> Unit) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeSection by rememberSaveable { mutableStateOf(AdminSection.DASHBOARD) }

    BackHandler {
        if (activeSection != AdminSection.DASHBOARD) {
            activeSection = AdminSection.DASHBOARD
        } else {
            onBack()
        }
    }

    val currentUser = uiState.currentUser
    val activeVideos = remember(uiState.videos) { uiState.videos.filter { !it.removed } }
    val totalLikes = remember(activeVideos) { activeVideos.sumOf { it.likes } }
    val pendingReports = remember(uiState.reports) { uiState.reports.filter { it.status == "pendente" } }
    val verifiedCount = remember(uiState.users) { uiState.users.count { it.verified } }
    val blockedCount = remember(uiState.users) { uiState.users.count { it.blocked } }
    val totalMB = remember(activeVideos) { activeVideos.sumOf { it.sizeMB } }
    val storageGB = remember(totalMB) { totalMB / 1024.0 }
    val billableGB = (storageGB - 10.0).coerceAtLeast(0.0)
    val estimatedCost = billableGB * 0.015

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 20.dp)
    ) {
        LezonPageHeader(
            eyebrow = activeSection.eyebrow,
            title = activeSection.title,
            trailing = {
                OutlinedButton(
                    onClick = {
                        if (activeSection != AdminSection.DASHBOARD) {
                            activeSection = AdminSection.DASHBOARD
                        } else {
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LezonPanel2,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, LezonLine),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("admin_back_button")
                ) {
                    if (activeSection != AdminSection.DASHBOARD) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                    }
                    Text("Voltar", fontWeight = FontWeight.Bold)
                }
            }
        )

        AnimatedContent(
            targetState = activeSection,
            transitionSpec = {
                fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
            },
            label = "admin_section_transition",
            modifier = Modifier.weight(1f)
        ) { section ->
            when (section) {
                AdminSection.DASHBOARD -> {
                    val menuItems = remember(
                        verifiedCount,
                        blockedCount,
                        pendingReports.size,
                        activeVideos.size,
                        uiState.users.size,
                        storageGB
                    ) {
                        listOf(
                            AdminMenuTileData(
                                section = AdminSection.VERIFY,
                                title = "Verificar contas",
                                subtitle = "$verifiedCount verificada(s)",
                                icon = Icons.Rounded.Verified,
                                accentColor = LezonVerifiedBlue,
                                testTag = "admin_menu_verify"
                            ),
                            AdminMenuTileData(
                                section = AdminSection.BANS,
                                title = "Banimentos",
                                subtitle = "$blockedCount bloqueada(s)",
                                icon = Icons.Rounded.Block,
                                accentColor = LezonDanger,
                                testTag = "admin_menu_bans"
                            ),
                            AdminMenuTileData(
                                section = AdminSection.REPORTS,
                                title = "Denúncias",
                                subtitle = "${pendingReports.size} pendente(s)",
                                icon = Icons.Rounded.Flag,
                                accentColor = LezonPink,
                                testTag = "admin_menu_reports"
                            ),
                            AdminMenuTileData(
                                section = AdminSection.VIDEOS,
                                title = "Vídeos",
                                subtitle = "${activeVideos.size} ativo(s)",
                                icon = Icons.Rounded.VideoLibrary,
                                accentColor = LezonPurple,
                                testTag = "admin_menu_videos"
                            ),
                            AdminMenuTileData(
                                section = AdminSection.USERS,
                                title = "Usuários",
                                subtitle = "${uiState.users.size} conta(s)",
                                icon = Icons.Rounded.Group,
                                accentColor = LezonLime,
                                testTag = "admin_menu_users"
                            ),
                            AdminMenuTileData(
                                section = AdminSection.STORAGE,
                                title = "Armazenamento",
                                subtitle = String.format(Locale.US, "%.2f GB usados", storageGB),
                                icon = Icons.Rounded.CloudQueue,
                                accentColor = LezonLime,
                                testTag = "admin_menu_storage"
                            )
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Resumo geral",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black
                            )
                        }

                        // Top KPI cards
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdminStatCard(
                                        label = "Usuários",
                                        value = formatNumberPtBr(uiState.users.size),
                                        highlightLime = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AdminStatCard(
                                        label = "Vídeos",
                                        value = formatNumberPtBr(activeVideos.size),
                                        highlightLime = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdminStatCard(
                                        label = "Curtidas",
                                        value = formatNumberPtBr(totalLikes),
                                        highlightLime = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                    AdminStatCard(
                                        label = "Comentários",
                                        value = formatNumberPtBr(uiState.comments.size),
                                        highlightLime = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdminStatCard(
                                        label = "Denúncias pendentes",
                                        value = formatNumberPtBr(pendingReports.size),
                                        highlightLime = false,
                                        highlightDanger = pendingReports.isNotEmpty(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    AdminStatCard(
                                        label = "Armazenamento",
                                        value = String.format(Locale.US, "%.2f GB", storageGB),
                                        highlightLime = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        item {
                            AdminApkShareCard(
                                downloadState = uiState.apkShareDownload,
                                onSendApkFile = {
                                    onDownloadAndShareApk { apkFile ->
                                        runCatching {
                                            LezonShareHelper.shareApkFile(context, apkFile)
                                        }.onFailure {
                                            onShowMessage("Não foi possível abrir o compartilhamento do arquivo APK.")
                                        }
                                    }
                                },
                                onCopyApkLink = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText(
                                            "Link do APK da LEZON",
                                            LezonShareHelper.ADMIN_APK_SHARE_URL
                                        )
                                    )
                                    onShowMessage("Link do APK copiado!")
                                },
                                onShareLinkText = {
                                    LezonShareHelper.shareText(
                                        context = context,
                                        subject = "Baixe o aplicativo da LEZON",
                                        text = LezonShareHelper.buildAdminApkShareText(),
                                        chooserTitle = "Compartilhar link da LEZON"
                                    )
                                }
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Funções do painel",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black
                            )
                        }

                        // Grid menu of 6 admin functions
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                menuItems.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { item ->
                                            AdminMenuTile(
                                                data = item,
                                                onClick = { activeSection = item.section },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminSection.VERIFY -> AdminVerifyAccountsSection(
                    uiState = uiState,
                    onToggleVerifyUser = onToggleVerifyUser,
                    modifier = Modifier.fillMaxSize()
                )

                AdminSection.BANS -> AdminBansSection(
                    uiState = uiState,
                    currentUserId = currentUser?.id,
                    onToggleBlockUser = onToggleBlockUser,
                    modifier = Modifier.fillMaxSize()
                )

                AdminSection.REPORTS -> AdminReportsSection(
                    uiState = uiState,
                    pendingReports = pendingReports,
                    onResolveReportKeepVideo = onResolveReportKeepVideo,
                    onRemoveReportedVideo = onRemoveReportedVideo,
                    modifier = Modifier.fillMaxSize()
                )

                AdminSection.VIDEOS -> AdminVideosSection(
                    uiState = uiState,
                    activeVideos = activeVideos,
                    onRemoveVideo = onRemoveVideo,
                    modifier = Modifier.fillMaxSize()
                )

                AdminSection.USERS -> AdminUsersSection(
                    uiState = uiState,
                    currentUserId = currentUser?.id,
                    onToggleVerifyUser = onToggleVerifyUser,
                    onToggleBlockUser = onToggleBlockUser,
                    modifier = Modifier.fillMaxSize()
                )

                AdminSection.STORAGE -> AdminStorageSection(
                    activeVideoCount = activeVideos.size,
                    totalMB = totalMB,
                    storageGB = storageGB,
                    billableGB = billableGB,
                    estimatedCost = estimatedCost,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    highlightLime: Boolean,
    modifier: Modifier = Modifier,
    highlightDanger: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (highlightDanger) LezonDanger.copy(alpha = 0.55f) else LezonLine
        ),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(LezonPanel2, LezonPanel)))
                .padding(14.dp)
        ) {
            Text(
                text = label,
                color = LezonMuted,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                color = when {
                    highlightDanger -> LezonDanger
                    highlightLime -> LezonLime
                    else -> Color.White
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun AdminMenuTile(
    data: AdminMenuTileData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LezonPanel,
        border = BorderStroke(1.dp, LezonLine),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(data.testTag)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            data.accentColor.copy(alpha = 0.12f),
                            LezonPanel
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(data.accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = data.title,
                    tint = data.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = data.title,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = data.subtitle,
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AdminApkShareCard(
    downloadState: ApkShareDownloadState,
    onSendApkFile: () -> Unit,
    onCopyApkLink: () -> Unit,
    onShareLinkText: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = LezonPanel,
        border = BorderStroke(1.dp, LezonLime.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            LezonLime.copy(alpha = 0.14f),
                            LezonPurple.copy(alpha = 0.18f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LezonLime.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Android,
                        contentDescription = null,
                        tint = LezonLime,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Compartilhar o APK da LEZON",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = LezonShareHelper.ADMIN_APK_SHARE_URL,
                        color = LezonLime,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = "Baixe o APK mais recente e envie o arquivo direto como documento no WhatsApp e em outros aplicativos.",
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall
            )

            AnimatedVisibility(visible = downloadState.isDownloading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val fraction = downloadState.progress
                    if (fraction != null) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            color = LezonLime,
                            trackColor = LezonPanel2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .testTag("admin_apk_download_progress")
                        )
                    } else {
                        LinearProgressIndicator(
                            color = LezonLime,
                            trackColor = LezonPanel2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .testTag("admin_apk_download_progress")
                        )
                    }
                    val progressLabel = buildString {
                        append("Baixando o APK...")
                        if (fraction != null) {
                            append(" ${(fraction * 100f).roundToInt()}%")
                        }
                        if (downloadState.downloadedBytes > 0L) {
                            append(" (${formatStorageSizePtBr(downloadState.downloadedBytes)}")
                            if (downloadState.totalBytes > 0L) {
                                append(" de ${formatStorageSizePtBr(downloadState.totalBytes)}")
                            }
                            append(")")
                        }
                    }
                    Text(
                        text = progressLabel,
                        color = LezonLime,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(
                onClick = onSendApkFile,
                enabled = !downloadState.isDownloading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LezonLime,
                    contentColor = LezonDarkText,
                    disabledContainerColor = LezonLime.copy(alpha = 0.45f),
                    disabledContentColor = LezonDarkText
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_send_apk_file_button")
            ) {
                if (downloadState.isDownloading) {
                    CircularProgressIndicator(
                        color = LezonDarkText,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Baixando APK...", fontWeight = FontWeight.Black)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Enviar o arquivo do aplicativo", fontWeight = FontWeight.Black)
                }
            }

            OutlinedButton(
                onClick = onCopyApkLink,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = LezonPanel2,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.dp, LezonLine),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_copy_apk_link_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = LezonLime,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Copiar link do APK", fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = onShareLinkText,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("admin_share_apk_link_button")
            ) {
                Text(
                    text = "Compartilhar apenas o link",
                    color = LezonMuted,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
