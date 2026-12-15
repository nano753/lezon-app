package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import com.example.ui.components.LezonEmptyIllustration
import com.example.ui.components.LezonEmptyState
import com.example.ui.components.LezonErrorStateCard
import com.example.ui.components.LezonLogoMark
import com.example.ui.components.LezonSecondaryButton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPink
import com.example.ui.theme.LezonPurple
import com.example.ui.viewmodel.LezonUiState
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min

/** Quantas publicações entram por lote na paginação visual do feed. */
private const val HOME_FEED_BATCH = 8

/** A quantos itens do fim do lote o próximo lote é liberado sozinho. */
private const val HOME_FEED_PREFETCH_MARGIN = 3

/** Teto de autores na fileira de vídeos recentes do topo. */
private const val HOME_STORIES_LIMIT = 24

private data class HomeStory(
    val author: UserEntity,
    val video: VideoEntity,
    val isCurrentUser: Boolean
)

/**
 * Feed inicial da LEZON (v7), em formato de rede social vertical:
 * topo com a marca, fileira de vídeos recentes dos autores e publicações
 * em cartões. Só usa dados reais de [LezonUiState] — nenhum perfil, número
 * ou "story" inventado: a fileira do topo é derivada do vídeo mais recente
 * de cada autor e tocar nela abre aquele vídeo nos Reels.
 *
 * A mídia do cartão é só a capa (poster via Coil) ou uma superfície com
 * play e legenda; o vídeo pesado nunca toca aqui, tocar abre os Reels.
 */
