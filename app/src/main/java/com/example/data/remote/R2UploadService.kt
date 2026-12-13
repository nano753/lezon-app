package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

data class R2UploadedMedia(
    val publicVideoUrl: String
)

class R2UploadService {
    private val signEndpoint: String = BuildConfig.R2_SIGN_ENDPOINT.trim()

    val isSignerConfigured: Boolean
        get() = signEndpoint.startsWith("https://")

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    suspend fun requestSignedUrlAndUpload(
        localFile: File,
        contentType: String = "video/mp4",
        supabaseAccessToken: String
    ): Result<R2UploadedMedia> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isSignerConfigured) {
                error("Configure R2_SIGN_ENDPOINT (HTTPS) nos Segredos para enviar arquivos para o Cloudflare R2.")
            }
            if (!localFile.exists()) {
                error("Arquivo de vídeo local não encontrado.")
            }

            val signBody = json.encodeToString(
                R2SignRequest(
                    fileName = localFile.name,
                    contentType = contentType,
                    sizeBytes = localFile.length()
                )
            )
            val supabaseBase = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
            val signRequestBuilder = Request.Builder()
                .url(signEndpoint)
                .addHeader("Authorization", "Bearer $supabaseAccessToken")
                .addHeader("Content-Type", "application/json")
            if (supabaseBase.isNotBlank() && signEndpoint.startsWith(supabaseBase) && anonKey.isNotBlank()) {
                signRequestBuilder.addHeader("apikey", anonKey)
            }
            val signRequest = signRequestBuilder
                .post(signBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val signResponse = client.newCall(signRequest).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    error("Não foi possível preparar o envio do vídeo agora. Tente novamente em instantes.")
                }
                json.decodeFromString<R2SignResponse>(text)
            }

            val presignedPutUrl = signResponse.uploadUrl ?: signResponse.signedUrl
                ?: error("Não foi possível preparar o envio do vídeo. Tente novamente.")
            val publicUrl = signResponse.publicUrl ?: signResponse.fileUrl
                ?: presignedPutUrl.substringBefore("?")

            uploadToSignedUrl(
                localFile = localFile,
                signedPutUrl = presignedPutUrl,
                publicVideoUrl = publicUrl,
                contentType = contentType
            ).getOrThrow()
        }
    }

    suspend fun uploadToSignedUrl(
        localFile: File,
        signedPutUrl: String,
        publicVideoUrl: String,
        contentType: String = "video/mp4"
    ): Result<R2UploadedMedia> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPutUrl = signedPutUrl.trim()
            if (!cleanPutUrl.startsWith("https://")) {
                error("Informe uma URL assinada HTTPS válida do Cloudflare R2.")
            }
            val cleanPublicUrl = publicVideoUrl.trim().ifBlank {
                cleanPutUrl.substringBefore("?")
            }
            if (!cleanPublicUrl.startsWith("https://")) {
                error("A URL pública do vídeo precisa começar com https://")
            }

            val putRequest = Request.Builder()
                .url(cleanPutUrl)
                .addHeader("Content-Type", contentType)
                .put(localFile.asRequestBody(contentType.toMediaType()))
                .build()

            client.newCall(putRequest).execute().use { res ->
                if (!res.isSuccessful) {
                    error("Não foi possível enviar o vídeo agora. Verifique sua conexão e tente novamente.")
                }
            }
            R2UploadedMedia(publicVideoUrl = cleanPublicUrl)
        }
    }
}
