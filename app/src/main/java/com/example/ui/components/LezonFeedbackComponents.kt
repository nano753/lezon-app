package com.example.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDanger
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPurple
import com.example.ui.theme.LezonReportBg
import com.example.ui.theme.LezonReportBorder
import com.example.ui.theme.LezonSkeletonBase
import com.example.ui.theme.LezonSkeletonHighlight

enum class LezonEmptyIllustration {
    FEED,
    SEARCH,
    MESSAGES,
    CHAT,
    VIDEOS,
    SAVED,
    COMMENTS,
    REPORTS,
    USERS
}

@Composable
fun LezonSplashScreen(modifier: Modifier = Modifier) {
    val logoScale = remember { Animatable(0.84f) }
    val logoAlpha = remember { Animatable(0f) }

    // Abertura rápida: a logo aparece de imediato, sem segurar a tela.
    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, animationSpec = tween(240, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "splashPulse")
    val haloAlpha by pulseTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.44f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloAlpha"
    )
    val barOffset by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splashBar"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        LezonPurple.copy(alpha = haloAlpha),
                        LezonBg
                    )
                )
            )
            .safeDrawingPadding()
            .testTag("lezon_splash_screen")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(logoAlpha.value)
                .scale(logoScale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                LezonLime.copy(alpha = 0.18f),
                                LezonPurple.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                LezonLogoMark(modifier = Modifier.size(92.dp))
            }
            Text(
                text = "LEZON",
                color = Color.White,
                style = MaterialTheme.typography.displayMedium,
                letterSpacing = 2.sp
            )
            Text(
                text = "Vídeos curtos de Portel",
                color = LezonMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(LezonPanel2)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barOffset)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(LezonLime, LezonPurple)))
                )
            }
            Text(
                text = "PORTEL • PARÁ",
                color = LezonLime.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
fun rememberLezonSkeletonColor(): Color {
    val transition = rememberInfiniteTransition(label = "lezonSkeleton")
    val color by transition.animateColor(
        initialValue = LezonSkeletonBase,
        targetValue = LezonSkeletonHighlight,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonColor"
    )
    return color
}

@Composable
fun LezonSkeletonBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    isCircle: Boolean = false
) {
    val color = rememberLezonSkeletonColor()
    Box(
        modifier = modifier
            .clip(if (isCircle) CircleShape else RoundedCornerShape(cornerRadius))
            .background(color)
    )
}

@Composable
fun FeedLoadingSkeleton(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .testTag("feed_loading_skeleton")
    ) {
        // Subtle skeleton shimmer in center
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, end = 92.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LezonSkeletonBox(modifier = Modifier.width(140.dp).height(18.dp), cornerRadius = 8.dp)
            LezonSkeletonBox(modifier = Modifier.fillMaxWidth(0.88f).height(15.dp), cornerRadius = 8.dp)
            LezonSkeletonBox(modifier = Modifier.fillMaxWidth(0.62f).height(15.dp), cornerRadius = 8.dp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LezonSkeletonBox(modifier = Modifier.size(22.dp), isCircle = true)
                LezonSkeletonBox(modifier = Modifier.width(150.dp).height(13.dp), cornerRadius = 6.dp)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LezonSkeletonBox(modifier = Modifier.size(50.dp), isCircle = true)
            repeat(4) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    LezonSkeletonBox(modifier = Modifier.size(46.dp), isCircle = true)
                    LezonSkeletonBox(modifier = Modifier.width(30.dp).height(10.dp), cornerRadius = 4.dp)
                }
            }
        }
    }
}

@Composable
fun DiscoverLoadingSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 20.dp)
            .testTag("discover_loading_skeleton"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LezonSkeletonBox(modifier = Modifier.width(90.dp).height(12.dp), cornerRadius = 6.dp)
        LezonSkeletonBox(modifier = Modifier.width(230.dp).height(28.dp), cornerRadius = 10.dp)
        LezonSkeletonBox(modifier = Modifier.fillMaxWidth().height(54.dp), cornerRadius = 16.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) {
                LezonSkeletonBox(modifier = Modifier.width(82.dp).height(34.dp), cornerRadius = 999.dp)
            }
        }
        LezonSkeletonBox(modifier = Modifier.width(130.dp).height(20.dp), cornerRadius = 8.dp)
        repeat(2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(3) {
                    LezonSkeletonBox(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(3f / 4.3f),
                        cornerRadius = 10.dp
                    )
                }
            }
        }
    }
}

@Composable
fun MessagesLoadingSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 20.dp)
            .testTag("messages_loading_skeleton"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LezonSkeletonBox(modifier = Modifier.width(90.dp).height(12.dp), cornerRadius = 6.dp)
                LezonSkeletonBox(modifier = Modifier.width(160.dp).height(28.dp), cornerRadius = 10.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LezonSkeletonBox(modifier = Modifier.size(44.dp), isCircle = true)
                LezonSkeletonBox(modifier = Modifier.size(44.dp), isCircle = true)
            }
        }
        repeat(6) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LezonSkeletonBox(modifier = Modifier.size(52.dp), isCircle = true)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    LezonSkeletonBox(modifier = Modifier.fillMaxWidth(0.45f).height(15.dp), cornerRadius = 6.dp)
                    LezonSkeletonBox(modifier = Modifier.fillMaxWidth(0.75f).height(12.dp), cornerRadius = 6.dp)
                }
            }
        }
    }
}

