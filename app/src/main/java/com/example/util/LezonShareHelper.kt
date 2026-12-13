package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity

object LezonShareHelper {
    const val APK_DOWNLOAD_URL =
        "https://github.com/nano753/lezon-app/releases/download/v1.0/app-release.apk"

    /**
     * Retorna o link oficial de download da LEZON.
     * Mantém parâmetro opcional [referralCode] preparado para suportar
     * código de indicação separado no futuro, sem exibir recompensas agora.
     */
    fun downloadUrl(referralCode: String? = null): String = APK_DOWNLOAD_URL

    private fun normalizedHandle(username: String): String {
        val clean = username.trim().removePrefix("@").ifBlank { "usuario" }
        return "@$clean"
    }

    fun buildProfileShareText(user: UserEntity, referralCode: String? = null): String {
        val handle = normalizedHandle(user.username)
        val link = downloadUrl(referralCode)
        val referralSuffix = referralCode?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { " Código de indicação: $it." }
            .orEmpty()
        return "Confira o perfil de $handle na LEZON! Baixe o aplicativo pelo link $link, crie sua conta e siga $handle.$referralSuffix"
    }

    fun buildInviteShareText(user: UserEntity, referralCode: String? = null): String {
        val handle = normalizedHandle(user.username)
        val link = downloadUrl(referralCode)
        val referralSuffix = referralCode?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { " Código de indicação: $it." }
            .orEmpty()
        return "Vem para a LEZON! Baixe o aplicativo pelo link $link, crie sua conta e siga $handle para acompanhar vídeos curtos de verdade.$referralSuffix"
    }

    fun buildVideoShareText(
        video: VideoEntity,
        author: UserEntity,
        referralCode: String? = null
    ): String {
        val handle = normalizedHandle(author.username)
        val link = downloadUrl(referralCode)
        val tags = video.hashtags.joinToString(" ").trim()
        val captionPart = listOf(video.caption.trim(), tags).filter { it.isNotBlank() }.joinToString(" ")
        val referralSuffix = referralCode?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { " Código de indicação: $it." }
            .orEmpty()
        return if (captionPart.isNotBlank()) {
            "$captionPart — Assista ao vídeo de $handle na LEZON! Baixe o aplicativo em $link, crie sua conta e siga $handle.$referralSuffix"
        } else {
            "Assista ao vídeo de $handle na LEZON! Baixe o aplicativo em $link, crie sua conta e siga $handle.$referralSuffix"
        }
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
