package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object LezonShareHelper {
    private const val BASE_WEB_URL = "https://lezon.app"

    /**
     * Gera o link público do perfil no formato https://lezon.app/@usuario.
     * Mantém parâmetro opcional [referralCode] preparado para suportar
     * código de indicação separado no futuro, sem exibir recompensas agora.
     */
    fun profileUrl(username: String, referralCode: String? = null): String {
        val cleanHandle = username.trim().removePrefix("@").lowercase().ifBlank { "usuario" }
        val base = "$BASE_WEB_URL/@$cleanHandle"
        val cleanReferral = referralCode?.trim().orEmpty()
        return if (cleanReferral.isNotEmpty()) {
            val encoded = URLEncoder.encode(cleanReferral, StandardCharsets.UTF_8.name())
            "$base?ref=$encoded"
        } else {
            base
        }
    }

    fun buildInviteShareText(user: UserEntity, referralCode: String? = null): String {
        val handle = "@${user.username.trim().removePrefix("@")}"
        val link = profileUrl(user.username, referralCode)
        return "Vem para a LEZON! Baixe o app e siga $handle para acompanhar vídeos curtos de verdade: $link"
    }

    fun buildVideoShareText(
        video: VideoEntity,
        author: UserEntity,
        referralCode: String? = null
    ): String {
        val handle = "@${author.username.trim().removePrefix("@")}"
        val link = profileUrl(author.username, referralCode)
        val tags = video.hashtags.joinToString(" ").trim()
        val captionPart = listOf(video.caption.trim(), tags).filter { it.isNotBlank() }.joinToString(" ")
        return "$captionPart — Assista ao vídeo de $handle na LEZON! Baixe a LEZON e siga $handle: $link"
    }

    fun shareText(
        context: Context,
        subject: String,
        text: String,
        chooserTitle: String
    ) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}