@Composable
fun ProfileLoadingSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LezonBg)
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 22.dp)
            .testTag("profile_loading_skeleton"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        LezonSkeletonBox(modifier = Modifier.size(96.dp), isCircle = true)
        LezonSkeletonBox(modifier = Modifier.width(160.dp).height(22.dp), cornerRadius = 8.dp)
        LezonSkeletonBox(modifier = Modifier.width(110.dp).height(14.dp), cornerRadius = 6.dp)
        LezonSkeletonBox(modifier = Modifier.fillMaxWidth(0.75f).height(14.dp), cornerRadius = 6.dp)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            repeat(3) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LezonSkeletonBox(modifier = Modifier.width(44.dp).height(20.dp), cornerRadius = 6.dp)
                    LezonSkeletonBox(modifier = Modifier.width(56.dp).height(12.dp), cornerRadius = 6.dp)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(3) {
                LezonSkeletonBox(modifier = Modifier.weight(1f).height(44.dp), cornerRadius = 14.dp)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(3) {
                LezonSkeletonBox(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(3f / 4.3f),
                    cornerRadius = 10.dp
                )
            }
        }
    }
}

@Composable
fun LezonEmptyState(
    illustration: LezonEmptyIllustration,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    primaryActionTestTag: String? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    secondaryActionTestTag: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            LezonPurple.copy(alpha = 0.28f),
                            LezonPanel2.copy(alpha = 0.7f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            EmptyIllustrationArtwork(
                type = illustration,
                modifier = Modifier.size(56.dp)
            )
        }

        Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )

        Text(
            text = subtitle,
            color = LezonMuted,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )

        if (primaryActionLabel != null && onPrimaryAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LezonPrimaryButton(
                    text = primaryActionLabel,
                    onClick = onPrimaryAction,
                    modifier = if (primaryActionTestTag != null) Modifier.testTag(primaryActionTestTag) else Modifier
                )
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    LezonSecondaryButton(
                        text = secondaryActionLabel,
                        onClick = onSecondaryAction,
                        modifier = if (secondaryActionTestTag != null) Modifier.testTag(secondaryActionTestTag) else Modifier
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyIllustrationArtwork(
    type: LezonEmptyIllustration,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val lime = LezonLime
        val white = Color.White
        val purple = LezonPurple

        when (type) {
            LezonEmptyIllustration.FEED, LezonEmptyIllustration.VIDEOS -> {
                drawRoundRect(
                    color = white.copy(alpha = 0.9f),
                    topLeft = Offset(w * 0.14f, h * 0.16f),
                    size = Size(w * 0.72f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = stroke
                )
                val play = Path().apply {
                    moveTo(w * 0.42f, h * 0.35f)
                    lineTo(w * 0.66f, h * 0.50f)
                    lineTo(w * 0.42f, h * 0.65f)
                    close()
                }
                drawPath(path = play, color = lime)
                drawCircle(color = purple, radius = w * 0.06f, center = Offset(w * 0.80f, h * 0.20f))
            }

            LezonEmptyIllustration.SEARCH -> {
                drawCircle(
                    color = white.copy(alpha = 0.9f),
                    radius = w * 0.27f,
                    center = Offset(w * 0.44f, h * 0.44f),
                    style = stroke
                )
                drawLine(
                    color = lime,
                    start = Offset(w * 0.63f, h * 0.63f),
                    end = Offset(w * 0.84f, h * 0.84f),
                    strokeWidth = w * 0.095f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = lime.copy(alpha = 0.35f),
                    radius = w * 0.12f,
                    center = Offset(w * 0.40f, h * 0.40f)
                )
            }

            LezonEmptyIllustration.MESSAGES, LezonEmptyIllustration.CHAT, LezonEmptyIllustration.COMMENTS -> {
                drawRoundRect(
                    color = white.copy(alpha = 0.9f),
                    topLeft = Offset(w * 0.14f, h * 0.20f),
                    size = Size(w * 0.72f, h * 0.50f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                    style = stroke
                )
                val tail = Path().apply {
                    moveTo(w * 0.30f, h * 0.70f)
                    lineTo(w * 0.24f, h * 0.84f)
                    lineTo(w * 0.46f, h * 0.70f)
                }
                drawPath(path = tail, color = white.copy(alpha = 0.9f), style = stroke)
                drawCircle(color = lime, radius = w * 0.045f, center = Offset(w * 0.36f, h * 0.45f))
                drawCircle(color = lime, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.45f))
                drawCircle(color = lime, radius = w * 0.045f, center = Offset(w * 0.64f, h * 0.45f))
            }

            LezonEmptyIllustration.SAVED -> {
                val bookmark = Path().apply {
                    moveTo(w * 0.26f, h * 0.16f)
                    lineTo(w * 0.74f, h * 0.16f)
                    lineTo(w * 0.74f, h * 0.84f)
                    lineTo(w * 0.50f, h * 0.66f)
                    lineTo(w * 0.26f, h * 0.84f)
                    close()
                }
                drawPath(path = bookmark, color = white.copy(alpha = 0.92f), style = stroke)
                drawCircle(color = lime, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.40f))
            }

            LezonEmptyIllustration.REPORTS -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.80f, h * 0.26f)
                    lineTo(w * 0.74f, h * 0.62f)
                    lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.26f, h * 0.62f)
                    lineTo(w * 0.20f, h * 0.26f)
                    close()
                }
                drawPath(path = shield, color = white.copy(alpha = 0.9f), style = stroke)
                val check = Path().apply {
                    moveTo(w * 0.36f, h * 0.50f)
                    lineTo(w * 0.47f, h * 0.61f)
                    lineTo(w * 0.66f, h * 0.40f)
                }
                drawPath(path = check, color = lime, style = stroke)
            }

            LezonEmptyIllustration.USERS -> {
                drawCircle(
                    color = lime,
                    radius = w * 0.15f,
                    center = Offset(w * 0.50f, h * 0.34f),
                    style = stroke
                )
                val body = Path().apply {
                    moveTo(w * 0.22f, h * 0.80f)
                    quadraticTo(w * 0.26f, h * 0.56f, w * 0.50f, h * 0.56f)
                    quadraticTo(w * 0.74f, h * 0.56f, w * 0.78f, h * 0.80f)
                }
                drawPath(path = body, color = white.copy(alpha = 0.9f), style = stroke)
            }
        }
    }
}

