package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ReportEntity
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import com.example.ui.components.LezonNoticeBanner
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatIsoDatePtBr
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.LezonDanger
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPurple
import com.example.ui.theme.LezonReportBg
import com.example.ui.theme.LezonReportBorder
import com.example.ui.theme.LezonVerifiedBlue
import com.example.ui.viewmodel.LezonUiState
import java.util.Locale

@Composable
internal fun AdminVerifyAccountsSection(
    uiState: LezonUiState,
    onToggleVerifyUser: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    val cleanQuery = remember(query) { query.trim().lowercase().removePrefix("@") }
    val filteredUsers = remember(uiState.users, cleanQuery) {
        val base = if (cleanQuery.isBlank()) {
            uiState.users
        } else {
            uiState.users.filter {
                it.username.lowercase().contains(cleanQuery) ||
                    it.name.lowercase().contains(cleanQuery)
            }
        }
        base.sortedByDescending { it.verified }
    }
    val verifiedCount = remember(uiState.users) { uiState.users.count { it.verified } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AdminSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Buscar pessoa pelo @ ou nome...",
                testTag = "admin_verify_search_input"
            )
        }
        item {
            Text(
                text = "$verifiedCount conta(s) verificada(s) de ${uiState.users.size}",
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (filteredUsers.isEmpty()) {
            item {
                AdminSectionEmptyState(
                    message = "Nenhuma pessoa encontrada para \"${query.trim()}\"."
                )
            }
        } else {
            items(filteredUsers, key = { it.id }) { user ->
                AdminSingleActionUserRow(
                    user = user,
                    followerCount = uiState.followerCount(user.id),
                    actionLabel = if (user.verified) "Remover verificação" else "Verificar",
                    actionColor = if (user.verified) LezonVerifiedBlue else LezonLime,
                    containerColor = if (user.verified) LezonVerifiedBlue.copy(alpha = 0.14f) else LezonPanel2,
                    borderColor = if (user.verified) LezonVerifiedBlue.copy(alpha = 0.55f) else LezonLime.copy(alpha = 0.5f),
                    buttonTestTag = "admin_verify_button_${user.id}",
                    showAction = true,
                    onAction = { onToggleVerifyUser(user.id) }
                )
            }
        }
    }
}

@Composable
internal fun AdminBansSection(
    uiState: LezonUiState,
    currentUserId: String?,
    onToggleBlockUser: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    val cleanQuery = remember(query) { query.trim().lowercase().removePrefix("@") }
    val filteredUsers = remember(uiState.users, cleanQuery) {
        val base = if (cleanQuery.isBlank()) {
            uiState.users
        } else {
            uiState.users.filter {
                it.username.lowercase().contains(cleanQuery) ||
                    it.name.lowercase().contains(cleanQuery)
            }
        }
        base.sortedByDescending { it.blocked }
    }
    val blockedCount = remember(uiState.users) { uiState.users.count { it.blocked } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AdminSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Buscar usuário pelo @ ou nome...",
                testTag = "admin_bans_search_input"
            )
        }
        item {
            Text(
                text = "$blockedCount conta(s) bloqueada(s)",
                color = if (blockedCount > 0) LezonDanger else LezonMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (filteredUsers.isEmpty()) {
            item {
                AdminSectionEmptyState(
                    message = "Nenhum usuário encontrado para \"${query.trim()}\"."
                )
            }
        } else {
            items(filteredUsers, key = { it.id }) { user ->
                val isSelf = user.id == currentUserId
                AdminSingleActionUserRow(
                    user = user,
                    followerCount = uiState.followerCount(user.id),
                    actionLabel = if (user.blocked) "Desbloquear" else "Bloquear",
                    actionColor = if (user.blocked) Color.White else Color(0xFFFFB3BA),
                    containerColor = LezonPanel2,
                    borderColor = if (user.blocked) LezonLine else LezonDanger.copy(alpha = 0.45f),
                    buttonTestTag = "admin_ban_button_${user.id}",
                    showAction = !isSelf,
                    onAction = { onToggleBlockUser(user.id) }
                )
            }
        }
    }
}

@Composable
internal fun AdminReportsSection(
    uiState: LezonUiState,
    pendingReports: List<ReportEntity>,
    onResolveReportKeepVideo: (String) -> Unit,
    onRemoveReportedVideo: (reportId: String, videoId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pendingReports.isEmpty()) {
            item {
                AdminSectionEmptyState(
                    message = "Nenhuma denúncia pendente. A cidade está se comportando 😄"
                )
            }
        } else {
            items(pendingReports, key = { it.id }) { report ->
                val video = uiState.videos.firstOrNull { it.id == report.videoId }
                val reporter = uiState.userById(report.reporterId)
                AdminReportCard(
                    report = report,
                    videoCaption = video?.caption ?: "vídeo removido",
                    reporter = reporter,
                    onKeepVideo = { onResolveReportKeepVideo(report.id) },
                    onRemoveVideo = { onRemoveReportedVideo(report.id, report.videoId) }
                )
            }
        }
    }
}

