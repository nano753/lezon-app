package com.example.util

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

object LezonErrorMapper {

    fun toFriendlyMessage(
        throwable: Throwable?,
        fallback: String = "Algo deu errado por aqui. Tente novamente em instantes."
    ): String {
        if (throwable == null) return fallback
        val msg = throwable.message?.trim().orEmpty()

        return when (throwable) {
            is UnknownHostException, is ConnectException ->
                "Sem conexão com a internet. Verifique seu Wi-Fi ou dados móveis e tente novamente."
            is SocketTimeoutException ->
                "A conexão demorou mais que o esperado. Tente novamente em instantes."
            is SSLException ->
                "Não foi possível estabelecer uma conexão segura. Confira a data do aparelho e a internet."
            is IOException ->
                if (looksFriendlyPortuguese(msg)) msg
                else "Não foi possível falar com o servidor agora. Verifique sua internet e tente de novo."
            else -> friendlyFromText(msg, fallback)
        }
    }

    fun friendlyFromText(rawMessage: String, fallback: String): String {
        val trimmed = rawMessage.trim()
        if (trimmed.isBlank()) return fallback
        val lower = trimmed.lowercase()

        return when {
            "unable to resolve host" in lower || "failed to connect" in lower || "network is unreachable" in lower ->
                "Sem conexão com a internet. Verifique seu Wi-Fi ou dados móveis e tente novamente."
            "timeout" in lower || "timed out" in lower ->
                "A conexão demorou mais que o esperado. Tente novamente em instantes."
            "invalid login credentials" in lower ->
                "E-mail ou senha não conferem. Confira e tente novamente."
            "email not confirmed" in lower ->
                "Confirme seu e-mail para entrar na LEZON."
            "user already registered" in lower ->
                "Já existe uma conta cadastrada com esse e-mail."
            "rate limit" in lower || "too many requests" in lower || "429" in lower ->
                "Muitas tentativas seguidas. Aguarde um pouquinho e tente novamente."
            "row-level security" in lower || "permission denied" in lower ->
                "Você não tem permissão para fazer essa alteração."
            "json" in lower || "serialization" in lower || "unexpected token" in lower || "unexpected" in lower ->
                "Recebemos uma resposta inesperada do servidor. Tente atualizar novamente."
            looksFriendlyPortuguese(trimmed) -> trimmed
            else -> fallback
        }
    }

    private fun looksFriendlyPortuguese(message: String): Boolean {
        if (message.isBlank() || message.length > 180) return false
        val lower = message.lowercase()
        val rawTechMarkers = listOf(
            "exception",
            "stacktrace",
            "okhttp",
            "retrofit",
            "kotlinx",
            "java.",
            "android.",
            "unable to",
            "failed to",
            "illegalstate",
            "nullpointer",
            "socket"
        )
        return rawTechMarkers.none { it in lower }
    }
}