@Composable
fun HomeFeedScreen(
    uiState: LezonUiState,
    onOpenReels: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenComments: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onShareVideo: (VideoEntity, UserEntity) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authorsById = remember(uiState.users, uiState.currentUserId, uiState.sessionEmail) {
        val map = uiState.users.associateBy { it.id }.toMutableMap()
        uiState.currentUser?.let { current ->
            if (current.id !in map) map[current.id] = current
        }
        map
    }
    val videos = remember(
        uiState.videos,
        uiState.users,
        uiState.follows,
        uiState.currentUserId,
        authorsById
    ) {
        homeFeedVideos(uiState, authorsById)
    }
    val stories = remember(videos, authorsById, uiState.currentUserId) {
        homeStories(videos, authorsById, uiState.currentUserId)
    }

    // Paginação visual simples: compõe um lote por vez e amplia o lote
    // quando a rolagem chega perto do fim (ou pelo botão no rodapé).
    var visibleCount by rememberSaveable { mutableIntStateOf(HOME_FEED_BATCH) }
    val displayedVideos = remember(videos, visibleCount) {
        videos.take(visibleCount.coerceAtLeast(1))
    }
    val listState = rememberLazyListState()
    val lastVisibleIndex by remember {
        derivedStateOf { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
    }
    LaunchedEffect(lastVisibleIndex, displayedVideos.size, videos.size) {
        if (displayedVideos.size < videos.size &&
            lastVisibleIndex >= displayedVideos.size - HOME_FEED_PREFETCH_MARGIN
        ) {
            visibleCount = min(videos.size, visibleCount + HOME_FEED_BATCH)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding()
            .testTag("home_feed_screen")
    ) {
        HomeFeedTopBar(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh
        )
        HorizontalDivider(color = LezonLine)

        val isLoading = (uiState.isInitialSyncing || uiState.isRefreshing) && videos.isEmpty()
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        CircularProgressIndicator(color = LezonLime)
                        Text(
                            text = "Carregando publicações da LEZON...",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Buscando os vídeos reais de Portel",
                            color = LezonMuted,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            videos.isEmpty() && uiState.loadErrorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LezonErrorStateCard(
                        message = uiState.loadErrorMessage,
                        onRetry = onRefresh
                    )
                }
            }

            videos.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    LezonEmptyState(
                        illustration = LezonEmptyIllustration.FEED,
                        title = "Nenhuma publicação ainda",
                        subtitle = "Quando alguém de Portel publicar um vídeo, ele aparece aqui. " +
                            "Toque em atualizar para buscar de novo.",
                        primaryActionLabel = "Atualizar",
                        onPrimaryAction = onRefresh,
                        primaryActionTestTag = "home_feed_empty_refresh_button"
                    )
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    if (uiState.loadErrorMessage != null) {
                        item(key = "home_feed_error") {
                            LezonErrorStateCard(
                                message = uiState.loadErrorMessage,
                                onRetry = onRefresh,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }

                    if (stories.isNotEmpty()) {
                        item(key = "home_feed_stories") {
                            HomeStoriesRow(
                                stories = stories,
                                onOpenReels = onOpenReels
                            )
                        }
                    }

                    items(displayedVideos, key = { it.id }) { video ->
                        val author = authorsById[video.authorId]
                        if (author != null) {
                            HomePostCard(
                                video = video,
                                author = author,
                                isLiked = video.id in uiState.likedVideoIds,
                                isSaved = video.id in uiState.savedVideoIds,
                                commentCount = uiState.commentCount(video.id),
                                onOpenReels = { onOpenReels(video.id) },
                                onOpenProfile = { onOpenProfile(author.id) },
                                onToggleLike = { onToggleLike(video.id) },
                                onOpenComments = { onOpenComments(video.id) },
                                onToggleSave = { onToggleSave(video.id) },
                                onShare = { onShareVideo(video, author) },
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }

                    item(key = "home_feed_footer") {
                        HomeFeedFooter(
                            displayedCount = displayedVideos.size,
                            totalCount = videos.size,
                            onLoadMore = {
                                visibleCount = min(videos.size, visibleCount + HOME_FEED_BATCH)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeFeedTopBar(
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Espaço reservado à direita para os botões de notificações e
            // mensagens que a MainActivity sobrepõe neste canto.
            .padding(start = 16.dp, end = 116.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LezonLogoMark(modifier = Modifier.size(38.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "LEZON",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp,
                maxLines = 1
            )
            Text(
                text = "Vídeos de Portel/PA",
                color = LezonMuted,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(LezonPanel2)
                .testTag("home_feed_refresh_button")
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    color = LezonLime,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Atualizar o feed",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeStoriesRow(
    stories: List<HomeStory>,
    onOpenReels: (String) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Vídeos recentes",
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "toque para assistir",
                color = LezonMuted,
                style = MaterialTheme.typography.labelMedium
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.testTag("home_feed_stories")
        ) {
            items(stories, key = { it.author.id }) { story ->
                HomeStoryItem(
                    story = story,
                    onClick = { onOpenReels(story.video.id) }
                )
            }
        }
    }
}

@Composable
private fun HomeStoryItem(
    story: HomeStory,
    onClick: () -> Unit
) {
    val author = story.author
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .semantics {
                contentDescription = "Assistir ao vídeo recente de @${author.username}"
            }
            .testTag("home_story_${author.id}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Anel gradiente roxo/lime próprio da LEZON.
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            colors = listOf(LezonPurple, LezonLime, LezonPurple)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(61.dp)
                        .clip(CircleShape)
                        .background(LezonBg),
                    contentAlignment = Alignment.Center
                ) {
                    UserAvatar(
                        user = author,
                        size = 57.dp,
                        fontSize = 18.sp,
                        borderWidth = 0.dp
                    )
                }
            }
            // Selo de play: deixa claro que abre o vídeo, não um story efêmero.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(LezonLime),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = LezonDarkText,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (story.isCurrentUser) "Você" else "@${author.username}",
            color = if (story.isCurrentUser) LezonLime else Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (story.isCurrentUser) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (story.isCurrentUser) {
            Text(
                text = "@${author.username}",
                color = LezonMuted,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HomePostCard(
    video: VideoEntity,
    author: UserEntity,
    isLiked: Boolean,
    isSaved: Boolean,
    commentCount: Int,
    onOpenReels: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = LezonPanel,
        border = BorderStroke(1.dp, LezonLine),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_post_${video.id}")
    ) {
        Column {
            // Cabeçalho do autor.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenProfile)
                        .padding(4.dp)
                        .semantics {
                            contentDescription = "Abrir o perfil de @${author.username}"
                        }
                        .testTag("home_post_author_${video.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        user = author,
                        size = 44.dp,
                        fontSize = 15.sp,
                        borderWidth = 1.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = author.name.ifBlank { "@${author.username}" },
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (author.verified) {
                                Spacer(modifier = Modifier.width(5.dp))
                                VerifiedBadge(size = 16.dp)
                            }
                        }
                        Text(
                            text = buildString {
                                append("@${author.username}")
                                if (author.city.isNotBlank()) append(" · ${author.city}")
                            },
                            color = LezonMuted,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val visibilityLabel = when (video.visibility) {
                    "private" -> "Só você"
                    "followers" -> "Seguidores"
                    else -> null
                }
                if (visibilityLabel != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LezonPanel2,
                        border = BorderStroke(1.dp, LezonLine)
                    ) {
                        Text(
                            text = visibilityLabel,
                            color = LezonLime,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Mídia grande: só a capa (Coil) ou superfície com play e
            // legenda. O vídeo em si só toca nos Reels.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF28124D), LezonPanel2)
                        )
                    )
                    .clickable(onClick = onOpenReels)
                    .semantics {
                        contentDescription = "Assistir ao vídeo de @${author.username} nos Reels"
                    }
                    .testTag("home_post_media_${video.id}")
            ) {
                if (video.posterUri.isNotBlank()) {
                    AsyncImage(
                        model = video.posterUri,
                        contentDescription = "Capa do vídeo de @${author.username}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 28.dp, end = 28.dp, top = 24.dp, bottom = 64.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(LezonLime.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = LezonLime,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        if (video.caption.isNotBlank()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = video.caption,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Rodapé sobre a mídia: convite para os Reels + áudio real.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = LezonLime
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = LezonDarkText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Assistir nos Reels",
                                    color = LezonDarkText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                        if (video.audio.isNotBlank()) {
                            Spacer(modifier = Modifier.weight(1f))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.widthIn(max = 170.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = video.audio,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Ações com contadores reais. Salvar não tem contador no
            // modelo de dados, então não mostramos número inventado.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomePostAction(
                    icon = Icons.Rounded.Favorite,
                    contentDescription = if (isLiked) "Descurtir" else "Curtir",
                    count = video.likes,
                    tint = if (isLiked) LezonPink else Color.White,
                    containerColor = if (isLiked) LezonPink.copy(alpha = 0.14f) else Color.Transparent,
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("home_post_like_${video.id}")
                )
                HomePostAction(
                    icon = Icons.AutoMirrored.Rounded.Comment,
                    contentDescription = "Comentários",
                    count = commentCount,
                    tint = Color.White,
                    onClick = onOpenComments,
                    modifier = Modifier.testTag("home_post_comment_${video.id}")
                )
                HomePostAction(
                    icon = Icons.Rounded.Share,
                    contentDescription = "Compartilhar",
                    count = video.shares,
                    tint = Color.White,
                    onClick = onShare,
                    modifier = Modifier.testTag("home_post_share_${video.id}")
                )
                Spacer(modifier = Modifier.weight(1f))
                HomePostAction(
                    icon = Icons.Rounded.Bookmark,
                    contentDescription = if (isSaved) "Remover dos salvos" else "Salvar",
                    count = null,
                    tint = if (isSaved) LezonLime else Color.White,
                    containerColor = if (isSaved) LezonLime.copy(alpha = 0.14f) else Color.Transparent,
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("home_post_save_${video.id}")
                )
            }

            // Legenda, hashtags, comentários e data.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)
                        ) {
                            append("@${author.username}")
                        }
                        if (video.caption.isNotBlank()) {
                            append("  ${video.caption}")
                        }
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )

                val hashtags = video.hashtags
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .map { if (it.startsWith("#")) it else "#$it" }
                if (hashtags.isNotEmpty()) {
                    Text(
                        text = hashtags.joinToString(" "),
                        color = LezonLime,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = when {
                        commentCount <= 0 -> "Ainda sem comentários · Comentar"
                        commentCount == 1 -> "Ver 1 comentário"
                        else -> "Ver todos os ${formatNumberPtBr(commentCount)} comentários"
                    },
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenComments)
                        .padding(vertical = 3.dp)
                        .testTag("home_post_view_comments_${video.id}")
                )

                val dateLabel = formatHomeDate(video.createdAt)
                if (dateLabel != null) {
                    Text(
                        text = dateLabel,
                        color = LezonMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun HomePostAction(
    icon: ImageVector,
    contentDescription: String,
    count: Int?,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp)
            .semantics { this.contentDescription = contentDescription },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        if (count != null) {
            Text(
                text = formatNumberPtBr(count),
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeFeedFooter(
    displayedCount: Int,
    totalCount: Int,
    onLoadMore: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp)
    ) {
        if (displayedCount < totalCount) {
            LezonSecondaryButton(
                text = "Carregar mais publicações",
                onClick = onLoadMore,
                modifier = Modifier.testTag("home_feed_load_more_button")
            )
            Text(
                text = "Mostrando $displayedCount de $totalCount publicações",
                color = LezonMuted,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
        } else if (totalCount > HOME_FEED_BATCH) {
            Text(
                text = "Você chegou ao fim das publicações carregadas",
                color = LezonMuted,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Vídeos que podem aparecer no feed inicial: sem removidos, sem autores
 * bloqueados ou desconhecidos, respeitando a visibilidade (privado só o
 * dono; seguidores só quem segue), do mais recente para o mais antigo.
 * Diferente de [LezonUiState.visibleFeedVideos], não filtra pela aba
 * Seguindo/Para você dos Reels — o feed inicial mostra as publicações.
 */
private fun homeFeedVideos(
    uiState: LezonUiState,
    authorsById: Map<String, UserEntity>
): List<VideoEntity> {
    return uiState.videos
        .filter { video ->
            val author = authorsById[video.authorId] ?: return@filter false
            if (video.removed || author.blocked) return@filter false
            if (video.visibility == "private" && video.authorId != uiState.currentUserId) {
                return@filter false
            }
            if (video.visibility == "followers" &&
                video.authorId != uiState.currentUserId &&
                !uiState.isFollowing(video.authorId)
            ) {
                return@filter false
            }
            true
        }
        .sortedWith(
            compareByDescending { video ->
                parseHomeInstant(video.createdAt)?.toEpochMilli() ?: Long.MIN_VALUE
            }
        )
}

/**
 * Fileira do topo derivada dos vídeos reais: um item por autor, com o
 * vídeo mais recente dele, ordenada pela recência — com o próprio perfil
 * primeiro, se ele tiver vídeo. Sem vídeo, sem item: nada é inventado.
 */
private fun homeStories(
    videos: List<VideoEntity>,
    authorsById: Map<String, UserEntity>,
    currentUserId: String
): List<HomeStory> {
    val latestByAuthor = LinkedHashMap<String, VideoEntity>()
    for (video in videos) {
        if (video.authorId !in latestByAuthor) {
            latestByAuthor[video.authorId] = video
        }
    }
    val stories = latestByAuthor.values.mapNotNull { video ->
        val author = authorsById[video.authorId] ?: return@mapNotNull null
        HomeStory(
            author = author,
            video = video,
            isCurrentUser = author.id == currentUserId
        )
    }
    val (mine, others) = stories.partition { it.isCurrentUser }
    return (mine + others).take(HOME_STORIES_LIMIT)
}

private fun parseHomeInstant(raw: String): Instant? {
    val value = raw.trim()
    if (value.isBlank()) return null
    return try {
        OffsetDateTime.parse(value).toInstant()
    } catch (_: Exception) {
        try {
            Instant.parse(value)
        } catch (_: Exception) {
            try {
                LocalDateTime.parse(value).atZone(ZoneId.systemDefault()).toInstant()
            } catch (_: Exception) {
                null
            }
        }
    }
}

/** Data amigável ("há 2 h") ou dd/MM/yyyy; null se não der para ler a data. */
private fun formatHomeDate(raw: String): String? {
    val instant = parseHomeInstant(raw) ?: return null
    val elapsed = Duration.between(instant, Instant.now())
    return when {
        elapsed.isNegative -> formatHomeAbsoluteDate(instant)
        elapsed.toMinutes() < 1 -> "agora"
        elapsed.toMinutes() < 60 -> "há ${elapsed.toMinutes()} min"
        elapsed.toHours() < 24 -> "há ${elapsed.toHours()} h"
        elapsed.toDays() < 7 -> "há ${elapsed.toDays()} d"
        else -> formatHomeAbsoluteDate(instant)
    }
}

private fun formatHomeAbsoluteDate(instant: Instant): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("pt", "BR"))
    return instant.atZone(ZoneId.systemDefault()).format(formatter)
}
