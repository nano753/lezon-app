package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDanger
import com.example.ui.theme.LezonDarkText
import com.example.ui.theme.LezonGreenMint
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonNoticeBg
import com.example.ui.theme.LezonNoticeBorder
import com.example.ui.theme.LezonNoticeText
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPurple
import com.example.ui.theme.LezonVerifiedBlue
import com.example.ui.theme.avatarBackgroundColor
import com.example.ui.theme.avatarContentColor
import java.text.NumberFormat
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ptBrLocale = Locale("pt", "BR")

object LezonDimens {
    val ScreenHorizontalPadding = 18.dp
    val ScreenVerticalPadding = 18.dp
    val SectionSpacing = 16.dp
    val CardRadius = 18.dp
    val ButtonRadius = 14.dp
    val InputRadius = 14.dp
    val ButtonHeight = 50.dp
    val CompactButtonHeight = 44.dp
    val IconNavSize = 24.dp
    val IconStandardSize = 20.dp
    val IconSmallSize = 16.dp
}

fun formatNumberPtBr(value: Int): String {
    if (value >= 10_000) {
        val compact = value / 1000.0
        return if (compact % 1.0 == 0.0) {
            "${compact.toInt()} mil"
        } else {
            String.format(ptBrLocale, "%.1f mil", compact)
        }
    }
    return NumberFormat.getIntegerInstance(ptBrLocale).format(value)
}

fun formatIsoDatePtBr(iso: String): String {
    return try {
        val dt = OffsetDateTime.parse(iso)
        dt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", ptBrLocale))
    } catch (_: Exception) {
        iso.take(16).replace("T", " ")
    }
}

fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val letters = parts.take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }
    return if (letters.isEmpty()) "?" else letters.joinToString("")
}

@Composable
fun LezonPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    height: Dp = LezonDimens.ButtonHeight
) {
    val shape = RoundedCornerShape(LezonDimens.ButtonRadius)
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = LezonLime,
            contentColor = LezonDarkText,
            disabledContainerColor = LezonLime.copy(alpha = 0.42f),
            disabledContentColor = LezonDarkText.copy(alpha = 0.72f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 4.dp,
            pressedElevation = 1.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        modifier = modifier
            .height(height)
            .shadow(
                elevation = if (enabled && !isLoading) 6.dp else 0.dp,
                shape = shape,
                ambientColor = LezonLime.copy(alpha = 0.25f),
                spotColor = LezonLime.copy(alpha = 0.25f)
            )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = LezonDarkText,
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(LezonDimens.IconStandardSize)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LezonSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    contentColor: Color = Color.White,
    borderColor: Color = LezonLine,
    height: Dp = LezonDimens.ButtonHeight
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(LezonDimens.ButtonRadius),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = LezonPanel2,
            contentColor = contentColor,
            disabledContainerColor = LezonPanel2.copy(alpha = 0.55f),
            disabledContentColor = contentColor.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, borderColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier.height(height)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(LezonDimens.IconStandardSize)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LezonDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    height: Dp = LezonDimens.ButtonHeight
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(LezonDimens.ButtonRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = LezonDanger,
            contentColor = Color.White,
            disabledContainerColor = LezonDanger.copy(alpha = 0.45f),
            disabledContentColor = Color.White.copy(alpha = 0.7f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier.height(height)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(LezonDimens.IconStandardSize)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LezonIconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = LezonPanel2,
    iconTint: Color = Color.White,
    size: Dp = 48.dp
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(LezonDimens.IconStandardSize)
        )
    }
}

@Composable
fun LezonCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LezonPanel,
    borderColor: Color = LezonLine,
    shadowElevation: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(LezonDimens.CardRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = shadowElevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun LezonLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = LezonBg,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.23f, h * 0.23f)
        )
        val lPath = Path().apply {
            moveTo(w * 0.293f, h * 0.203f)
            lineTo(w * 0.453f, h * 0.203f)
            lineTo(w * 0.453f, h * 0.684f)
            lineTo(w * 0.730f, h * 0.684f)
            lineTo(w * 0.730f, h * 0.797f)
            lineTo(w * 0.293f, h * 0.797f)
            close()
        }
        drawPath(
            path = lPath,
            brush = Brush.linearGradient(
                colors = listOf(LezonLime, LezonGreenMint, LezonPurple),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )
        val playPath = Path().apply {
            moveTo(w * 0.645f, h * 0.324f)
            lineTo(w * 0.824f, h * 0.438f)
            lineTo(w * 0.645f, h * 0.551f)
            close()
        }
        drawPath(path = playPath, color = Color.White)
        drawCircle(
            color = LezonLime,
            radius = w * 0.049f,
            center = Offset(w * 0.746f, h * 0.227f)
        )
    }
}

@Composable
fun UserAvatar(
    user: UserEntity,
    size: Dp = 52.dp,
    fontSize: TextUnit = 16.sp,
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val bg = avatarBackgroundColor(user.color)
    val fg = avatarContentColor(user.color)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(borderWidth, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initialsOf(user.name),
            color = fg,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize
        )
        if (user.fotoUrl.isNotBlank()) {
            AsyncImage(
                model = user.fotoUrl,
                contentDescription = "Foto de ${user.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun VerifiedBadge(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .testTag("verified_badge"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.52f)
                .clip(CircleShape)
                .background(Color.White)
        )
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "Conta verificada",
            tint = LezonVerifiedBlue,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun LezonPageHeader(
    eyebrow: String,
    title: String,
    trailing: @Composable () -> Unit = {
        Text(
            text = "LEZON",
            color = LezonLime,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black
        )
    }
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow,
                color = LezonLime,
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        trailing()
    }
}

@Composable
fun LezonNoticeBanner(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Info
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(LezonDimens.ButtonRadius),
        color = LezonNoticeBg,
        border = BorderStroke(1.dp, LezonNoticeBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LezonLime,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(LezonDimens.IconStandardSize)
            )
            Text(
                text = text,
                color = LezonNoticeText,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun VideoGridTile(
    video: VideoEntity,
    authorUsername: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(3f / 4.3f)
            .clip(RoundedCornerShape(12.dp))
            .background(LezonPanel2)
            .clickable(onClick = onClick)
            .testTag("grid_video_${video.id}")
    ) {
        if (video.posterUri.isNotBlank()) {
            AsyncImage(
                model = video.posterUri,
                contentDescription = "Assistir vídeo de @$authorUsername",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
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
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Assistir vídeo de @$authorUsername",
                    tint = LezonLime,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f))
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 7.dp),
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LezonToastOverlay(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.White,
            shadowElevation = 12.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .clickable(onClick = onDismiss)
        ) {
            Text(
                text = message.orEmpty(),
                color = Color(0xFF111111),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun LezonEmptyHint(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = LezonMuted,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 12.dp)
    )
}
