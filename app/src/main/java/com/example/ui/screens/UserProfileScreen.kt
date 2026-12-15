package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatNumberPtBr
import com.example.ui.theme.*
import com.example.ui.viewmodel.LezonUiState

@Composable
fun UserProfileScreen(
    uiState: LezonUiState,
    userId: String,
    onBack: () -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenMessage: (String) -> Unit,
    onShareProfile: () -> Unit,
    onJumpToVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val user = uiState.users.firstOrNull { it.id == userId } ?: uiState.userById(userId)
    val isOwn = user.id == uiState.currentUserId
    val following = uiState.isFollowing(user.id)
    val videos = remember(uiState.videos, user.id, uiState.currentUserId, following) {
        uiState.videos.filter {
            it.authorId == user.id && !it.removed &&
                (it.visibility == "public" || isOwn || (it.visibility == "followers" && following))
        }.sortedByDescending { it.createdAt }
    }
    Column(modifier.fillMaxSize().background(LezonBg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", tint = Color.White) }
            Text("@${user.username}", color = Color.White, fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.titleLarge)
            if (user.verified) { Spacer(Modifier.width(6.dp)); VerifiedBadge(size = 20.dp) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(92.dp).clip(CircleShape)
                .border(3.dp, Brush.linearGradient(listOf(LezonLime, LezonPurple, LezonPink)), CircleShape)
                .padding(4.dp), contentAlignment = Alignment.Center) {
                UserAvatar(user = user, size = 82.dp, fontSize = 30.sp)
            }
            Spacer(Modifier.width(18.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceAround) {
                Stat(videos.size, "Publicações"); Stat(uiState.followerCount(user.id), "Seguidores")
                Stat(uiState.followingCount(user.id), "Seguindo")
            }
        }
        Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(user.name, color = Color.White, fontWeight = FontWeight.Bold)
                if (user.verified) { Spacer(Modifier.width(5.dp)); VerifiedBadge(size = 16.dp) }
            }
            if (user.bio.isNotBlank()) Text(user.bio, color = Color.White)
            Text(user.city, color = LezonMuted, style = MaterialTheme.typography.bodySmall)
            Text("${formatNumberPtBr(uiState.userLikes(user.id))} curtidas", color = LezonLime,
                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        }
        if (!isOwn) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onToggleFollow(user.id) }, modifier = Modifier.weight(1f).height(46.dp)
                    .testTag("user_profile_follow_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (following) LezonPanel2 else LezonLime,
                        contentColor = if (following) Color.White else LezonDarkText),
                    shape = RoundedCornerShape(13.dp)) {
                    Text(if (following) "Seguindo" else "Seguir", fontWeight = FontWeight.Black)
                }
                OutlinedButton(onClick = { onOpenMessage(user.id) }, modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(13.dp)) { Text("Mensagem", color = Color.White, fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = onShareProfile, modifier = Modifier.height(46.dp),
                    shape = RoundedCornerShape(13.dp)) { Text("Compartilhar", color = Color.White) }
            }
        }
        Spacer(Modifier.height(14.dp)); HorizontalDivider(color = LezonLine)
        if (videos.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                Text("Ainda não há publicações visíveis aqui.", color = LezonMuted)
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(videos, key = { it.id }) { video ->
                    Box(Modifier.aspectRatio(0.75f).background(LezonPanel2)
                        .clickable { onJumpToVideo(video.id) }) {
                        if (video.posterUri.isNotBlank()) {
                            AsyncImage(model = video.posterUri, contentDescription = video.caption,
                                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Box(Modifier.fillMaxSize().background(
                                Brush.verticalGradient(listOf(LezonPurple.copy(alpha = .75f), LezonBg))),
                                contentAlignment = Alignment.Center) {
                                Text(video.caption, color = Color.White, maxLines = 4,
                                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(8.dp))
                            }
                        }
                        Row(Modifier.align(Alignment.BottomStart).padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Icon(Icons.Rounded.Favorite, null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(formatNumberPtBr(video.likes), color = Color.White,
                                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(value: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(formatNumberPtBr(value), color = Color.White, fontWeight = FontWeight.Black,
            style = MaterialTheme.typography.titleMedium)
        Text(label, color = LezonMuted, style = MaterialTheme.typography.bodySmall)
    }
}
