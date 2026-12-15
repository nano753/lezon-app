package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.ModeComment
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import com.example.ui.components.LezonDimens
import com.example.ui.components.LezonEmptyIllustration
import com.example.ui.components.LezonEmptyState
import com.example.ui.components.LezonIconCircleButton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDanger
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPink
import com.example.ui.theme.LezonPurple
import com.example.ui.viewmodel.LezonUiState
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Notificações derivadas apenas do estado atual (sem tabela própria de notificações):
 * - comentários de outras pessoas nos vídeos do usuário atual;
 * - seguidores (follows para o usuário atual; sem data, pois FollowEntity não tem createdAt);
 * - mensagens não lidas recebidas, agrupadas por remetente;
 * - denúncias pendentes, somente para admin.
 *
 * Curtidas NÃO geram notificação: no estado atual o vídeo guarda só o contador de
 * curtidas, sem autor nem data de cada curtida — inventar isso seria falso.
 */
@Composable
fun NotificationsScreen(
    uiState: LezonUiState,
    onOpenVideo: (String) -> Unit,
    onOpenMessages: () -> Unit,
    onOpenAdmin: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sections = remember(
        uiState.currentUserId,
        uiState.users,
        uiState.videos,
        uiState.comments,
        uiState.follows,
        uiState.messages,
        uiState.reports
    ) {
        buildNotificationSections(uiState)
    }
    val currentUsername = uiState.currentUser?.username.orEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding()
            .testTag("notifications_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = LezonDimens.ScreenHorizontalPadding,
                    vertical = 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LezonIconCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Voltar",
                onClick = onBack,
                size = 42.dp,
                modifier = Modifier.testTag("notifications_back")
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Notificações",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (currentUsername.isNotBlank()) {
                    Text(
                        text = "@$currentUsername",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(LezonLime, LezonPurple))
                    )
            )
        }

        HorizontalDivider(color = LezonLine)

        if (sections.isEmpty()) {
            val loggedOut = uiState.currentUserId.isBlank()
            LezonEmptyState(
                illustration = LezonEmptyIllustration.COMMENTS,
                title = if (loggedOut) {
                    "Entre para ver suas notificações"
                } else {
                    "Nenhuma notificação por aqui"
                },
                subtitle = if (loggedOut) {
                    "Com a sua conta aberta, comentários, seguidores e mensagens aparecem nesta tela."
                } else {
                    "Quando alguém comentar nos seus vídeos, começar a seguir você " +
                        "ou mandar uma mensagem, aparece aqui."
                },
                modifier = Modifier.testTag("notifications_empty")
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            sections.forEach { section ->
                if (section.title != null) {
                    item(key = "section_${section.title}") {
                        Text(
                            text = section.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(
                                start = LezonDimens.ScreenHorizontalPadding,
                                end = LezonDimens.ScreenHorizontalPadding,
                                top = 18.dp,
                                bottom = 6.dp
                            )
                        )
                    }
                }
                items(section.items, key = { it.id }) { item ->
                    NotificationRow(
                        item = item,
                        onClick = when (val action = item.action) {
                            is NotificationAction.OpenVideo -> {
                                { onOpenVideo(action.videoId) }
                            }
                            NotificationAction.OpenMessages -> onOpenMessages
                            NotificationAction.OpenAdmin -> onOpenAdmin
                            null -> null
                        }
                    )
                }
            }
            item(key = "notifications_footer") {
                Text(
                    text = "Curtidas ainda não aparecem aqui.",
                    color = LezonMuted.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(
                        horizontal = LezonDimens.ScreenHorizontalPadding,
                        vertical = 18.dp
                    )
                )
            }
        }
    }
}

private sealed interface NotificationAction {
    data class OpenVideo(val videoId: String) : NotificationAction
    data object OpenMessages : NotificationAction
    data object OpenAdmin : NotificationAction
}

private enum class NotificationKind {
    COMMENT,
    FOLLOWER,
    MESSAGE,
    REPORT
}

private data class NotificationItem(
    val id: String,
    val kind: NotificationKind,
    val actor: UserEntity,
    val body: String,
    val createdAtRaw: String,
    val createdAt: Instant?,
    val video: VideoEntity?,
    val action: NotificationAction?,
    /** Ponto de destaque só onde o estado prova pendência: mensagem não lida e denúncia pendente. */
    val highlightDotColor: Color?
)

private data class NotificationSection(
    val title: String?,
    val items: List<NotificationItem>
)

