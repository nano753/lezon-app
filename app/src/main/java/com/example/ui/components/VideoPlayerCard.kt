package com.example.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.content.Context
import android.os.Build
import android.view.LayoutInflater
import java.io.File
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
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

/**
 * Cache de mídia compartilhado do app (um só, no cacheDir): o vídeo que a
 * página vizinha pré-carregou não é baixado de novo ao virar página atual,
 * e voltar a um vídeo já visto sai do disco. Teto de 200 MB com despejo
 * dos menos usados; usa applicationContext para não segurar nenhuma tela.
 */
@OptIn(UnstableApi::class)
private object LezonMediaCache {
    @Volatile
    private var cache: SimpleCache? = null

    fun get(context: Context): SimpleCache =
        cache ?: synchronized(this) {
            cache ?: SimpleCache(
                File(context.applicationContext.cacheDir, "lezon_video_cache"),
                LeastRecentlyUsedCacheEvictor(200L * 1024 * 1024),
                StandaloneDatabaseProvider(context.applicationContext)
            ).also { cache = it }
        }

    fun mediaSourceFactory(context: Context): DefaultMediaSourceFactory {
        val upstream = DefaultDataSource.Factory(context.applicationContext)
        val cacheDataSource = CacheDataSource.Factory()
            .setCache(get(context))
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        return DefaultMediaSourceFactory(context.applicationContext)
            .setDataSourceFactory(cacheDataSource)
    }
}

