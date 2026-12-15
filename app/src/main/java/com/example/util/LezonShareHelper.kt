package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.UserEntity
import com.example.data.local.VideoEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

object LezonShareHelper {
    const val APK_DOWNLOAD_URL =
        "https://lezon-r2.lfagundes192168.workers.dev/baixar"
    const val ADMIN_APK_SHARE_URL =
        "https://lezon-r2.lfagundes192168.workers.dev/baixar"

    /**
     * Retorna o link oficial de download da LEZON.
     * Mantém parâmetro opcional [referralCode] preparado para suportar
     * código de indicação separado no futuro, sem exibir recompensas agora.
     */
    fun downloadUrl(referralCode: String? = null): String = ADMIN_APK_SHARE_URL

    private fun normalizedHandle(username: String): String {
        val clean = username.trim().removePrefix("@").ifBlank { "usuario" }
        return "@$clean"
    }

    private fun creatorSuffix(handle: String): String =
        if (handle.equals("@nano", ignoreCase = true)) "" else " Siga também @nano, criador da LEZON."

    fun buildProfileShareText(user: UserEntity, referralCode: String? = null): String {
        val handle = normalizedHandle(user.username)
        val link = downloadUrl(referralCode)
        val referralSuffix = referralCode?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { " Código de indicação: $it." }
            .orEmpty()
        return "Confira o perfil de $handle na LEZON! Baixe o aplicativo pelo link $link, crie sua conta e siga $handle.${creatorSuffix(handle)}$referralSuffix"
    }

    fun buildInviteShareText(user: UserEntity, referralCode: String? = null): String {
        val handle = normalizedHandle(user.username)
        val link = downloadUrl(referralCode)
        val referralSuffix = referralCode?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { " Código de indicação: $it." }
            .orEmpty()
        return "Vem para a LEZON! Baixe o aplicativo pelo link $link, crie sua conta e siga $handle para acompanhar vídeos curtos de verdade.${creatorSuffix(handle)}$referralSuffix"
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
            "$captionPart — Assista ao vídeo de $handle na LEZON! Baixe o aplicativo em $link, crie sua conta e siga $handle.${creatorSuffix(handle)}$referralSuffix"
        } else {
            "Assista ao vídeo de $handle na LEZON! Baixe o aplicativo em $link, crie sua conta e siga $handle.${creatorSuffix(handle)}$referralSuffix"
        }
    }

    fun buildAdminApkShareText(): String {
        return "Vem para a LEZON! Baixe o aplicativo pelo link: $ADMIN_APK_SHARE_URL e descubra os vídeos curtos de Portel e siga @nano!"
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

    suspend fun downloadLatestApk(
        context: Context,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()

            val dir = File(context.cacheDir, "shared_apk").apply {
                if (!exists()) mkdirs()
            }
            val tempFile = File(dir, "LEZON.apk.tmp")
            val targetFile = File(dir, "LEZON.apk")
            if (tempFile.exists()) tempFile.delete()

            val request = Request.Builder()
                .url(ADMIN_APK_SHARE_URL)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Não foi possível baixar o aplicativo agora. Verifique sua conexão e tente novamente.")
                }
                val body = response.body ?: error("Não recebemos os dados do aplicativo. Tente novamente.")
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L

                body.byteStream().use { input ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            onProgress(downloadedBytes, totalBytes)
                        }
                        output.flush()
                    }
                }
                if (downloadedBytes <= 0L) {
                    tempFile.delete()
                    error("O arquivo APK baixado está vazio.")
                }
            }

            // Verifica cabeçalho ZIP/APK ('PK') para evitar compartilhar página HTML de erro
            val magic = ByteArray(2)
            val readCount = tempFile.inputStream().use { it.read(magic) }
            if (readCount < 2 || magic[0] != 'P'.code.toByte() || magic[1] != 'K'.code.toByte()) {
                tempFile.delete()
                error("O endereço não retornou um arquivo APK válido.")
            }

            if (targetFile.exists()) targetFile.delete()
            check(tempFile.renameTo(targetFile)) { "Não foi possível salvar o APK no aparelho." }
            targetFile
        }
    }

    fun shareApkFile(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "LEZON.apk")
            putExtra(
                Intent.EXTRA_TEXT,
                "Vem para a LEZON! Instale o aplicativo pelo arquivo APK em anexo ou baixe pelo link: $ADMIN_APK_SHARE_URL e siga @nano"
            )
            clipData = ClipData.newRawUri("LEZON.apk", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Enviar arquivo do aplicativo LEZON").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }
}