private fun buildNotificationSections(uiState: LezonUiState): List<NotificationSection> {
    val currentUserId = uiState.currentUserId
    if (currentUserId.isBlank()) return emptyList()

    val videosById = uiState.videos.associateBy { it.id }
    val myVideosById = uiState.videos
        .filter { it.authorId == currentUserId && !it.removed }
        .associateBy { it.id }

    fun actorOrNull(userId: String): UserEntity? {
        val user = uiState.users.firstOrNull { it.id == userId } ?: return uiState.userById(userId)
        return if (user.blocked) null else user
    }

    // Comentários de outras pessoas nos vídeos do usuário atual.
    val commentItems = uiState.comments.mapNotNull { comment ->
        if (comment.authorId == currentUserId) return@mapNotNull null
        val video = myVideosById[comment.videoId] ?: return@mapNotNull null
        val actor = actorOrNull(comment.authorId) ?: return@mapNotNull null
        NotificationItem(
            id = "comment_${comment.id}",
            kind = NotificationKind.COMMENT,
            actor = actor,
            body = "comentou no seu vídeo: “${comment.text.trim()}”",
            createdAtRaw = comment.createdAt,
            createdAt = parseNotificationInstant(comment.createdAt),
            video = video,
            action = NotificationAction.OpenVideo(video.id),
            highlightDotColor = null
        )
    }

    // Mensagens não lidas, agrupadas por remetente (a mais recente representa o grupo).
    val messageItems = uiState.messages
        .filter {
            it.receiverId == currentUserId && it.senderId != currentUserId && !it.read
        }
        .groupBy { it.senderId }
        .mapNotNull { (senderId, unread) ->
            val actor = actorOrNull(senderId) ?: return@mapNotNull null
            val latest = unread.maxWithOrNull(
                compareBy({ parseNotificationInstant(it.createdAt) }, { it.createdAt })
            ) ?: return@mapNotNull null
            val body = if (unread.size == 1) {
                "te mandou uma mensagem: “${latest.text.trim()}”"
            } else {
                "te mandou ${unread.size} mensagens não lidas. Última: “${latest.text.trim()}”"
            }
            NotificationItem(
                id = "message_$senderId",
                kind = NotificationKind.MESSAGE,
                actor = actor,
                body = body,
                createdAtRaw = latest.createdAt,
                createdAt = parseNotificationInstant(latest.createdAt),
                video = null,
                action = NotificationAction.OpenMessages,
                highlightDotColor = LezonLime
            )
        }

    // Denúncias pendentes: só para admin, usando o mesmo status do painel.
    val reportItems = if (uiState.currentUser?.role == "admin") {
        uiState.reports
            .filter { it.status == "pendente" }
            .mapNotNull { report ->
                val actor = actorOrNull(report.reporterId) ?: return@mapNotNull null
                val reason = report.reason.trim()
                val details = report.details.trim()
                val body = buildString {
                    append("denunciou um vídeo")
                    if (reason.isNotBlank()) append(": $reason")
                    if (details.isNotBlank() && details != reason) append(" — $details")
                }
                NotificationItem(
                    id = "report_${report.id}",
                    kind = NotificationKind.REPORT,
                    actor = actor,
                    body = body,
                    createdAtRaw = report.createdAt,
                    createdAt = parseNotificationInstant(report.createdAt),
                    video = videosById[report.videoId],
                    action = NotificationAction.OpenAdmin,
                    highlightDotColor = LezonDanger
                )
            }
    } else {
        emptyList()
    }

    // Seguidores: FollowEntity não tem data, então nada de "hoje" ou horário inventado.
    // Tocar só abre algo se o seguidor tiver um vídeo visível para o usuário atual;
    // sem destino real, o item fica apenas informativo (não clicável).
    val followerItems = uiState.follows
        .filter { it.followingId == currentUserId && it.followerId != currentUserId }
        .distinctBy { it.followerId }
        .mapNotNull { follow ->
            val actor = actorOrNull(follow.followerId) ?: return@mapNotNull null
            val latestVisibleVideo = uiState.videos
                .filter { video ->
                    video.authorId == follow.followerId &&
                        !video.removed &&
                        (video.visibility == "public" ||
                            (video.visibility == "followers" &&
                                uiState.isFollowing(follow.followerId)))
                }
                .maxWithOrNull(
                    compareBy({ parseNotificationInstant(it.createdAt) }, { it.createdAt })
                )
            NotificationItem(
                id = "follower_${follow.followerId}",
                kind = NotificationKind.FOLLOWER,
                actor = actor,
                body = "começou a seguir você",
                createdAtRaw = "",
                createdAt = null,
                video = latestVisibleVideo,
                action = latestVisibleVideo?.let { NotificationAction.OpenVideo(it.id) },
                highlightDotColor = null
            )
        }

    val datedItems = (commentItems + messageItems + reportItems)
        .sortedWith(
            compareByDescending<NotificationItem> { it.createdAt }
                .thenByDescending { it.createdAtRaw }
        )

    if (datedItems.isEmpty() && followerItems.isEmpty()) return emptyList()

    val hasUsableDate = datedItems.any { it.createdAt != null }
    if (!hasUsableDate) {
        // Sem data confiável não dá para separar Hoje/Recentes: lista única,
        // com os itens datados (ordem do servidor) antes dos seguidores.
        return listOf(NotificationSection(title = null, items = datedItems + followerItems))
    }

    val today = LocalDate.now(ZoneId.systemDefault())
    val (todayItems, olderItems) = datedItems.partition { item ->
        val instant = item.createdAt
        instant != null &&
            !instant.atZone(ZoneId.systemDefault()).toLocalDate().isBefore(today)
    }

    return buildList {
        if (todayItems.isNotEmpty()) {
            add(NotificationSection(title = "Hoje", items = todayItems))
        }
        if (olderItems.isNotEmpty()) {
            add(NotificationSection(title = "Recentes", items = olderItems))
        }
        if (followerItems.isNotEmpty()) {
            // Seguidores não têm data no estado atual: seção própria, sem fingir recência.
            add(NotificationSection(title = "Seguidores", items = followerItems))
        }
    }
}

