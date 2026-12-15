package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import kotlin.math.abs
import kotlin.math.min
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
import com.example.data.local.CommentEntity
import com.example.data.local.VideoEntity
import com.example.ui.components.FeedLoadingSkeleton
import com.example.ui.components.FeedVideoCard
import com.example.ui.components.LezonDangerButton
import com.example.ui.components.LezonDimens
import com.example.ui.components.LezonEmptyIllustration
import com.example.ui.components.LezonEmptyState
import com.example.ui.components.LezonErrorStateCard
import com.example.ui.components.LezonIconCircleButton
import com.example.ui.components.LezonPrimaryButton
import com.example.ui.components.LezonSecondaryButton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatIsoDatePtBr
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.viewmodel.FeedTab
import com.example.ui.viewmodel.LezonUiState
import com.example.util.LezonShareHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    uiState: LezonUiState,
    isFeedRouteActive: Boolean,
    onSelectFeedTab: (FeedTab) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenCreate: () -> Unit,
    onRefresh: () -> Unit,
    onToggleLike: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onVideoShared: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenComments: (String) -> Unit,
    onCloseComments: () -> Unit,
    onAddComment: (String) -> Unit,
    onOpenReport: (String) -> Unit,
    onCloseReport: () -> Unit,
    onSubmitReport: (reason: String, details: String) -> Unit,
    onOpenUpdateLink: (String) -> Unit,
    onDismissOptionalUpdate: () -> Unit,
    onConsumeJumpToVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val videos = remember(uiState.videos, uiState.users, uiState.follows, uiState.feedTab, uiState.currentUserId) {
        uiState.visibleFeedVideos()
    }
    // Paginação visual: compõe só um lote por vez (o pager pré-carrega a
    // página vizinha) e amplia o lote conforme o usuário chega perto do fim.
    // A lista real continua inteira em [videos]; nada é escondido de vez.
    var visibleCount by rememberSaveable(uiState.feedTab) { mutableIntStateOf(FEED_PAGE_BATCH) }
    val displayedVideos = remember(videos, visibleCount) {
        videos.take(visibleCount.coerceAtLeast(1))
    }
    val pagerState = rememberPagerState(pageCount = { displayedVideos.size })

    LaunchedEffect(pagerState.currentPage, displayedVideos.size, videos.size) {
        if (displayedVideos.size < videos.size &&
            pagerState.currentPage >= displayedVideos.size - FEED_PREFETCH_MARGIN
        ) {
            visibleCount = min(videos.size, visibleCount + FEED_PAGE_BATCH)
        }
    }

    LaunchedEffect(uiState.jumpToVideoId, videos, visibleCount) {
        val targetId = uiState.jumpToVideoId
        if (!targetId.isNullOrBlank() && videos.isNotEmpty()) {
            val idx = videos.indexOfFirst { it.id == targetId }
            when {
                idx < 0 -> onConsumeJumpToVideo()
                // Alvo fora do lote atual: amplia até ele e espera a
                // recomposição (este efeito roda de novo com o lote novo).
                idx >= visibleCount -> visibleCount = idx + FEED_PAGE_BATCH
                else -> {
                    pagerState.scrollToPage(idx)
                    onConsumeJumpToVideo()
                }
            }
        }
    }

    LaunchedEffect(uiState.feedTab) {
        if (videos.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val showFeedSkeleton = (uiState.isInitialSyncing || uiState.isRefreshing) && videos.isEmpty()
        if (showFeedSkeleton) {
            FeedLoadingSkeleton(modifier = Modifier.fillMaxSize())
        } else if (videos.isEmpty() && uiState.loadErrorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LezonBg)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                LezonErrorStateCard(
                    message = uiState.loadErrorMessage,
                    onRetry = onRefresh
                )
            }
        } else if (videos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LezonBg),
                contentAlignment = Alignment.Center
            ) {
                LezonEmptyState(
                    illustration = LezonEmptyIllustration.FEED,
                    title = if (uiState.feedTab == FeedTab.FOLLOWING) {
                        "Seu feed de seguidos está vazio"
                    } else {
                        "Nada por aqui ainda"
                    },
                    subtitle = if (uiState.feedTab == FeedTab.FOLLOWING) {
                        "Siga criadores de Portel para ver os novos vídeos deles aqui."
                    } else {
                        "Publique o primeiro vídeo ou atualize para descobrir novidades de Portel."
                    },
                    primaryActionLabel = "Criar vídeo",
                    onPrimaryAction = onOpenCreate,
                    primaryActionTestTag = "feed_empty_create_button",
                    secondaryActionLabel = "Atualizar",
                    onSecondaryAction = onRefresh,
                    secondaryActionTestTag = "feed_empty_refresh_button"
                )
            }
        } else {
            VerticalPager(
                state = pagerState,
                // Vizinhas compostas para pré-carregar pausadas/mudas;
                // só a página atual toca (com som).
                beyondViewportPageCount = 1,
                key = { index -> displayedVideos[index].id },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val video = displayedVideos[page]
                val author = uiState.userById(video.authorId)
                val isCurrentPage = pagerState.currentPage == page && isFeedRouteActive
                val isNeighborPage = abs(page - pagerState.currentPage) <= 1 && isFeedRouteActive

                FeedVideoCard(
                    video = video,
                    author = author,
                    currentUserId = uiState.currentUserId,
                    isActive = isCurrentPage,
                    shouldPreload = isNeighborPage,
                    isLiked = video.id in uiState.likedVideoIds,
                    isSaved = video.id in uiState.savedVideoIds,
                    isFollowing = uiState.isFollowing(author.id),
                    commentCount = uiState.commentCount(video.id),
                    hasNextVideo = page < videos.lastIndex,
                    onAdvanceNextVideo = {
                        if (page + 1 < videos.size) {
                            scope.launch {
                                if (page + 1 >= displayedVideos.size) {
                                    visibleCount = min(
                                        videos.size,
                                        page + 1 + FEED_PAGE_BATCH
                                    )
                                    yield()
                                }
                                pagerState.animateScrollToPage(page + 1)
                            }
                        }
                    },
                    onToggleLike = { onToggleLike(video.id) },
                    onOpenComments = { onOpenComments(video.id) },
                    onToggleSave = { onToggleSave(video.id) },
                    onShare = {
                        LezonShareHelper.shareText(
                            context = context,
                            subject = "LEZON @${author.username}",
                            text = LezonShareHelper.buildVideoShareText(video, author),
                            chooserTitle = "Compartilhar vídeo na LEZON"
                        )
                        onVideoShared(video.id)
                    },
                    onOpenReport = { onOpenReport(video.id) },
                    onToggleFollow = { onToggleFollow(author.id) }
                )
            }
        }

        // Top overlay header: Admin shortcut | Seguindo / Para você | Search
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LezonIconCircleButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Abrir configurações",
                    onClick = onOpenSettings,
                    containerColor = Color.Black.copy(alpha = 0.34f),
                    size = 44.dp,
                    modifier = Modifier.testTag("feed_settings_shortcut")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FeedHeaderTab(
                        title = "Seguindo",
                        selected = uiState.feedTab == FeedTab.FOLLOWING,
                        onClick = { onSelectFeedTab(FeedTab.FOLLOWING) },
                        modifier = Modifier.testTag("feed_tab_following")
                    )
                    FeedHeaderTab(
                        title = "Para você",
                        selected = uiState.feedTab == FeedTab.FOR_YOU,
                        onClick = { onSelectFeedTab(FeedTab.FOR_YOU) },
                        modifier = Modifier.testTag("feed_tab_foryou")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LezonIconCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Atualizar feed",
                        onClick = onRefresh,
                        containerColor = Color.Black.copy(alpha = 0.34f),
                        size = 44.dp,
                        modifier = Modifier.testTag("feed_refresh_shortcut")
                    )
                    LezonIconCircleButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = "Buscar",
                        onClick = onOpenDiscover,
                        containerColor = Color.Black.copy(alpha = 0.34f),
                        size = 44.dp,
                        modifier = Modifier.testTag("feed_discover_shortcut")
                    )
                }
            }
        }

        val optionalUpdate = uiState.visibleUpdateNotice?.takeIf { !it.obrigatoria }
        if (optionalUpdate != null) {
            OptionalUpdateBannerCard(
                versionName = optionalUpdate.versaoNome,
                message = optionalUpdate.mensagem,
                onUpdateNow = { onOpenUpdateLink(optionalUpdate.linkDownload) },
                onDismiss = onDismissOptionalUpdate,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 74.dp, start = 14.dp, end = 14.dp)
            )
        }
    }

    // Comments Bottom Sheet
    val commentsVideoId = uiState.commentsSheetVideoId
    if (commentsVideoId != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val comments = remember(uiState.comments, commentsVideoId) {
            uiState.comments.filter { it.videoId == commentsVideoId }
        }
        var commentText by rememberSaveable(commentsVideoId) { mutableStateOf("") }
        val commentsListState = rememberLazyListState()
        var scrollToNewComment by remember(commentsVideoId) { mutableStateOf(false) }

        // Depois de enviar, rola até o comentário novo quando ele entra na
        // lista (inserção otimista/confirmação ficam no repositório).
        LaunchedEffect(comments.size, scrollToNewComment) {
            if (scrollToNewComment && comments.isNotEmpty()) {
                commentsListState.animateScrollToItem(comments.lastIndex)
                scrollToNewComment = false
            }
        }

        fun sendComment() {
            val text = commentText.trim()
            if (text.isEmpty()) return
            onAddComment(text)
            // Limpa só depois de entregar o comentário para envio.
            commentText = ""
            scrollToNewComment = true
        }

        ModalBottomSheet(
            onDismissRequest = onCloseComments,
            sheetState = sheetState,
            containerColor = LezonPanel,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp, max = 560.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${comments.size} comentário${if (comments.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    IconButton(onClick = onCloseComments) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar comentários",
                            tint = Color.White
                        )
                    }
                }
                HorizontalDivider(color = LezonLine)

                if (comments.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        LezonEmptyState(
                            illustration = LezonEmptyIllustration.COMMENTS,
                            title = "Nenhum comentário ainda",
                            subtitle = "Quebre o gelo e deixe o primeiro comentário deste vídeo."
                        )
                    }
                } else {
                    LazyColumn(
                        state = commentsListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            comments,
                            key = { it.id },
                            contentType = { "comment" }
                        ) { comment ->
                            CommentItemRow(
                                comment = comment,
                                author = uiState.userById(comment.authorId)
                            )
                        }
                    }
                }

                HorizontalDivider(color = LezonLine)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LezonBg)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it.take(240) },
                        placeholder = { Text("Comente com respeito...", color = LezonMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendComment() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LezonLime,
                            unfocusedBorderColor = LezonLine,
                            focusedContainerColor = LezonPanel,
                            unfocusedContainerColor = LezonPanel,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input")
                    )
                    LezonPrimaryButton(
                        text = "Enviar",
                        onClick = { sendComment() },
                        enabled = commentText.isNotBlank(),
                        height = 52.dp,
                        modifier = Modifier.testTag("comment_send_button")
                    )
                }
            }
        }
    }

    // Report Modal Dialog
    val reportVideoId = uiState.reportModalVideoId
    if (reportVideoId != null) {
        val reasons = listOf(
            "Música ou conteúdo com direitos autorais",
            "Ofensa ou assédio",
            "Conteúdo impróprio",
            "Golpe ou propaganda enganosa",
            "Outro motivo"
        )
        var selectedReason by rememberSaveable(reportVideoId) { mutableStateOf(reasons.first()) }
        var details by rememberSaveable(reportVideoId) { mutableStateOf("") }

        Dialog(onDismissRequest = onCloseReport) {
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
                        text = "Denunciar vídeo",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Conte o motivo. O administrador da LEZON vai analisar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LezonMuted
                    )

                    reasons.forEach { reason ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selectedReason == reason) LezonPanel2 else Color.Transparent)
                                .clickable { selectedReason = reason }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = LezonLime,
                                    unselectedColor = LezonMuted
                                )
                            )
                            Text(
                                text = reason,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it.take(300) },
                        label = { Text("Detalhes") },
                        placeholder = { Text("Explique rapidinho (opcional)", color = LezonMuted) },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LezonLime,
                            unfocusedBorderColor = LezonLine,
                            focusedContainerColor = LezonBg,
                            unfocusedContainerColor = LezonBg,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = LezonLime,
                            unfocusedLabelColor = LezonMuted
                        ),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_details_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LezonSecondaryButton(
                            text = "Cancelar",
                            onClick = onCloseReport,
                            height = LezonDimens.CompactButtonHeight,
                            modifier = Modifier.weight(1f)
                        )
                        LezonDangerButton(
                            text = "Enviar denúncia",
                            onClick = { onSubmitReport(selectedReason, details) },
                            height = LezonDimens.CompactButtonHeight,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_submit_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedHeaderTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 34.dp else 0.dp,
        animationSpec = tween(durationMillis = 220),
        label = "feedHeaderTabWidth"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .width(indicatorWidth)
                .height(3.dp)
                .background(LezonLime, RoundedCornerShape(999.dp))
        )
    }
}

@Composable
private fun CommentItemRow(
    comment: CommentEntity,
    author: com.example.data.local.UserEntity
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.Top
    ) {
        UserAvatar(user = author, size = 40.dp, fontSize = 13.sp)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "@${author.username}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
                if (author.verified) {
                    VerifiedBadge(size = 15.dp)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = comment.text,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatIsoDatePtBr(comment.createdAt),
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun OptionalUpdateBannerCard(
    versionName: String,
    message: String,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LezonPanel.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, LezonLime.copy(alpha = 0.55f)),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("optional_update_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (versionName.isNotBlank()) "Atualização disponível ($versionName)" else "Atualização disponível",
                    color = LezonLime,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("optional_update_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar aviso de atualização",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (message.isNotBlank()) {
                Text(
                    text = message,
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            LezonPrimaryButton(
                text = "Atualizar agora",
                onClick = onUpdateNow,
                height = LezonDimens.CompactButtonHeight,
                modifier = Modifier.testTag("optional_update_now_button")
            )
        }
    }
}

private const val FEED_PAGE_BATCH = 12
private const val FEED_PREFETCH_MARGIN = 4
