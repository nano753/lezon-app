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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import com.example.ui.components.DiscoverLoadingSkeleton
import com.example.ui.components.LezonDimens
import com.example.ui.components.LezonEmptyIllustration
import com.example.ui.components.LezonEmptyState
import com.example.ui.components.LezonPrimaryButton
import com.example.ui.components.LezonSecondaryButton
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.VideoGridTile
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonBlue
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPink
import com.example.ui.theme.LezonPurple
import com.example.ui.viewmodel.LezonUiState

private const val DISCOVER_PAGE_SIZE = 24

/** Hashtag real com a contagem de vídeos públicos que a usam. */
private data class DiscoverHashtag(
    val label: String,
    val videoCount: Int
)

private fun discoverHashtagLabel(raw: String): String {
    val clean = raw.trim().removePrefix("#")
    return if (clean.isBlank()) "" else "#$clean"
}

@Composable
fun DiscoverScreen(
    uiState: LezonUiState,
    onSearchQueryChanged: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onJumpToVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cleanQuery = remember(uiState.searchQuery) {
        uiState.searchQuery.trim().lowercase().removePrefix("@").removePrefix("#")
    }
    val isSearching = cleanQuery.isNotBlank()

    // Contagem real por hashtag (só vídeos públicos de contas não bloqueadas).
    val hashtagCounts = remember(uiState.videos, uiState.users) {
        val counts = linkedMapOf<String, Int>()
        val labels = mutableMapOf<String, String>()
        uiState.videos
            .filter { !it.removed && it.visibility == "public" && !uiState.userById(it.authorId).blocked }
            .forEach { video ->
                video.hashtags.map { it.trim().removePrefix("#").lowercase() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .forEach { key ->
                        counts[key] = (counts[key] ?: 0) + 1
                        if (key !in labels) {
                            labels[key] = discoverHashtagLabel(
                                video.hashtags.first { it.trim().removePrefix("#").lowercase() == key }
                            )
                        }
                    }
            }
        counts.entries
            .map { (key, count) -> DiscoverHashtag(label = labels[key] ?: "#$key", videoCount = count) }
            .sortedWith(compareByDescending<DiscoverHashtag> { it.videoCount }.thenBy { it.label })
    }
    val trendingTags = remember(hashtagCounts) { hashtagCounts.take(10) }
    val matchedHashtags = remember(hashtagCounts, cleanQuery) {
        if (!isSearching) emptyList()
        else hashtagCounts.filter { it.label.removePrefix("#").lowercase().contains(cleanQuery) }.take(8)
    }

    val trendingVideos = remember(uiState.videos, uiState.users) { uiState.discoverTrendingVideos() }

    val matchedUsers = remember(uiState.users, uiState.follows, cleanQuery) {
        if (!isSearching) emptyList()
        else uiState.users
            .filter { user ->
                !user.blocked &&
                    "${user.name} ${user.username} ${user.bio} ${user.city}".lowercase().contains(cleanQuery)
            }
            .sortedWith(
                compareByDescending<UserEntity> { uiState.followerCount(it.id) }
                    .thenBy { it.name.lowercase() }
            )
    }

    val matchedVideos = remember(uiState.videos, uiState.users, cleanQuery) {
        if (!isSearching) emptyList()
        else uiState.videos
            .filter { video ->
                !video.removed &&
                    video.visibility == "public" &&
                    !uiState.userById(video.authorId).blocked &&
                    "${video.caption} ${video.hashtags.joinToString(" ")} ${uiState.userById(video.authorId).username} ${uiState.userById(video.authorId).name}"
                        .lowercase()
                        .contains(cleanQuery)
            }
            .sortedByDescending { it.likes }
    }

    // Pessoas reais que a pessoa ainda não segue (só fora da busca).
    val suggestedUsers = remember(uiState.users, uiState.follows, uiState.currentUserId) {
        uiState.users
            .filter { !it.blocked && it.id != uiState.currentUserId && !uiState.isFollowing(it.id) }
            .sortedWith(
                compareByDescending<UserEntity> { uiState.followerCount(it.id) }
                    .thenBy { it.name.lowercase() }
            )
            .take(10)
    }

    // Paginação visual simples da grade; reinicia quando a busca muda.
    var visibleCount by rememberSaveable(cleanQuery) { mutableIntStateOf(DISCOVER_PAGE_SIZE) }
    val gridVideos = if (isSearching) matchedVideos else trendingVideos
    val visibleGridVideos = remember(gridVideos, visibleCount) { gridVideos.take(visibleCount) }
    val hasMoreVideos = gridVideos.size > visibleGridVideos.size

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Explorar",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "LEZON",
                    color = LezonLime,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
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
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input")
            )
        }

        if (trendingTags.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = LezonLime,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Hashtags em alta",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(modifier = Modifier.height(9.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 1.dp)
                ) {
                    items(trendingTags, key = { it.label.lowercase() }) { tag ->
                        val active = uiState.searchQuery.trim().equals(tag.label, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) LezonLime.copy(alpha = 0.14f) else LezonPanel2,
                            border = BorderStroke(1.dp, if (active) LezonLime else LezonLine),
                            modifier = Modifier
                                .clickable {
                                    // Tocar de novo na hashtag ativa limpa a busca.
                                    onSearchQueryChanged(if (active) "" else tag.label)
                                }
                                .semantics {
                                    role = Role.Button
                                    selected = active
                                    contentDescription =
                                        "Hashtag ${tag.label}, ${tag.videoCount} vídeos"
                                }
                                .testTag("trend_chip_${tag.label}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tag.label,
                                    color = if (active) LezonLime else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                                Text(
                                    text = formatNumberPtBr(tag.videoCount),
                                    color = if (active) LezonLime else LezonMuted,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isSearching) {
            item {
                Text(
                    text = "${matchedUsers.size} " +
                        (if (matchedUsers.size == 1) "pessoa" else "pessoas") +
                        " • ${matchedHashtags.size} " +
                        (if (matchedHashtags.size == 1) "hashtag" else "hashtags") +
                        " • ${matchedVideos.size} " +
                        (if (matchedVideos.size == 1) "vídeo" else "vídeos") +
                        " para “${uiState.searchQuery.trim()}”",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (matchedUsers.isNotEmpty()) {
                item { DiscoverSectionTitle("Pessoas") }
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

            if (matchedHashtags.isNotEmpty()) {
                item { DiscoverSectionTitle("Hashtags") }
                items(matchedHashtags, key = { it.label.lowercase() }) { tag ->
                    DiscoverHashtagRow(
                        tag = tag,
                        onClick = { onSearchQueryChanged(tag.label) }
                    )
                }
            }

            if (matchedVideos.isNotEmpty()) {
                item { DiscoverSectionTitle("Vídeos") }
            }

            if (matchedUsers.isEmpty() && matchedHashtags.isEmpty() && matchedVideos.isEmpty()) {
                item {
                    LezonEmptyState(
                        illustration = LezonEmptyIllustration.SEARCH,
                        title = "Nenhum resultado encontrado",
                        subtitle = "Não encontramos nada para “${uiState.searchQuery.trim()}”. Tente buscar por #Portel ou pelo @ de alguém."
                    )
                }
            }
        } else {
            if (suggestedUsers.isNotEmpty()) {
                item {
                    DiscoverSectionTitle("Quem seguir em Portel")
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 1.dp)
                    ) {
                        items(suggestedUsers, key = { it.id }) { user ->
                            SuggestedUserCard(
                                user = user,
                                followersCount = uiState.followerCount(user.id),
                                onFollow = { onToggleFollow(user.id) }
                            )
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Vídeos em alta",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                    if (trendingVideos.isNotEmpty()) {
                        Text(
                            text = "${formatNumberPtBr(trendingVideos.size)} vídeos",
                            color = LezonMuted,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (trendingVideos.isEmpty()) {
                item {
                    LezonEmptyState(
                        illustration = LezonEmptyIllustration.VIDEOS,
                        title = "Sem vídeos em alta ainda",
                        subtitle = "Assim que novos vídeos públicos forem publicados em Portel, eles vão aparecer aqui."
                    )
                }
            }
        }

        // Grade em mosaico (blocos variados) com os vídeos visíveis da página atual.
        val blocks = mosaicBlocks(visibleGridVideos)
        items(blocks, key = { block -> block.videos.joinToString("_") { it.id } }) { block ->
            DiscoverMosaicBlock(
                block = block,
                usernameFor = { uiState.userById(it.authorId).username },
                onVideoClick = onJumpToVideo
            )
        }

        if (hasMoreVideos) {
            item {
                LezonSecondaryButton(
                    text = "Mostrar mais vídeos (${gridVideos.size - visibleGridVideos.size} restantes)",
                    onClick = { visibleCount += DISCOVER_PAGE_SIZE },
                    height = LezonDimens.CompactButtonHeight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_show_more_button")
                )
            }
        } else if (gridVideos.size > DISCOVER_PAGE_SIZE) {
            item {
                Text(
                    text = "Você viu todos os ${formatNumberPtBr(gridVideos.size)} vídeos",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun DiscoverSectionTitle(title: String) {
    Text(
        text = title,
        color = Color.White,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(top = 6.dp)
    )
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
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(LezonLime, LezonPurple, LezonPink)
                        ),
                        shape = CircleShape
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                UserAvatar(user = user, size = 48.dp, fontSize = 15.sp, borderWidth = 0.dp)
            }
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
                Text(
                    text = "@${user.username} • ${formatNumberPtBr(followersCount)} seguidores",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (user.bio.isNotBlank()) {
                    Text(
                        text = user.bio,
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isSelf) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = LezonPanel2,
                    border = BorderStroke(1.dp, LezonLine)
                ) {
                    Text(
                        text = "Você",
                        color = LezonLime,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            } else {
                Button(
                    onClick = onToggleFollow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFollowing) LezonPanel2 else LezonLime,
                        contentColor = if (isFollowing) LezonLime else LezonDarkText
                    ),
                    border = if (isFollowing) BorderStroke(1.dp, LezonLine) else null,
                    shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("discover_follow_${user.id}")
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
private fun DiscoverHashtagRow(tag: DiscoverHashtag, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 10.dp)
                .testTag("discover_hashtag_${tag.label}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(LezonPanel2)
                    .border(1.dp, LezonLine, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tag,
                    contentDescription = null,
                    tint = LezonLime,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tag.label,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatNumberPtBr(tag.videoCount)} " +
                        if (tag.videoCount == 1) "vídeo" else "vídeos",
                    color = LezonMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        HorizontalDivider(color = LezonLine)
    }
}

@Composable
private fun SuggestedUserCard(
    user: UserEntity,
    followersCount: Int,
    onFollow: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LezonPanel,
        border = BorderStroke(1.dp, LezonLine),
        modifier = Modifier.width(138.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(LezonLime, LezonPurple, LezonPink)
                        ),
                        shape = CircleShape
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                UserAvatar(user = user, size = 62.dp, fontSize = 20.sp, borderWidth = 0.dp)
            }
            Spacer(modifier = Modifier.height(9.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = user.name,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (user.verified) {
                    VerifiedBadge(size = 14.dp)
                }
            }
            Text(
                text = "@${user.username}",
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatNumberPtBr(followersCount)} seguidores",
                color = LezonMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(10.dp))
            LezonPrimaryButton(
                text = "Seguir",
                onClick = onFollow,
                height = 38.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_suggested_follow_${user.id}")
            )
        }
    }
}

/**
 * Bloco do mosaico estilo Explorar: alterna um bloco grande (1 vídeo em
 * destaque + 2 empilhados) com uma fileira comum de 3, espelhando o lado
 * do destaque a cada ciclo. Só reorganiza os vídeos reais recebidos.
 */
private data class MosaicBlock(
    val videos: List<VideoEntity>,
    val bigFirst: Boolean,
    val isMosaic: Boolean
)

private fun mosaicBlocks(videos: List<VideoEntity>): List<MosaicBlock> {
    val blocks = mutableListOf<MosaicBlock>()
    var index = 0
    var cycle = 0
    while (index < videos.size) {
        // Bloco em mosaico: 1 vídeo grande (2 colunas) + 2 empilhados.
        if (videos.size - index >= 3) {
            blocks += MosaicBlock(
                videos = videos.subList(index, index + 3),
                bigFirst = cycle % 2 == 0,
                isMosaic = true
            )
            index += 3
            cycle++
        }
        // Depois do mosaico, até duas fileiras comuns de 3.
        repeat(2) {
            if (index < videos.size) {
                val end = minOf(index + 3, videos.size)
                blocks += MosaicBlock(
                    videos = videos.subList(index, end),
                    bigFirst = true,
                    isMosaic = false
                )
                index = end
            }
        }
    }
    return blocks
}

@Composable
private fun DiscoverMosaicBlock(
    block: MosaicBlock,
    usernameFor: (VideoEntity) -> String,
    onVideoClick: (String) -> Unit
) {
    if (!block.isMosaic) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            block.videos.forEach { video ->
                DiscoverVideoTile(
                    video = video,
                    authorUsername = usernameFor(video),
                    big = false,
                    onClick = { onVideoClick(video.id) },
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(3f / 4f)
                )
            }
            repeat(3 - block.videos.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        return
    }

    // Mosaico: vídeo grande ocupa 2 colunas e a altura de 2 fileiras;
    // os outros 2 ficam empilhados na coluna restante.
    val big = block.videos[0]
    val smalls = block.videos.drop(1)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 8f),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (block.bigFirst) {
            DiscoverVideoTile(
                video = big,
                authorUsername = usernameFor(big),
                big = true,
                onClick = { onVideoClick(big.id) },
                modifier = Modifier
                    .weight(2f)
                    .fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                smalls.take(2).forEach { video ->
                    DiscoverVideoTile(
                        video = video,
                        authorUsername = usernameFor(video),
                        big = false,
                        onClick = { onVideoClick(video.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                smalls.take(2).forEach { video ->
                    DiscoverVideoTile(
                        video = video,
                        authorUsername = usernameFor(video),
                        big = false,
                        onClick = { onVideoClick(video.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
            DiscoverVideoTile(
                video = big,
                authorUsername = usernameFor(big),
                big = true,
                onClick = { onVideoClick(big.id) },
                modifier = Modifier
                    .weight(2f)
                    .fillMaxHeight()
            )
        }
    }

}

@Composable
private fun DiscoverVideoTile(
    video: VideoEntity,
    authorUsername: String,
    big: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(LezonPanel2)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription =
                    "Assistir vídeo de @$authorUsername: ${video.caption.ifBlank { "sem legenda" }}"
            }
            .testTag("grid_video_${video.id}")
    ) {
        if (video.posterUri.isNotBlank()) {
            AsyncImage(
                model = video.posterUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Capa gerada do próprio vídeo: degradê da paleta + inicial da legenda.
            val coverColors = remember(video.id) {
                when ((video.id.hashCode() and Int.MAX_VALUE) % 4) {
                    0 -> listOf(LezonPurple.copy(alpha = 0.9f), Color(0xFF28124D), LezonPanel2)
                    1 -> listOf(LezonPink.copy(alpha = 0.75f), LezonPurple.copy(alpha = 0.8f), LezonPanel2)
                    2 -> listOf(LezonBlue.copy(alpha = 0.7f), LezonPurple.copy(alpha = 0.8f), LezonPanel2)
                    else -> listOf(LezonLime.copy(alpha = 0.55f), Color(0xFF1E3A12), LezonPanel2)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(colors = coverColors)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = video.caption.trim().take(1).uppercase().ifBlank { "L" },
                    color = Color.White.copy(alpha = 0.92f),
                    fontWeight = FontWeight.Black,
                    fontSize = if (big) 44.sp else 28.sp
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (big) 64.dp else 40.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(if (big) 28.dp else 22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(if (big) 18.dp else 14.dp)
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 6.dp)
        ) {
            if (big && video.caption.isNotBlank()) {
                Text(
                    text = video.caption,
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
            }
            Row(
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
                if (big) {
                    Text(
                        text = "• @$authorUsername",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Fileira de grade simples mantida para compatibilidade com outras telas. */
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
