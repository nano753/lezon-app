package com.example.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.os.Build
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPink
import com.example.ui.theme.LezonPurple
import kotlinx.coroutines.delay

fun buildCssFilterColorMatrix(
    saturatePercent: Int,
    brightnessPercent: Int,
    contrastPercent: Int
): ColorMatrix {
    val sat = saturatePercent / 100f
    val bright = brightnessPercent / 100f
    val contrast = contrastPercent / 100f

    val satMatrix = ColorMatrix().apply { setSaturation(sat) }

    // Contrast & brightness combined: out = contrast * bright * in + 128 * (1 - contrast)
    val scale = contrast * bright
    val translate = 128f * (1f - contrast)
    val bcMatrix = ColorMatrix(
        floatArrayOf(
            scale, 0f, 0f, 0f, translate,
            0f, scale, 0f, 0f, translate,
            0f, 0f, scale, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    satMatrix.postConcat(bcMatrix)
    return satMatrix
}

@OptIn(UnstableApi::class)
@Composable
fun LezonVideoSurface(
    videoUri: String,
    isActive: Boolean,
    saturate: Int,
    brightness: Int,
    contrast: Int,
    startMuted: Boolean = true,
    onProgressChanged: ((Float) -> Unit)? = null,
    onTapPlayToggle: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (!isActive) {
        Box(
            modifier = modifier.background(Color(0xFF111111))
        )
        return
    }

    val context = LocalContext.current
    var userPaused by remember(videoUri, isActive) { mutableStateOf(false) }
    var isMuted by remember(videoUri) { mutableStateOf(startMuted) }
    var hasPlaybackError by remember(videoUri) { mutableStateOf(false) }

    val exoPlayer = remember(videoUri) {
        val renderersFactory = DefaultRenderersFactory(context).apply {
            setEnableDecoderFallback(true)
        }
        ExoPlayer.Builder(context, renderersFactory).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = if (startMuted) 0f else 1f
            setMediaItem(MediaItem.fromUri(videoUri))
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                hasPlaybackError = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    hasPlaybackError = false
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(isActive, userPaused) {
        exoPlayer.playWhenReady = isActive && !userPaused
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        exoPlayer.playWhenReady = false
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        exoPlayer.playWhenReady = isActive && !userPaused
    }

    LaunchedEffect(exoPlayer, isActive, userPaused) {
        while (isActive && !userPaused) {
            val dur = exoPlayer.duration
            val pos = exoPlayer.currentPosition
            if (dur > 0) {
                onProgressChanged?.invoke((pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
            }
            delay(120)
        }
    }

    val filterModifier = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        (saturate != 100 || brightness != 100 || contrast != 100)
    ) {
        val cm = remember(saturate, brightness, contrast) {
            buildCssFilterColorMatrix(saturate, brightness, contrast)
        }
        Modifier.graphicsLayer {
            renderEffect = RenderEffect
                .createColorFilterEffect(ColorMatrixColorFilter(cm))
                .asComposeRenderEffect()
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(
                if (onTapPlayToggle != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (hasPlaybackError) {
                            hasPlaybackError = false
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        } else if (exoPlayer.isPlaying) {
                            userPaused = true
                            exoPlayer.pause()
                            onTapPlayToggle(false)
                        } else {
                            userPaused = false
                            isMuted = false
                            exoPlayer.volume = 1f
                            exoPlayer.play()
                            onTapPlayToggle(true)
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(
                    com.example.R.layout.lezon_player_view,
                    null,
                    false
                ) as PlayerView).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    setKeepContentOnPlayerReset(true)
                    player = exoPlayer
                }
            },
            update = { playerView ->
                if (playerView.player !== exoPlayer) {
                    playerView.player = exoPlayer
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .then(filterModifier)
        )

        if (hasPlaybackError) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF28124D), LezonPanel2)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = "Não foi possível carregar o vídeo",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Toque para tentar novamente",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun FeedVideoCard(
    video: VideoEntity,
    author: UserEntity,
    currentUserId: String,
    isActive: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    commentCount: Int,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onOpenReport: () -> Unit,
    onToggleFollow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var progress by remember(video.id) { mutableFloatStateOf(0f) }
    var flashIcon by remember { mutableStateOf<ImageVector?>(null) }

    LaunchedEffect(flashIcon) {
        if (flashIcon != null) {
            delay(450)
            flashIcon = null
        }
    }

    val discRotation by rememberInfiniteTransition(label = "discSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discAngle"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF111111))
    ) {
        LezonVideoSurface(
            videoUri = video.videoUri,
            isActive = isActive,
            saturate = video.filterSaturate,
            brightness = video.filterBrightness,
            contrast = video.filterContrast,
            startMuted = true,
            onProgressChanged = { progress = it },
            onTapPlayToggle = { playing ->
                flashIcon = if (playing) Icons.Rounded.PlayArrow else Icons.Rounded.Pause
            },
            modifier = Modifier.fillMaxSize()
        )

        // Bottom dark gradient shade
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.48f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                    )
                )
        )

        // Optional overlay text
        if (video.overlayText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 112.dp, start = 28.dp, end = 28.dp)
                    .rotate(-2f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = video.overlayText,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Optional sticker
        if (video.sticker.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 188.dp, start = 18.dp)
                    .rotate(-4f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(LezonLime)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = video.sticker,
                    color = LezonDarkText,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
            }
        }

        // Play / Pause flash indicator
        if (flashIcon != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = flashIcon!!,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(50.dp)
                )
            }
        }

        // Bottom-left metadata (username, caption, hashtags, audio)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 92.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "@${author.username}",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
                if (author.verified) {
                    VerifiedBadge(size = 17.dp)
                }
            }
            Text(
                text = video.caption,
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge
            )
            if (video.hashtags.isNotEmpty()) {
                Text(
                    text = video.hashtags.joinToString(" "),
                    color = LezonLime,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(discRotation)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                colors = listOf(LezonLime, LezonPurple, LezonLime)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = video.audio,
                    color = Color(0xFFEEEEEE),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Right-side action column
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.padding(bottom = 6.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                UserAvatar(user = author, size = 52.dp, fontSize = 17.sp)
                if (author.id != currentUserId) {
                    Box(
                        modifier = Modifier
                            .offset(y = 10.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isFollowing) LezonLime else LezonPink)
                            .clickable(onClick = onToggleFollow)
                            .testTag("feed_follow_button_${author.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isFollowing) "✓" else "+",
                            color = if (isFollowing) LezonDarkText else Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            FeedActionBubble(
                icon = Icons.Rounded.Favorite,
                label = formatNumberPtBr(video.likes),
                contentDescription = "Curtir",
                bubbleColor = if (isLiked) LezonPink else Color(0x9E14141E),
                onClick = onToggleLike,
                testTag = "like_button_${video.id}"
            )
            FeedActionBubble(
                icon = Icons.AutoMirrored.Rounded.Comment,
                label = formatNumberPtBr(commentCount),
                contentDescription = "Comentários",
                bubbleColor = Color(0x9E14141E),
                onClick = onOpenComments,
                testTag = "comments_button_${video.id}"
            )
            FeedActionBubble(
                icon = Icons.Rounded.Bookmark,
                label = if (isSaved) "Salvo" else "Salvar",
                contentDescription = "Salvar",
                bubbleColor = if (isSaved) LezonPurple else Color(0x9E14141E),
                onClick = onToggleSave,
                testTag = "save_button_${video.id}"
            )
            FeedActionBubble(
                icon = Icons.Rounded.Share,
                label = formatNumberPtBr(video.shares),
                contentDescription = "Compartilhar",
                bubbleColor = Color(0x9E14141E),
                onClick = onShare,
                testTag = "share_button_${video.id}"
            )
            FeedActionBubble(
                icon = Icons.Rounded.Flag,
                label = "Denunciar",
                contentDescription = "Denunciar",
                bubbleColor = Color(0x9E14141E),
                onClick = onOpenReport,
                testTag = "report_button_${video.id}"
            )
        }

        // Bottom playback progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .align(Alignment.BottomCenter)
                .background(Color.White.copy(alpha = 0.22f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(LezonLime, LezonPurple)
                        )
                    )
            )
        }
    }
}

@Composable
private fun FeedActionBubble(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    bubbleColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(bubbleColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
