package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.components.LezonPageHeader
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatIsoDatePtBr
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDanger
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonReportBg
import com.example.ui.theme.LezonReportBorder
import com.example.ui.viewmodel.LezonUiState
import java.util.Locale

@Composable
fun AdminScreen(
    uiState: LezonUiState,
    onBack: () -> Unit,
    onResolveReportKeepVideo: (String) -> Unit,
    onRemoveReportedVideo: (reportId: String, videoId: String) -> Unit,
    onToggleBlockUser: (String) -> Unit,
    onRemoveVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val currentUser = uiState.currentUser
    val activeVideos = remember(uiState.videos) { uiState.videos.filter { !it.removed } }
    val totalLikes = remember(activeVideos) { activeVideos.sumOf { it.likes } }
    val pendingReports = remember(uiState.reports) { uiState.reports.filter { it.status == "pendente" } }
    val storageGB = remember(activeVideos) { activeVideos.sumOf { it.sizeMB } / 1024.0 }
    val billableGB = (storageGB - 10.0).coerceAtLeast(0.0)
    val estimatedCost = billableGB * 0.015

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LezonPageHeader(
                eyebrow = "ADMINISTRADOR",
                title = "Painel da LEZON",
                trailing = {
                    OutlinedButton(
                        onClick = onBack,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LezonPanel2,
                            contentColor = Color.White
                        ),
                        border = BorderStroke(1.dp, LezonLine),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Text("Voltar", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Stats 2-column grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    AdminStatCard(
                        label = "Usuários",
                        value = formatNumberPtBr(uiState.users.size),
                        highlightLime = true,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        label = "Vídeos ativos",
                        value = formatNumberPtBr(activeVideos.size),
                        highlightLime = false,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    AdminStatCard(
                        label = "Denúncias pendentes",
                        value = formatNumberPtBr(pendingReports.size),
                        highlightLime = false,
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
            val costStr = String.format(Locale.US, "%.2f", estimatedCost)
            LezonNoticeBanner(
                text = "💾 Estimativa Cloudflare R2: os primeiros 10 GB/mês são gratuitos. Acima disso, cerca de US$ 0,015 por GB/mês. Custo estimado atual: US$ $costStr/mês. Confira o preço vigente antes de contratar."
            )
        }

        item {
            Text(
                text = "Fila de denúncias",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (pendingReports.isEmpty()) {
            item {
                Text(
                    text = "Nenhuma denúncia pendente. A cidade está se comportando 😄",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            items(pendingReports, key = { it.id }) { report ->
                val video = uiState.videos.firstOrNull { it.id == report.videoId }
                val reporter = uiState.userById(report.reporterId)
                AdminReportCard(
                    report = report,
                    videoCaption = video?.caption ?: "vídeo removido",
                    reporterUsername = reporter.username,
                    onKeepVideo = { onResolveReportKeepVideo(report.id) },
                    onRemoveVideo = { onRemoveReportedVideo(report.id, report.videoId) }
                )
            }
        }

        item {
            Text(
                text = "Usuários recentes",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        items(uiState.users, key = { it.id }) { item ->
            AdminUserRow(
                user = item,
                followerCount = uiState.followerCount(item.id),
                isSelf = item.id == currentUser?.id,
                onToggleBlock = { onToggleBlockUser(item.id) }
            )
        }

        item {
            Text(
                text = "Vídeos recentes",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        if (activeVideos.isEmpty()) {
            item {
                Text(
                    text = "Nenhum vídeo ativo.",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            items(activeVideos.take(20), key = { it.id }) { video ->
                AdminVideoRow(
                    video = video,
                    authorUsername = uiState.userById(video.authorId).username,
                    onRemove = { onRemoveVideo(video.id) }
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
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, LezonLine),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(LezonPanel2, LezonPanel)))
                .padding(16.dp)
        ) {
            Text(
                text = label,
                color = LezonMuted,
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                color = if (highlightLime) LezonLime else Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun AdminReportCard(
    report: ReportEntity,
    videoCaption: String,
    reporterUsername: String,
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
                text = buildString {
                    append("Vídeo: $videoCaption\n")
                    append("Denunciado por @$reporterUsername em ${formatIsoDatePtBr(report.createdAt)}")
                    if (report.details.isNotBlank()) {
                        append("\nDetalhes: ${report.details}")
                    }
                },
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall
            )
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
    onToggleBlock: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            UserAvatar(user = user, size = 44.dp, fontSize = 14.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${user.name}${if (user.role == "admin") " • admin" else ""}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@${user.username} • ${formatNumberPtBr(followerCount)} seguidores${if (user.blocked) " • BLOQUEADO" else ""}",
                    color = if (user.blocked) LezonDanger else LezonMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (user.blocked) "Desbloquear" else "Bloquear",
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
private fun AdminVideoRow(
    video: VideoEntity,
    authorUsername: String,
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.caption,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@$authorUsername • ♥ ${formatNumberPtBr(video.likes)} • ${video.sizeMB} MB • ${video.visibility}",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onRemove,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = LezonPanel2,
                    contentColor = Color(0xFFFFB3BA)
                ),
                border = BorderStroke(1.dp, LezonDanger.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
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
