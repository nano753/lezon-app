package com.example.data.remote

import com.example.BuildConfig
import com.example.data.local.SessionStore
import com.example.data.local.SupabaseSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class SupabaseApiException(
    val statusCode: Int,
    override val message: String
) : Exception(message)

class SupabaseService(
    private val sessionStore: SessionStore
) {
    private val baseUrl: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") &&
            anonKey.isNotBlank() &&
            anonKey != "SUPABASE_ANON_KEY_DEFAULT_VALUE"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val refreshMutex = Mutex()

    private fun requireConfigured() {
        if (!isConfigured) {
            throw SupabaseApiException(
                0,
                "Configure SUPABASE_URL e SUPABASE_ANON_KEY nos Segredos do AI Studio."
            )
        }
    }

    suspend fun getValidAccessToken(): String? {
        if (!isConfigured) return null
        val current = sessionStore.sessionFlow.first() ?: return null
        val nowSec = System.currentTimeMillis() / 1000L
        if (current.expiresAtEpochSec > nowSec + 60L) {
            return current.accessToken
        }
        return refreshMutex.withLock {
            val latest = sessionStore.sessionFlow.first() ?: return@withLock null
            val latestNow = System.currentTimeMillis() / 1000L
            if (latest.expiresAtEpochSec > latestNow + 60L) {
                return@withLock latest.accessToken
            }
            if (latest.refreshToken.isBlank()) {
                sessionStore.clearSession()
                return@withLock null
            }
            try {
                val refreshed = refreshSession(latest.refreshToken, latest.email)
                sessionStore.saveSession(refreshed)
                refreshed.accessToken
            } catch (_: Exception) {
                sessionStore.clearSession()
                null
            }
        }
    }

    suspend fun signInWithPassword(email: String, password: String): SupabaseSession {
        requireConfigured()
        val cleanEmail = email.trim().lowercase()
        val payload = json.encodeToString(
            AuthPasswordSignInRequest(email = cleanEmail, password = password)
        )
        val responseBody = executeAuthPost("/auth/v1/token?grant_type=password", payload)
        val parsed = json.decodeFromString<AuthSessionResponse>(responseBody)
        val session = parsed.toSession(cleanEmail)
        sessionStore.saveSession(session)

        // Garante que exista um registro em perfis mesmo para contas criadas antes do schema.sql
        val metaName = parsed.user?.userMetadata?.get("nome")?.jsonPrimitive?.contentOrNull
        val metaUsername = parsed.user?.userMetadata?.get("usuario")?.jsonPrimitive?.contentOrNull
        val metaCity = parsed.user?.userMetadata?.get("cidade")?.jsonPrimitive?.contentOrNull
        if (session.userId.isNotBlank()) {
            runCatching {
                ensurePerfilExists(
                    userId = session.userId,
                    name = metaName?.takeIf { it.isNotBlank() }
                        ?: cleanEmail.substringBefore("@").ifBlank { "Usuário" },
                    username = metaUsername?.takeIf { it.isNotBlank() }
                        ?: buildSafeUsername(cleanEmail, session.userId),
                    city = metaCity?.takeIf { it.isNotBlank() } ?: "Portel/PA",
                    accessToken = session.accessToken
                )
            }
        }
        return session
    }

    suspend fun signUp(
        name: String,
        username: String,
        city: String,
        email: String,
        password: String,
        birthDateIso: String = ""
    ): Pair<SupabaseSession?, Boolean> {
        requireConfigured()
        val cleanEmail = email.trim().lowercase()
        val cleanUsername = username.trim().lowercase().removePrefix("@")
        val cleanName = name.trim()
        val cleanCity = city.trim().ifBlank { "Portel/PA" }

        // Verifica unicidade do @usuario antes de criar a conta no Auth
        val existingUser = checkUsernameTaken(cleanUsername)
        if (existingUser) {
            throw SupabaseApiException(409, "Esse @usuário já existe. Escolha outro.")
        }

        val metadata = buildJsonObject {
            put("nome", cleanName)
            put("usuario", cleanUsername)
            put("cidade", cleanCity)
            if (birthDateIso.isNotBlank()) put("data_nascimento", birthDateIso)
        }
        val payload = json.encodeToString(
            AuthSignUpRequest(email = cleanEmail, password = password, data = metadata)
        )
        val responseBody = executeAuthPost("/auth/v1/signup", payload)
        val parsed = json.decodeFromString<AuthSessionResponse>(responseBody)
        return if (parsed.accessToken.isNotBlank() && parsed.user?.id?.isNotBlank() == true) {
            val session = parsed.toSession(cleanEmail)
            sessionStore.saveSession(session)
            // Garante criação do perfil caso o trigger ainda esteja sincronizando
            runCatching {
                ensurePerfilExists(
                    userId = session.userId,
                    name = cleanName,
                    username = cleanUsername,
                    city = cleanCity,
                    accessToken = session.accessToken
                )
            }
            session to false
        } else {
            // Supabase configurado com confirmação de e-mail obrigatória
            null to true
        }
    }

    suspend fun recoverPassword(email: String) {
        requireConfigured()
        val payload = json.encodeToString(AuthRecoverRequest(email = email.trim().lowercase()))
        try {
            executeAuthPost("/auth/v1/recover", payload)
        } catch (e: SupabaseApiException) {
            // Não revela se o e-mail existe ou não em erros de consulta (400/404/422)
            if (e.statusCode !in setOf(400, 404, 422)) {
                throw e
            }
        }
    }

    suspend fun signOut() {
        val token = sessionStore.sessionFlow.first()?.accessToken
        if (isConfigured && !token.isNullOrBlank()) {
            runCatching {
                withContext(Dispatchers.IO) {
                    val req = Request.Builder()
                        .url("$baseUrl/auth/v1/logout")
                        .addHeader("apikey", anonKey)
                        .addHeader("Authorization", "Bearer $token")
                        .post("".toRequestBody(jsonMediaType))
                        .build()
                    client.newCall(req).execute().close()
                }
            }
        }
        sessionStore.clearSession()
    }

    private suspend fun refreshSession(refreshToken: String, fallbackEmail: String): SupabaseSession {
        val payload = json.encodeToString(AuthRefreshRequest(refreshToken))
        val body = executeAuthPost("/auth/v1/token?grant_type=refresh_token", payload)
        val parsed = json.decodeFromString<AuthSessionResponse>(body)
        return parsed.toSession(fallbackEmail)
    }

    fun buildSafeUsername(email: String, userId: String): String {
        val base = email.substringBefore("@")
            .lowercase()
            .replace(Regex("[^a-z0-9._]"), "")
            .take(18)
            .ifBlank { "user" }
        val suffix = userId.replace("-", "").take(4).lowercase()
        val combined = if (base.length >= 2) "${base}_$suffix" else "user_$suffix"
        return combined.take(24)
    }

    private fun encodeParam(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    suspend fun isUsernameAvailable(username: String): Boolean {
        requireConfigured()
        val clean = username.trim().lowercase().removePrefix("@")
        if (!clean.matches(Regex("[a-z0-9._]{3,24}"))) return false
        return !checkUsernameTaken(clean)
    }

    private suspend fun checkUsernameTaken(username: String): Boolean {
        val encoded = encodeParam(username)
        val rows = restGet<List<PerfilDto>>(
            path = "/rest/v1/perfis?select=id,usuario,nome,foto_url,cor_avatar,bio,cidade,verificado,bloqueado,criado_em&usuario=eq.$encoded&limit=1",
            accessToken = anonKey
        )
        return rows.isNotEmpty()
    }

    suspend fun ensurePerfilExists(
        userId: String,
        name: String,
        username: String,
        city: String,
        accessToken: String,
        fotoUrl: String = ""
    ) {
        val existing = restGet<List<PerfilDto>>(
            path = "/rest/v1/perfis?select=*&id=eq.${encodeParam(userId)}&limit=1",
            accessToken = accessToken
        )
        if (existing.isEmpty()) {
            val cleanUser = username.lowercase()
                .replace(Regex("[^a-z0-9._]"), "")
                .take(24)
                .let { if (it.length < 2) "user_${userId.take(6)}" else it }
            val result = runCatching {
                restPost<List<PerfilDto>>(
                    path = "/rest/v1/perfis",
                    bodyJson = json.encodeToString(
                        PerfilInsertRequest(
                            id = userId,
                            usuario = cleanUser,
                            nome = name.ifBlank { cleanUser },
                            cidade = city.ifBlank { "Portel/PA" },
                            bio = "Nova conta na LEZON 📍 ${city.ifBlank { "Portel/PA" }}",
                            corAvatar = "purple",
                            fotoUrl = fotoUrl
                        )
                    ),
                    accessToken = accessToken
                )
            }
            if (result.isFailure) {
                val fallbackUsername = "${cleanUser.take(17)}_${userId.replace("-", "").take(5)}"
                restPost<List<PerfilDto>>(
                    path = "/rest/v1/perfis",
                    bodyJson = json.encodeToString(
                        PerfilInsertRequest(
                            id = userId,
                            usuario = fallbackUsername,
                            nome = name.ifBlank { cleanUser },
                            cidade = city.ifBlank { "Portel/PA" },
                            bio = "Nova conta na LEZON 📍 ${city.ifBlank { "Portel/PA" }}",
                            corAvatar = "purple",
                            fotoUrl = fotoUrl
                        )
                    ),
                    accessToken = accessToken
                )
            }
        }
    }

    suspend fun fetchPerfis(accessToken: String): List<PerfilDto> =
        restGet("/rest/v1/perfis?select=*&order=criado_em.desc", accessToken)

    suspend fun fetchAdminIds(accessToken: String): Set<String> =
        restGet<List<AdminDto>>("/rest/v1/administradores?select=user_id", accessToken)
            .map { it.userId }
            .toSet()

    suspend fun fetchVideos(accessToken: String): List<VideoDto> =
        restGet("/rest/v1/videos?select=*&order=criado_em.desc&limit=80", accessToken)

    suspend fun fetchCurtidas(accessToken: String): List<CurtidaDto> =
        restGet("/rest/v1/curtidas?select=*", accessToken)

    suspend fun fetchComentarios(accessToken: String): List<ComentarioDto> =
        restGet("/rest/v1/comentarios?select=*&order=criado_em.desc&limit=600", accessToken)

    suspend fun fetchSeguidores(accessToken: String): List<SeguidorDto> =
        restGet("/rest/v1/seguidores?select=*", accessToken)

    suspend fun fetchVideosSalvos(userId: String, accessToken: String): List<VideoSalvoDto> =
        restGet("/rest/v1/videos_salvos?select=*&usuario_id=eq.${encodeParam(userId)}", accessToken)

    suspend fun fetchMensagens(userId: String, accessToken: String): List<MensagemDto> {
        val uid = encodeParam(userId)
        return restGet(
            "/rest/v1/mensagens?select=*&or=(remetente_id.eq.$uid,destinatario_id.eq.$uid)&order=criado_em.asc",
            accessToken
        )
    }

    suspend fun fetchDenuncias(accessToken: String): List<DenunciaDto> =
        restGet("/rest/v1/denuncias?select=*&order=criado_em.desc", accessToken)

    suspend fun updatePerfil(
        userId: String,
        request: PerfilUpdateRequest,
        accessToken: String
    ): PerfilDto {
        val updated = restPatch<List<PerfilDto>>(
            path = "/rest/v1/perfis?id=eq.${encodeParam(userId)}",
            bodyJson = json.encodeToString(request),
            accessToken = accessToken
        )
        if (updated.isNotEmpty()) {
            return updated.first()
        }
        val inserted = restPost<List<PerfilDto>>(
            path = "/rest/v1/perfis",
            bodyJson = json.encodeToString(
                PerfilInsertRequest(
                    id = userId,
                    usuario = request.usuario,
                    nome = request.nome,
                    fotoUrl = request.fotoUrl,
                    corAvatar = request.corAvatar,
                    bio = request.bio,
                    cidade = request.cidade
                )
            ),
            accessToken = accessToken
        )
        return inserted.firstOrNull() ?: throw SupabaseApiException(404, "Perfil não encontrado.")
    }

    suspend fun setPerfilBloqueado(
        userId: String,
        blocked: Boolean,
        accessToken: String
    ): PerfilDto {
        val payload = json.encodeToString(buildJsonObject { put("bloqueado", blocked) })
        val updated = restPatch<List<PerfilDto>>(
            path = "/rest/v1/perfis?id=eq.${encodeParam(userId)}",
            bodyJson = payload,
            accessToken = accessToken
        )
        return updated.firstOrNull() ?: throw SupabaseApiException(404, "Perfil não encontrado.")
    }

    suspend fun setPerfilVerificado(
        userId: String,
        verified: Boolean,
        accessToken: String
    ): PerfilDto {
        val payload = json.encodeToString(buildJsonObject { put("verificado", verified) })
        val updated = restPatch<List<PerfilDto>>(
            path = "/rest/v1/perfis?id=eq.${encodeParam(userId)}",
            bodyJson = payload,
            accessToken = accessToken
        )
        return updated.firstOrNull() ?: throw SupabaseApiException(404, "Perfil não encontrado.")
    }

    suspend fun insertVideo(request: VideoInsertRequest, accessToken: String): VideoDto {
        val inserted = restPost<List<VideoDto>>(
            path = "/rest/v1/videos",
            bodyJson = json.encodeToString(request),
            accessToken = accessToken
        )
        return inserted.firstOrNull() ?: throw SupabaseApiException(500, "Falha ao salvar vídeo.")
    }

    suspend fun markVideoRemoved(videoId: String, accessToken: String) {
        val payload = json.encodeToString(buildJsonObject { put("removido", true) })
        restPatch<List<VideoDto>>(
            path = "/rest/v1/videos?id=eq.${encodeParam(videoId)}",
            bodyJson = payload,
            accessToken = accessToken
        )
    }

    suspend fun likeVideo(videoId: String, userId: String, accessToken: String) {
        val payload = json.encodeToString(CurtidaInsertRequest(videoId = videoId, usuarioId = userId))
        restPost<List<CurtidaDto>>(
            path = "/rest/v1/curtidas",
            bodyJson = payload,
            accessToken = accessToken
        )
    }

    suspend fun unlikeVideo(videoId: String, userId: String, accessToken: String) {
        restDelete(
            path = "/rest/v1/curtidas?video_id=eq.${encodeParam(videoId)}&usuario_id=eq.${encodeParam(userId)}",
            accessToken = accessToken
        )
    }

    suspend fun saveVideo(videoId: String, userId: String, accessToken: String) {
        val payload = json.encodeToString(VideoSalvoInsertRequest(videoId = videoId, usuarioId = userId))
        restPost<List<VideoSalvoDto>>(
            path = "/rest/v1/videos_salvos",
            bodyJson = payload,
            accessToken = accessToken
        )
    }

    suspend fun unsaveVideo(videoId: String, userId: String, accessToken: String) {
        restDelete(
            path = "/rest/v1/videos_salvos?video_id=eq.${encodeParam(videoId)}&usuario_id=eq.${encodeParam(userId)}",
            accessToken = accessToken
        )
    }

    suspend fun incrementShare(videoId: String, accessToken: String) {
        val payload = json.encodeToString(buildJsonObject { put("p_video_id", videoId) })
        restPostUnit(
            path = "/rest/v1/rpc/incrementar_compartilhamento",
            bodyJson = payload,
            accessToken = accessToken
        )
    }

    suspend fun follow(followerId: String, targetUserId: String, accessToken: String) {
        val payload = json.encodeToString(
            SeguidorInsertRequest(seguidorId = followerId, seguidoId = targetUserId)
        )
        restPost<List<SeguidorDto>>(
            path = "/rest/v1/seguidores",
            bodyJson = payload,
            accessToken = accessToken
        )
    }

    suspend fun unfollow(followerId: String, targetUserId: String, accessToken: String) {
        restDelete(
            path = "/rest/v1/seguidores?seguidor_id=eq.${encodeParam(followerId)}&seguido_id=eq.${encodeParam(targetUserId)}",
            accessToken = accessToken
        )
    }

    suspend fun addComment(
        videoId: String,
        authorId: String,
        text: String,
        accessToken: String
    ): ComentarioDto {
        val inserted = restPost<List<ComentarioDto>>(
            path = "/rest/v1/comentarios",
            bodyJson = json.encodeToString(ComentarioInsertRequest(videoId, authorId, text)),
            accessToken = accessToken
        )
        return inserted.firstOrNull() ?: throw SupabaseApiException(500, "Falha ao comentar.")
    }

    suspend fun sendMessage(
        senderId: String,
        receiverId: String,
        text: String,
        accessToken: String
    ): MensagemDto {
        val inserted = restPost<List<MensagemDto>>(
            path = "/rest/v1/mensagens",
            bodyJson = json.encodeToString(MensagemInsertRequest(senderId, receiverId, text)),
            accessToken = accessToken
        )
        return inserted.firstOrNull() ?: throw SupabaseApiException(500, "Falha ao enviar mensagem.")
    }

    suspend fun markMessagesRead(
        senderId: String,
        receiverId: String,
        accessToken: String
    ) {
        val payload = json.encodeToString(buildJsonObject { put("lida", true) })
        restPatch<List<MensagemDto>>(
            path = "/rest/v1/mensagens?remetente_id=eq.${encodeParam(senderId)}&destinatario_id=eq.${encodeParam(receiverId)}&lida=eq.false",
            bodyJson = payload,
            accessToken = accessToken
        )
    }

    suspend fun submitReport(
        videoId: String,
        reporterId: String,
        reason: String,
        details: String,
        accessToken: String
    ) {
        restPost<List<DenunciaDto>>(
            path = "/rest/v1/denuncias",
            bodyJson = json.encodeToString(
                DenunciaInsertRequest(videoId, reporterId, reason, details)
            ),
            accessToken = accessToken
        )
    }

    suspend fun resolveReport(reportId: String, accessToken: String) {
        val payload = json.encodeToString(buildJsonObject { put("status", "resolvida") })
        restPatch<List<DenunciaDto>>(
            path = "/rest/v1/denuncias?id=eq.${encodeParam(reportId)}",
            bodyJson = payload,
            accessToken = accessToken
        )
    }

    private suspend fun executeAuthPost(path: String, bodyJson: String): String =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val req = Request.Builder()
                .url("$baseUrl$path")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw SupabaseApiException(res.code, mapError(res.code, text))
                }
                text
            }
        }

    private suspend inline fun <reified T> restGet(path: String, accessToken: String): T =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val req = Request.Builder()
                .url("$baseUrl$path")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw SupabaseApiException(res.code, mapError(res.code, text))
                }
                json.decodeFromString<T>(text)
            }
        }

    private suspend inline fun <reified T> restPost(
        path: String,
        bodyJson: String,
        accessToken: String
    ): T = withContext(Dispatchers.IO) {
        requireConfigured()
        val req = Request.Builder()
            .url("$baseUrl$path")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Prefer", "return=representation")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { res ->
            val text = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw SupabaseApiException(res.code, mapError(res.code, text))
            }
            json.decodeFromString<T>(text)
        }
    }

    private suspend fun restPostUnit(
        path: String,
        bodyJson: String,
        accessToken: String
    ) = withContext(Dispatchers.IO) {
        requireConfigured()
        val req = Request.Builder()
            .url("$baseUrl$path")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { res ->
            val text = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw SupabaseApiException(res.code, mapError(res.code, text))
            }
        }
    }

    private suspend inline fun <reified T> restPatch(
        path: String,
        bodyJson: String,
        accessToken: String
    ): T = withContext(Dispatchers.IO) {
        requireConfigured()
        val req = Request.Builder()
            .url("$baseUrl$path")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Prefer", "return=representation")
            .addHeader("Content-Type", "application/json")
            .patch(bodyJson.toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { res ->
            val text = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw SupabaseApiException(res.code, mapError(res.code, text))
            }
            json.decodeFromString<T>(text)
        }
    }

    private suspend fun restDelete(path: String, accessToken: String) =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val req = Request.Builder()
                .url("$baseUrl$path")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw SupabaseApiException(res.code, mapError(res.code, text))
                }
            }
        }

    private fun AuthSessionResponse.toSession(fallbackEmail: String): SupabaseSession {
        val nowSec = System.currentTimeMillis() / 1000L
        val exp = expiresAt ?: (nowSec + expiresIn)
        return SupabaseSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtEpochSec = exp,
            userId = user?.id.orEmpty(),
            email = user?.email ?: fallbackEmail
        )
    }

    private fun mapError(code: Int, rawBody: String): String {
        val parsedMsg = runCatching {
            val err = json.decodeFromString<SupabaseErrorResponse>(rawBody)
            listOfNotNull(err.errorDescription, err.message, err.msg, err.error).firstOrNull()
        }.getOrNull().orEmpty()
        val lower = "$parsedMsg $rawBody".lowercase()
        return when {
            "invalid login credentials" in lower -> "E-mail ou senha não conferem. Confira e tente novamente."
            "email not confirmed" in lower -> "Confirme seu e-mail para entrar na LEZON."
            "user already registered" in lower -> "Já existe uma conta cadastrada com esse e-mail."
            "perfis_usuario_key" in lower || ("duplicate key" in lower && "usuario" in lower) ->
                "Esse @usuário já está em uso. Escolha outro."
            "password should be at least" in lower -> "A senha precisa ter pelo menos 6 caracteres."
            "row-level security" in lower || code == 403 -> "Você não tem permissão para essa ação."
            code == 429 || "rate limit" in lower ->
                "Muitas tentativas seguidas. Aguarde um pouquinho e tente novamente."
            code >= 500 ->
                "O servidor está instável no momento. Tente novamente em instantes."
            parsedMsg.isNotBlank() ->
                com.example.util.LezonErrorMapper.friendlyFromText(
                    parsedMsg,
                    "Não foi possível concluir a ação agora. Tente novamente."
                )
            else -> "Não foi possível conectar ao servidor agora. Tente novamente em instantes."
        }
    }
}