@Composable
internal fun AdminVideosSection(
    uiState: LezonUiState,
    activeVideos: List<VideoEntity>,
    onRemoveVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    val cleanQuery = remember(query) { query.trim().lowercase().removePrefix("@") }
    val filteredVideos = remember(activeVideos, uiState.users, cleanQuery) {
        if (cleanQuery.isBlank()) {
            activeVideos
        } else {
            activeVideos.filter { video ->
                val author = uiState.userById(video.authorId)
                video.caption.lowercase().contains(cleanQuery) ||
                    author.username.lowercase().contains(cleanQuery)
            }
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            AdminSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Buscar vídeo por legenda ou @autor...",
                testTag = "admin_videos_search_input"
            )
        }
        item {
            Text(
                text = "${filteredVideos.size} vídeo(s) ativo(s)",
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (filteredVideos.isEmpty()) {
            item {
                AdminSectionEmptyState(
                    message = "Nenhum vídeo ativo encontrado."
                )
            }
        } else {
            items(filteredVideos, key = { it.id }) { video ->
                AdminVideoRow(
                    video = video,
                    author = uiState.userById(video.authorId),
                    onRemove = { onRemoveVideo(video.id) }
                )
            }
        }
    }
}

@Composable
internal fun AdminUsersSection(
    uiState: LezonUiState,
    currentUserId: String?,
    onToggleVerifyUser: (String) -> Unit,
    onToggleBlockUser: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    val cleanQuery = remember(query) { query.trim().lowercase().removePrefix("@") }
    val filteredUsers = remember(uiState.users, cleanQuery) {
        if (cleanQuery.isBlank()) {
            uiState.users
        } else {
            uiState.users.filter {
                it.username.lowercase().contains(cleanQuery) ||
                    it.name.lowercase().contains(cleanQuery) ||
                    it.city.lowercase().contains(cleanQuery)
            }
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            AdminSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Filtrar usuários por nome, @ ou cidade...",
                testTag = "admin_users_search_input"
            )
        }
        item {
            Text(
                text = "Total: ${filteredUsers.size} usuário(s)",
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (filteredUsers.isEmpty()) {
            item {
                AdminSectionEmptyState(
                    message = "Nenhum usuário encontrado."
                )
            }
        } else {
            items(filteredUsers, key = { it.id }) { user ->
                AdminUserRow(
                    user = user,
                    followerCount = uiState.followerCount(user.id),
                    isSelf = user.id == currentUserId,
                    onToggleVerify = { onToggleVerifyUser(user.id) },
                    onToggleBlock = { onToggleBlockUser(user.id) }
                )
            }
        }
    }
}

@Composable
internal fun AdminStorageSection(
    activeVideoCount: Int,
    totalMB: Int,
    storageGB: Double,
    billableGB: Double,
    estimatedCost: Double,
    modifier: Modifier = Modifier
) {
    val freeQuotaRatio = (storageGB / 10.0).toFloat().coerceIn(0f, 1f)
    val costStr = String.format(Locale.US, "%.2f", estimatedCost)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLime.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(LezonLime.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudQueue,
                                contentDescription = null,
                                tint = LezonLime
                            )
                        }
                        Column {
                            Text(
                                text = "Armazenamento Cloudflare R2",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "$activeVideoCount vídeo(s) ativo(s) • ${formatNumberPtBr(totalMB)} MB",
                                color = LezonMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminStorageMetricBox(
                            label = "Uso total",
                            value = String.format(Locale.US, "%.2f GB", storageGB),
                            accent = LezonLime,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStorageMetricBox(
                            label = "Custo estimado",
                            value = "US$ $costStr/mês",
                            accent = LezonPurple,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Franquia gratuita (10 GB/mês)",
                                color = LezonMuted,
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f%%", freeQuotaRatio * 100f),
                                color = LezonLime,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(LezonPanel2)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(freeQuotaRatio.coerceAtLeast(0.02f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(listOf(LezonLime, LezonPurple))
                                    )
                            )
                        }
                        Text(
                            text = "Excedente tarifável: ${String.format(Locale.US, "%.2f GB", billableGB)} (US$ 0,015 por GB/mês).",
                            color = LezonMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            LezonNoticeBanner(
                text = "💾 Estimativa Cloudflare R2: os primeiros 10 GB/mês são gratuitos. Acima disso, cerca de US$ 0,015 por GB/mês. Custo estimado atual: US$ $costStr/mês. Confira o preço vigente antes de contratar."
            )
        }
    }
}

@Composable
private fun AdminStorageMetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = LezonPanel2,
        border = BorderStroke(1.dp, LezonLine)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                color = LezonMuted,
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = accent,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun AdminSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = LezonMuted) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = LezonMuted
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Limpar busca",
                        tint = LezonMuted
                    )
                }
            }
        },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = LezonLime,
            unfocusedBorderColor = LezonLine,
            focusedContainerColor = LezonPanel,
            unfocusedContainerColor = LezonPanel,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = LezonLime
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun AdminSectionEmptyState(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LezonPanel,
        border = BorderStroke(1.dp, LezonLine),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircleOutline,
                contentDescription = null,
                tint = LezonLime
            )
            Text(
                text = message,
                color = LezonMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun AdminSingleActionUserRow(
    user: UserEntity,
    followerCount: Int,
    actionLabel: String,
    actionColor: Color,
    containerColor: Color,
    borderColor: Color,
    buttonTestTag: String,
    showAction: Boolean,
    onAction: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            UserAvatar(user = user, size = 44.dp, fontSize = 14.sp)
            AdminUserIdentityColumn(
                user = user,
                followerCount = followerCount,
                modifier = Modifier.weight(1f)
            )
            if (showAction) {
                OutlinedButton(
                    onClick = onAction,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = containerColor,
                        contentColor = actionColor
                    ),
                    border = BorderStroke(1.dp, borderColor),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag(buttonTestTag)
                ) {
                    Text(
                        text = actionLabel,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        HorizontalDivider(color = LezonLine)
    }
}

@Composable
private fun AdminUserIdentityColumn(
    user: UserEntity,
    followerCount: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = user.name,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (user.verified) {
                VerifiedBadge(size = 15.dp)
            }
            if (user.role == "admin") {
                Text(
                    text = "• admin",
                    color = LezonLime,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "@${user.username}",
                color = if (user.blocked) LezonDanger else LezonMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (user.verified) {
                VerifiedBadge(size = 13.dp)
            }
            Text(
                text = "• ${formatNumberPtBr(followerCount)} seg.${if (user.blocked) " • BLOQUEADO" else ""}",
                color = if (user.blocked) LezonDanger else LezonMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminReportCard(
    report: ReportEntity,
    videoCaption: String,
    reporter: UserEntity,
    onKeepVideo: () -> Unit,
    onRemoveVideo: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LezonReportBg,
        border = BorderStroke(1.dp, LezonReportBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = report.reason,
                color = Color.White,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Vídeo: $videoCaption",
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Denunciado por @${reporter.username}",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall
                )
                if (reporter.verified) {
                    VerifiedBadge(size = 13.dp)
                }
                Text(
                    text = "em ${formatIsoDatePtBr(report.createdAt)}",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (report.details.isNotBlank()) {
                Text(
                    text = "Detalhes: ${report.details}",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onKeepVideo,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LezonPanel2,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, LezonLine),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Manter vídeo", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onRemoveVideo,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LezonDanger,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Remover vídeo", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun AdminUserRow(
    user: UserEntity,
    followerCount: Int,
    isSelf: Boolean,
    onToggleVerify: () -> Unit,
    onToggleBlock: () -> Unit
) {
    Column {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                UserAvatar(user = user, size = 44.dp, fontSize = 14.sp)
                AdminUserIdentityColumn(
                    user = user,
                    followerCount = followerCount,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 55.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleVerify,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (user.verified) LezonVerifiedBlue.copy(alpha = 0.14f) else LezonPanel2,
                        contentColor = if (user.verified) LezonVerifiedBlue else LezonLime
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (user.verified) LezonVerifiedBlue.copy(alpha = 0.55f) else LezonLime.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("admin_verify_button_${user.id}")
                ) {
                    Text(
                        text = if (user.verified) "Remover verificação" else "Verificar",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (!isSelf) {
                    OutlinedButton(
                        onClick = onToggleBlock,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LezonPanel2,
                            contentColor = if (user.blocked) Color.White else Color(0xFFFFB3BA)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (user.blocked) LezonLine else LezonDanger.copy(alpha = 0.45f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("admin_block_button_${user.id}")
                    ) {
                        Text(
                            text = if (user.blocked) "Desbloquear" else "Bloquear",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = LezonLine)
    }
}

@Composable
private fun AdminVideoRow(
    video: VideoEntity,
    author: UserEntity,
    onRemove: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(LezonPanel2),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = LezonPurple,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.caption,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "@${author.username}",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (author.verified) {
                        VerifiedBadge(size = 13.dp)
                    }
                    Text(
                        text = "• ♥ ${formatNumberPtBr(video.likes)} • ${video.sizeMB} MB • ${video.visibility}",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OutlinedButton(
                onClick = onRemove,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = LezonPanel2,
                    contentColor = Color(0xFFFFB3BA)
                ),
                border = BorderStroke(1.dp, LezonDanger.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("admin_remove_video_${video.id}")
            ) {
                Text(
                    text = "Remover",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        HorizontalDivider(color = LezonLine)
    }
}
