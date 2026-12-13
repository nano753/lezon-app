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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import com.example.ui.components.DiscoverLoadingSkeleton
import com.example.ui.components.LezonDimens
import com.example.ui.components.LezonEmptyIllustration
import com.example.ui.components.LezonEmptyState
import com.example.ui.components.LezonPageHeader
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.VideoGridTile
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPink
import com.example.ui.viewmodel.LezonUiState

@Composable
fun DiscoverScreen(
    uiState: LezonUiState,
    onSearchQueryChanged: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onJumpToVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val trendingTags = remember(uiState.videos) { uiState.trendingHashtags() }
    val trendingVideos = remember(uiState.videos, uiState.users) { uiState.discoverTrendingVideos() }

    val cleanQuery = remember(uiState.searchQuery) {
        uiState.searchQuery.trim().lowercase().removePrefix("@").removePrefix("#")
    }

    val matchedUsers = remember(uiState.users, cleanQuery) {
        if (cleanQuery.isBlank()) emptyList()
        else uiState.users.filter { user ->
            !user.blocked && "${user.name} ${user.username} ${user.bio}".lowercase().contains(cleanQuery)
        }
    }

    val matchedVideos = remember(uiState.videos, uiState.users, cleanQuery) {
        if (cleanQuery.isBlank()) emptyList()
        else uiState.videos.filter { video ->
            !video.removed &&
                video.visibility == "public" &&
                "${video.caption} ${video.hashtags.joinToString(" ")} ${uiState.userById(video.authorId).username}"
                    .lowercase()
                    .contains(cleanQuery)
        }
    }

    val showSkeleton = (uiState.isInitialSyncing || uiState.isRefreshing) && uiState.videos.isEmpty() && uiState.users.isEmpty()
    if (showSkeleton) {
        DiscoverLoadingSkeleton(modifier = modifier)
        return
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LezonPageHeader(
                eyebrow = "DESCOBRIR",
                title = "O que está rolando em Portel"
            )
        }

        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = { Text("Buscar pessoas, #hashtags ou vídeos", color = LezonMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = LezonMuted
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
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
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input")
            )
        }

        if (trendingTags.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(trendingTags) { tag ->
                        val active = uiState.searchQuery.trim().equals(tag, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = LezonPanel2,
                            border = BorderStroke(1.dp, if (active) LezonLime else LezonLine),
                            modifier = Modifier
                                .clickable { onSearchQueryChanged(tag) }
                                .testTag("trend_chip_$tag")
                        ) {
                            Text(
                                text = tag,
                                color = if (active) LezonLime else Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        if (cleanQuery.isNotBlank()) {
            if (matchedUsers.isNotEmpty()) {
                item {
                    Text(
                        text = "Pessoas",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(matchedUsers, key = { it.id }) { user ->
                    DiscoverUserRow(
                        user = user,
                        followersCount = uiState.followerCount(user.id),
                        isSelf = user.id == uiState.currentUserId,
                        isFollowing = uiState.isFollowing(user.id),
                        onToggleFollow = { onToggleFollow(user.id) }
                    )
                }
            }

            if (matchedVideos.isNotEmpty()) {
                item {
                    Text(
                        text = "Vídeos",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                val rows = matchedVideos.chunked(3)
                items(rows) { rowVideos ->
                    VideoGridRow(
                        videos = rowVideos,
                        usernameFor = { uiState.userById(it.authorId).username },
                        onVideoClick = onJumpToVideo
                    )
                }
            }

            if (matchedUsers.isEmpty() && matchedVideos.isEmpty()) {
                item {
                    LezonEmptyState(
                        illustration = LezonEmptyIllustration.SEARCH,
                        title = "Nenhum resultado encontrado",
                        subtitle = "Não encontramos nada para “${uiState.searchQuery.trim()}”. Tente buscar por #Portel ou pelo @ de alguém."
                    )
                }
            }
        }

        item {
            Text(
                text = "Vídeos em alta",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
            )
        }

        if (trendingVideos.isEmpty()) {
            item {
                LezonEmptyState(
                    illustration = LezonEmptyIllustration.VIDEOS,
                    title = "Sem vídeos em alta ainda",
                    subtitle = "Assim que novos vídeos públicos forem publicados em Portel, eles vão aparecer aqui."
                )
            }
        } else {
            val trendingRows = trendingVideos.chunked(3)
            items(trendingRows) { rowVideos ->
                VideoGridRow(
                    videos = rowVideos,
                    usernameFor = { uiState.userById(it.authorId).username },
                    onVideoClick = onJumpToVideo
                )
            }
        }
    }
}

@Composable
private fun DiscoverUserRow(
    user: UserEntity,
    followersCount: Int,
    isSelf: Boolean,
    isFollowing: Boolean,
    onToggleFollow: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(user = user, size = 48.dp, fontSize = 15.sp)
            Column(modifier = Modifier.weight(1f)) {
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
                        VerifiedBadge(size = 16.dp)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "@${user.username}",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user.verified) {
                        VerifiedBadge(size = 14.dp)
                    }
                    Text(
                        text = "• ${formatNumberPtBr(followersCount)} seguidores",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!isSelf) {
                Button(
                    onClick = onToggleFollow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFollowing) LezonPanel2 else LezonPink,
                        contentColor = if (isFollowing) LezonLime else Color.White
                    ),
                    border = if (isFollowing) BorderStroke(1.dp, LezonLine) else null,
                    shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (isFollowing) "Seguindo" else "Seguir",
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        HorizontalDivider(color = LezonLine)
    }
}

@Composable
fun VideoGridRow(
    videos: List<VideoEntity>,
    usernameFor: (VideoEntity) -> String,
    onVideoClick: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        videos.forEach { video ->
            VideoGridTile(
                video = video,
                authorUsername = usernameFor(video),
                onClick = { onVideoClick(video.id) },
                modifier = Modifier.weight(1f)
            )
        }
        repeat(3 - videos.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