@OptIn(UnstableApi::class)
@Composable
fun LezonVideoSurface(
    videoUri: String,
    isActive: Boolean,
    shouldPreload: Boolean = false,
    saturate: Int,
    brightness: Int,
    contrast: Int,
    startMuted: Boolean = true,
    isBlurred: Boolean = false,
    restartTrigger: Int = 0,
    onProgressChanged: ((Float) -> Unit)? = null,
    onTapPlayToggle: ((Boolean) -> Unit)? = null,
    onDoubleTapLike: ((Offset) -> Unit)? = null,
    onVideoEnded: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Fora da janela do feed (nem atual, nem vizinha): sem player nenhum.
    // Vizinha com shouldPreload: player preparado, pausado e mudo.
    if (!isActive && !shouldPreload) {
        Box(
            modifier = modifier.background(Color(0xFF111111))
        )
        return
    }

    val context = LocalContext.current
    var userPaused by remember(videoUri, isActive) { mutableStateOf(false) }
    var isMuted by remember(videoUri) { mutableStateOf(startMuted) }
    var hasPlaybackError by remember(videoUri) { mutableStateOf(false) }
    val currentOnVideoEnded by rememberUpdatedState(onVideoEnded)
    val shouldLoop = onVideoEnded == null

    val exoPlayer = remember(videoUri, shouldLoop) {
        val renderersFactory = DefaultRenderersFactory(context).apply {
            setEnableDecoderFallback(true)
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(2_000, 15_000, 500, 1_000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        ExoPlayer.Builder(context, renderersFactory)
            .setLoadControl(loadControl)
            .build().apply {
                repeatMode = if (shouldLoop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                // Só a página atual faz som; pré-carga nasce muda e pausada.
                volume = if (isActive && !startMuted) 1f else 0f
                playWhenReady = false
                val mediaItem = MediaItem.fromUri(videoUri)
                if (videoUri.startsWith("http://") || videoUri.startsWith("https://")) {
                    setMediaSource(
                        LezonMediaCache.mediaSourceFactory(context)
                            .createMediaSource(mediaItem)
                    )
                } else {
                    // Arquivo local/content: sem passar pelo cache de rede.
                    setMediaItem(mediaItem)
                }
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
                } else if (playbackState == Player.STATE_ENDED) {
                    currentOnVideoEnded?.invoke()
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(restartTrigger) {
        if (restartTrigger > 0) {
            userPaused = false
            exoPlayer.seekTo(0)
            exoPlayer.playWhenReady = isActive
        }
    }

    LaunchedEffect(isActive, userPaused, isBlurred) {
        exoPlayer.playWhenReady = isActive && !userPaused && !isBlurred
    }

    LaunchedEffect(isActive, isMuted) {
        exoPlayer.volume = if (isActive && !isMuted) 1f else 0f
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        exoPlayer.playWhenReady = false
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        exoPlayer.playWhenReady = isActive && !userPaused && !isBlurred
    }

    LaunchedEffect(exoPlayer, isActive, userPaused, isBlurred) {
        while (isActive && !userPaused && !isBlurred) {
            val dur = exoPlayer.duration
            val pos = exoPlayer.currentPosition
            if (dur > 0) {
                onProgressChanged?.invoke((pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
            }
            delay(120)
        }
    }

    val hasColorFilter = saturate != 100 || brightness != 100 || contrast != 100
    val filterModifier = if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        (hasColorFilter || isBlurred)
    ) {
        val cm = remember(saturate, brightness, contrast) {
            buildCssFilterColorMatrix(saturate, brightness, contrast)
        }
        Modifier.graphicsLayer {
            val colorEffect = if (hasColorFilter) {
                RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
            } else {
                null
            }
            val blurEffect = if (isBlurred) {
                RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP)
            } else {
                null
            }
            val combined = when {
                blurEffect != null && colorEffect != null ->
                    RenderEffect.createChainEffect(blurEffect, colorEffect)
                blurEffect != null -> blurEffect
                else -> colorEffect
            }
            renderEffect = combined?.asComposeRenderEffect()
        }
    } else {
        Modifier
    }

    val currentOnTapPlayToggle by rememberUpdatedState(onTapPlayToggle)
    val currentOnDoubleTapLike by rememberUpdatedState(onDoubleTapLike)

    Box(
        modifier = modifier
            .then(
                if (onTapPlayToggle != null || onDoubleTapLike != null) {
                    Modifier.pointerInput(exoPlayer) {
                        detectTapGestures(
                            onTap = {
                                if (hasPlaybackError) {
                                    hasPlaybackError = false
                                    exoPlayer.prepare()
                                    exoPlayer.playWhenReady = true
                                } else if (!isActive) {
                                    // Página vizinha pré-carregada não toca no toque.
                                    Unit
                                } else if (exoPlayer.isPlaying) {
                                    userPaused = true
                                    exoPlayer.pause()
                                    currentOnTapPlayToggle?.invoke(false)
                                } else {
                                    userPaused = false
                                    isMuted = false
                                    exoPlayer.volume = 1f
                                    exoPlayer.play()
                                    currentOnTapPlayToggle?.invoke(true)
                                }
                            },
                            onDoubleTap = currentOnDoubleTapLike?.let { callback ->
                                { offset ->
                                    callback(offset)
                                }
                            }
                        )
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(28.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = LezonLime,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = "Não foi possível carregar este vídeo",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Verifique sua conexão e toque na tela para tentar novamente",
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
    shouldPreload: Boolean = false,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    commentCount: Int,
    hasNextVideo: Boolean = false,
    onAdvanceNextVideo: () -> Unit = {},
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
    var showEndCard by remember(video.id) { mutableStateOf(false) }
    var restartTrigger by remember(video.id) { mutableIntStateOf(0) }
    var endCardTimerKey by remember(video.id) { mutableIntStateOf(0) }
    var nextHeartId by remember { mutableIntStateOf(0) }
    val heartBursts = remember(video.id) { mutableStateListOf<DoubleTapHeartBurst>() }

    LaunchedEffect(isActive) {
        if (!isActive) {
            showEndCard = false
            heartBursts.clear()
        }
    }

    fun finishEndCard() {
        showEndCard = false
        if (hasNextVideo) {
            onAdvanceNextVideo()
        } else {
            progress = 0f
            restartTrigger++
        }
    }

    LaunchedEffect(showEndCard, isActive, endCardTimerKey) {
        if (showEndCard && isActive) {
            delay(4_000)
            finishEndCard()
        }
    }

    LaunchedEffect(flashIcon) {
        if (flashIcon != null) {
            delay(450)
            flashIcon = null
        }
    }

    // Só a página atual anima o disquinho; vizinha pré-carregada fica
    // parada para não recompor a cada frame e travar a rolagem.
    val discRotation: Float = if (isActive) {
        val angle by rememberInfiniteTransition(label = "discSpin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "discAngle"
        )
        angle
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF111111))
    ) {
        LezonVideoSurface(
            videoUri = video.videoUri,
            isActive = isActive,
            shouldPreload = shouldPreload,
            saturate = video.filterSaturate,
            brightness = video.filterBrightness,
            contrast = video.filterContrast,
            // Página atual toca com som; vizinha pré-carrega muda/pausada.
            startMuted = false,
            isBlurred = showEndCard,
            restartTrigger = restartTrigger,
            onProgressChanged = { progress = it },
            onTapPlayToggle = { playing ->
                flashIcon = if (playing) Icons.Rounded.PlayArrow else Icons.Rounded.Pause
            },
            onDoubleTapLike = { tapOffset ->
                val id = nextHeartId++
                val tilt = listOf(-16f, -8f, 0f, 10f, 16f)[id % 5]
                heartBursts.add(DoubleTapHeartBurst(id = id, offset = tapOffset, tiltDegrees = tilt))
                if (!isLiked) {
                    onToggleLike()
                }
            },
            onVideoEnded = {
                progress = 1f
                showEndCard = true
            },
            modifier = Modifier.fillMaxSize()
        )

        if (!showEndCard) {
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
                isHighlighted = isLiked,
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
                isHighlighted = isSaved,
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
        }

        heartBursts.forEach { burst ->
            androidx.compose.runtime.key(burst.id) {
                DoubleTapHeartOverlay(
                    burst = burst,
                    onFinished = { heartBursts.removeAll { it.id == burst.id } }
                )
            }
        }

        AnimatedVisibility(
            visible = showEndCard,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            VideoEndCardOverlay(
                videoId = video.id,
                author = author,
                currentUserId = currentUserId,
                isFollowing = isFollowing,
                hasNextVideo = hasNextVideo,
                timerKey = endCardTimerKey,
                onToggleFollow = {
                    onToggleFollow()
                    endCardTimerKey++
                },
                onSkip = { finishEndCard() }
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
private fun VideoEndCardOverlay(
    videoId: String,
    author: UserEntity,
    currentUserId: String,
    isFollowing: Boolean,
    hasNextVideo: Boolean,
    timerKey: Int,
    onToggleFollow: () -> Unit,
    onSkip: () -> Unit
) {
    val countdownProgress = remember(videoId, timerKey) { Animatable(0f) }
    LaunchedEffect(videoId, timerKey) {
        countdownProgress.snapTo(0f)
        countdownProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 4_000, easing = LinearEasing)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        LezonPurple.copy(alpha = 0.32f),
                        Color.Black.copy(alpha = 0.72f)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSkip
            )
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .testTag("video_end_card_$videoId")
    ) {
        // Center: avatar, name + blue verified badge, @username, Follow button, skip pill
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .border(
                        width = 2.5.dp,
                        brush = Brush.linearGradient(listOf(LezonLime, LezonPurple)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                UserAvatar(
                    user = author,
                    size = 92.dp,
                    fontSize = 30.sp,
                    borderWidth = 2.dp
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = author.name,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                if (author.verified) {
                    VerifiedBadge(size = 20.dp)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "@${author.username}",
                    color = LezonLime,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (author.verified) {
                    VerifiedBadge(size = 15.dp)
                }
            }

            if (author.id != currentUserId) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onToggleFollow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFollowing) LezonPanel2 else LezonLime,
                        contentColor = if (isFollowing) Color.White else LezonDarkText
                    ),
                    border = if (isFollowing) BorderStroke(1.dp, LezonLime.copy(alpha = 0.6f)) else null,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("end_card_follow_button_${author.id}")
                ) {
                    Text(
                        text = if (isFollowing) "Seguindo" else "Seguir",
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = LezonPanel2.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onSkip)
                    .testTag("end_card_skip_button_$videoId")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (hasNextVideo) "Toque para ir ao próximo vídeo" else "Toque para assistir novamente",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Pular para o próximo vídeo",
                        tint = LezonLime,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Bottom: LEZON logo + tagline + subtle auto-advance progress bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = LezonPanel2.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, LezonLime.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LezonLogoMark(modifier = Modifier.size(40.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LEZON",
                            color = LezonLime,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Baixe a LEZON e descubra vídeos de Portel",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(countdownProgress.value)
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(LezonLime, LezonPurple)))
                )
            }
        }
    }
}

private data class DoubleTapHeartBurst(
    val id: Int,
    val offset: Offset,
    val tiltDegrees: Float
)

@Composable
private fun DoubleTapHeartOverlay(
    burst: DoubleTapHeartBurst,
    onFinished: () -> Unit
) {
    val scale = remember { Animatable(0.35f) }
    val alpha = remember { Animatable(1f) }
    val risePx = remember { Animatable(0f) }
    val density = LocalDensity.current
    val heartSizePx = with(density) { 96.dp.toPx() }
    val maxRisePx = with(density) { 64.dp.toPx() }

    LaunchedEffect(burst.id) {
        scale.animateTo(
            targetValue = 1.25f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
        scale.animateTo(1.0f, animationSpec = tween(110))
    }

    LaunchedEffect(burst.id) {
        delay(180)
        risePx.animateTo(
            targetValue = -maxRisePx,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(burst.id) {
        delay(220)
        alpha.animateTo(0f, animationSpec = tween(durationMillis = 420))
        onFinished()
    }

    Icon(
        imageVector = Icons.Rounded.Favorite,
        contentDescription = null,
        tint = LezonPink,
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (burst.offset.x - heartSizePx / 2f).toInt(),
                    y = (burst.offset.y - heartSizePx / 2f + risePx.value).toInt()
                )
            }
            .size(96.dp)
            .scale(scale.value)
            .rotate(burst.tiltDegrees)
            .alpha(alpha.value)
    )
}

@Composable
private fun FeedActionBubble(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    bubbleColor: Color,
    onClick: () -> Unit,
    testTag: String,
    isHighlighted: Boolean = false
) {
    val animatedBubbleColor by animateColorAsState(
        targetValue = bubbleColor,
        animationSpec = tween(durationMillis = 220),
        label = "bubbleColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isHighlighted) 1.16f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "actionIconScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(animatedBubbleColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier
                    .size(24.dp)
                    .scale(iconScale)
            )
        }
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}
