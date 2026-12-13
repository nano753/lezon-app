package com.example.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class AuthUserDto(
    val id: String = "",
    val email: String? = null,
    @SerialName("user_metadata") val userMetadata: JsonObject? = null
)

@Serializable
data class AuthSessionResponse(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("refresh_token") val refreshToken: String = "",
    @SerialName("expires_in") val expiresIn: Long = 3600L,
    @SerialName("expires_at") val expiresAt: Long? = null,
    val user: AuthUserDto? = null
)

@Serializable
data class AuthSignUpRequest(
    val email: String,
    val password: String,
    val data: JsonObject? = null
)

@Serializable
data class AuthPasswordSignInRequest(
    val email: String,
    val password: String
)

@Serializable
data class AuthRefreshRequest(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class AuthRecoverRequest(
    val email: String
)

@Serializable
data class SupabaseErrorResponse(
    val message: String? = null,
    val msg: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
    val error: String? = null,
    val hint: String? = null
)

@Serializable
data class PerfilDto(
    val id: String,
    val usuario: String,
    val nome: String,
    @SerialName("foto_url") val fotoUrl: String = "",
    @SerialName("cor_avatar") val corAvatar: String = "lime",
    val bio: String = "",
    val cidade: String = "Portel/PA",
    val verificado: Boolean = false,
    val bloqueado: Boolean = false,
    @SerialName("criado_em") val criadoEm: String = ""
)

@Serializable
data class PerfilUpdateRequest(
    val nome: String,
    val usuario: String,
    @SerialName("foto_url") val fotoUrl: String,
    @SerialName("cor_avatar") val corAvatar: String,
    val bio: String,
    val cidade: String
)

@Serializable
data class PerfilInsertRequest(
    val id: String,
    val usuario: String,
    val nome: String,
    @SerialName("foto_url") val fotoUrl: String = "",
    @SerialName("cor_avatar") val corAvatar: String = "purple",
    val bio: String = "",
    val cidade: String = "Portel/PA"
)

@Serializable
data class AdminDto(
    @SerialName("user_id") val userId: String
)

@Serializable
data class VideoDto(
    val id: String,
    @SerialName("dono_id") val donoId: String,
    val legenda: String,
    val hashtags: List<String> = emptyList(),
    @SerialName("video_url") val videoUrl: String,
    @SerialName("capa_url") val capaUrl: String = "",
    val audio: String = "Áudio original do vídeo",
    val visibilidade: String = "public",
    @SerialName("texto_sobre_video") val textoSobreVideo: String = "",
    val adesivo: String = "",
    @SerialName("filtro_saturacao") val filtroSaturacao: Int = 100,
    @SerialName("filtro_brilho") val filtroBrilho: Int = 100,
    @SerialName("filtro_contraste") val filtroContraste: Int = 100,
    @SerialName("tamanho_mb") val tamanhoMb: Int = 0,
    val compartilhamentos: Int = 0,
    val removido: Boolean = false,
    @SerialName("criado_em") val criadoEm: String = ""
)

@Serializable
data class VideoInsertRequest(
    @SerialName("dono_id") val donoId: String,
    val legenda: String,
    val hashtags: List<String>,
    @SerialName("video_url") val videoUrl: String,
    @SerialName("capa_url") val capaUrl: String,
    val audio: String,
    val visibilidade: String,
    @SerialName("texto_sobre_video") val textoSobreVideo: String,
    val adesivo: String,
    @SerialName("filtro_saturacao") val filtroSaturacao: Int,
    @SerialName("filtro_brilho") val filtroBrilho: Int,
    @SerialName("filtro_contraste") val filtroContraste: Int,
    @SerialName("tamanho_mb") val tamanhoMb: Int
)

@Serializable
data class CurtidaDto(
    @SerialName("video_id") val videoId: String,
    @SerialName("usuario_id") val usuarioId: String,
    @SerialName("criado_em") val criadoEm: String = ""
)

@Serializable
data class CurtidaInsertRequest(
    @SerialName("video_id") val videoId: String,
    @SerialName("usuario_id") val usuarioId: String
)

@Serializable
data class ComentarioDto(
    val id: String,
    @SerialName("video_id") val videoId: String,
    @SerialName("autor_id") val autorId: String,
    val texto: String,
    @SerialName("criado_em") val criadoEm: String = ""
)

@Serializable
data class ComentarioInsertRequest(
    @SerialName("video_id") val videoId: String,
    @SerialName("autor_id") val autorId: String,
    val texto: String
)

@Serializable
data class SeguidorDto(
    @SerialName("seguidor_id") val seguidorId: String,
    @SerialName("seguido_id") val seguidoId: String,
    @SerialName("criado_em") val criadoEm: String = ""
)

@Serializable
data class SeguidorInsertRequest(
    @SerialName("seguidor_id") val seguidorId: String,
    @SerialName("seguido_id") val seguidoId: String
)

@Serializable
data class VideoSalvoDto(
    @SerialName("video_id") val videoId: String,
    @SerialName("usuario_id") val usuarioId: String,
    @SerialName("criado_em") val criadoEm: String = ""
)

@Serializable
data class VideoSalvoInsertRequest(
    @SerialName("video_id") val videoId: String,
    @SerialName("usuario_id") val usuarioId: String
)

@Serializable
data class MensagemDto(
    val id: String,
    @SerialName("remetente_id") val remetenteId: String,
    @SerialName("destinatario_id") val destinatarioId: String,
    val texto: String,
    val lida: Boolean = false,
    @SerialName("criado_em") val criadoEm: String = ""
)

@Serializable
data class MensagemInsertRequest(
    @SerialName("remetente_id") val remetenteId: String,
    @SerialName("destinatario_id") val destinatarioId: String,
    val texto: String
)

@Serializable
data class DenunciaDto(
    val id: String,
    @SerialName("video_id") val videoId: String,
    @SerialName("denunciante_id") val denuncianteId: String,
    val motivo: String,
    val detalhes: String = "",
    val status: String = "pendente",
    @SerialName("criado_em") val criadoEm: String = ""
)

@Serializable
data class DenunciaInsertRequest(
    @SerialName("video_id") val videoId: String,
    @SerialName("denunciante_id") val denuncianteId: String,
    val motivo: String,
    val detalhes: String
)

@Serializable
data class R2SignRequest(
    val fileName: String,
    val contentType: String,
    val sizeBytes: Long
)

@Serializable
data class R2SignResponse(
    val uploadUrl: String? = null,
    val signedUrl: String? = null,
    val publicUrl: String? = null,
    val fileUrl: String? = null
)