@Composable
fun LezonErrorStateCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LezonReportBg,
        border = BorderStroke(1.dp, LezonReportBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = message,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
            }
            LezonSecondaryButton(
                text = "Tentar novamente",
                leadingIcon = Icons.Rounded.Refresh,
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Janelinha flutuante de publicação (canto superior direito, sobre as telas
 * logadas). Não bloqueia a navegação: é só um cartão compacto com miniatura,
 * anel de progresso com a porcentagem e a etapa atual.
 *
 * [progress] é fração de 0f a 1f (valores acima de 1 são tratados como
 * porcentagem 0–100, por segurança); null mostra o anel girando sem número.
 * Sucesso é discreto e erro traz "Tentar de novo" e fechar.
 */
@Composable
fun LezonPublishUploadOverlay(
    progress: Float?,
    stage: String,
    thumbnailUri: String,
    errorMessage: String?,
    isSuccess: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasError = !errorMessage.isNullOrBlank()
    val fraction = when {
        progress == null -> null
        progress > 1f -> (progress / 100f).coerceIn(0f, 1f)
        else -> progress.coerceIn(0f, 1f)
    }
    val animatedFraction by animateFloatAsState(
        targetValue = fraction ?: 0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "publishUploadProgress"
    )
    val percent = fraction?.let { (it * 100f).toInt().coerceIn(0, 100) }
    val title = when {
        hasError -> "Não deu para publicar"
        isSuccess -> "Vídeo publicado"
        stage.isNotBlank() -> stage
        else -> "Publicando..."
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = LezonPanel.copy(alpha = 0.96f),
        border = BorderStroke(
            1.dp,
            when {
                hasError -> LezonDanger.copy(alpha = 0.65f)
                isSuccess -> LezonLime.copy(alpha = 0.55f)
                else -> LezonLine
            }
        ),
        shadowElevation = 14.dp,
        modifier = modifier
            .widthIn(min = 176.dp, max = 238.dp)
            .testTag("publish_upload_overlay")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Miniatura do vídeo, quando houver.
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(50.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(LezonPanel2),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumbnailUri.isNotBlank()) {
                        AsyncImage(
                            model = thumbnailUri,
                            contentDescription = "Miniatura do vídeo sendo publicado",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = LezonLime,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Anel circular com a porcentagem no meio.
                Box(
                    modifier = Modifier.size(46.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isSuccess -> {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(LezonLime),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Publicado",
                                    tint = LezonDarkText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        hasError -> {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(LezonDanger.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "!",
                                    color = LezonDanger,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp
                                )
                            }
                        }
                        fraction != null -> {
                            CircularProgressIndicator(
                                progress = { animatedFraction },
                                color = LezonLime,
                                trackColor = LezonPanel2,
                                strokeWidth = 4.dp,
                                modifier = Modifier.size(46.dp)
                            )
                            Text(
                                text = "${percent ?: 0}%",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                        else -> {
                            CircularProgressIndicator(
                                color = LezonLime,
                                trackColor = LezonPanel2,
                                strokeWidth = 4.dp,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                    if (hasError) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = LezonMuted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3
                        )
                    } else if (!isSuccess && stage.isNotBlank() && percent != null) {
                        Text(
                            text = "Pode continuar usando o app",
                            color = LezonMuted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2
                        )
                    }
                }

                if (hasError || isSuccess) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .testTag("publish_upload_dismiss_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar",
                            tint = LezonMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (hasError) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LezonLime)
                        .clickable(onClick = onRetry)
                        .testTag("publish_upload_retry_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = LezonDarkText,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Tentar de novo",
                            color = LezonDarkText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}