@Composable
private fun NotificationRow(
    item: NotificationItem,
    onClick: (() -> Unit)?
) {
    val rowModifier = Modifier
        .fillMaxWidth()
        .then(
            if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else {
                Modifier
            }
        )
        .padding(
            horizontal = LezonDimens.ScreenHorizontalPadding,
            vertical = 11.dp
        )
        .testTag("notification_${item.id}")

    Column {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(LezonPurple, LezonPink, LezonLime)
                            ),
                            shape = CircleShape
                        )
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    UserAvatar(
                        user = item.actor,
                        size = 46.dp,
                        fontSize = 15.sp,
                        borderWidth = 0.dp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(kindBadgeColor(item.kind))
                        .border(2.dp, LezonBg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = kindIcon(item.kind),
                        contentDescription = null,
                        tint = kindBadgeContentColor(item.kind),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "@${item.actor.username}",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.actor.verified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBadge(size = 15.dp)
                    }
                    val timeLabel = item.createdAt?.let { relativeTimeLabel(it) }
                    if (timeLabel != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = timeLabel,
                            color = LezonMuted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.body,
                    color = Color.White.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.highlightDotColor != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(item.highlightDotColor)
                )
            }

            val video = item.video
            if (video != null) {
                Spacer(modifier = Modifier.width(10.dp))
                NotificationVideoThumb(video = video)
            }
        }
        HorizontalDivider(
            color = LezonLine.copy(alpha = 0.55f),
            modifier = Modifier.padding(
                start = LezonDimens.ScreenHorizontalPadding + 64.dp,
                end = LezonDimens.ScreenHorizontalPadding
            )
        )
    }
}

@Composable
private fun NotificationVideoThumb(video: VideoEntity) {
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 56.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(LezonPanel2)
            .border(1.dp, LezonLine, RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (video.posterUri.isNotBlank()) {
            AsyncImage(
                model = video.posterUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(LezonPurple.copy(alpha = 0.55f), LezonPanel2)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = LezonLime,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun kindIcon(kind: NotificationKind): ImageVector = when (kind) {
    NotificationKind.COMMENT -> Icons.Rounded.ModeComment
    NotificationKind.FOLLOWER -> Icons.Rounded.PersonAdd
    NotificationKind.MESSAGE -> Icons.Rounded.MarkChatUnread
    NotificationKind.REPORT -> Icons.Rounded.Flag
}

private fun kindBadgeColor(kind: NotificationKind): Color = when (kind) {
    NotificationKind.COMMENT -> LezonPurple
    NotificationKind.FOLLOWER -> LezonLime
    NotificationKind.MESSAGE -> LezonPink
    NotificationKind.REPORT -> LezonDanger
}

private fun kindBadgeContentColor(kind: NotificationKind): Color = when (kind) {
    NotificationKind.FOLLOWER -> LezonDarkText
    else -> Color.White
}

private fun parseNotificationInstant(raw: String): Instant? {
    val value = raw.trim()
    if (value.isBlank()) return null
    return try {
        OffsetDateTime.parse(value).toInstant()
    } catch (_: Exception) {
        try {
            Instant.parse(value)
        } catch (_: Exception) {
            try {
                LocalDateTime.parse(value)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
            } catch (_: Exception) {
                null
            }
        }
    }
}

private fun relativeTimeLabel(instant: Instant): String {
    val now = Instant.now()
    val seconds = now.epochSecond - instant.epochSecond
    return when {
        seconds < 60 -> "agora"
        seconds < 3_600 -> "${seconds / 60} min"
        seconds < 86_400 -> "${seconds / 3_600} h"
        seconds < 604_800 -> "${seconds / 86_400} d"
        seconds < 2_592_000 -> "${seconds / 604_800} sem"
        else -> instant.atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR")))
    }
}
