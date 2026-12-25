package com.rotinafitness.app.domain.model

import kotlinx.serialization.Serializable
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

@Serializable
data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAtEpochSec: Long
) {
    fun isExpired(nowEpochSec: Long, leewaySec: Long = 60L): Boolean {
        return nowEpochSec + leewaySec >= expiresAtEpochSec
    }
}

sealed interface AuthSignUpResult {
    data class SignedIn(val session: AuthSession) : AuthSignUpResult
    data class ConfirmationRequired(val email: String) : AuthSignUpResult
}

data class AuthCallbackTokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSec: Long
)

object SupabaseAuthCallbackParser {
    const val REDIRECT_URI = "rotinafitness://auth/callback"

    fun parseFragmentOrQuery(
        fragment: String?,
        query: String?,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L
    ): AuthCallbackTokens? {
        val params = linkedMapOf<String, String>()
        listOfNotNull(query, fragment)
            .filter { it.isNotBlank() }
            .forEach { segment ->
                segment.split("&").forEach { pair ->
                    val idx = pair.indexOf('=')
                    if (idx > 0) {
                        val key = decode(pair.substring(0, idx))
                        val value = decode(pair.substring(idx + 1))
                        params[key] = value
                    }
                }
            }

        val accessToken = params["access_token"]?.takeIf { it.isNotBlank() } ?: return null
        val refreshToken = params["refresh_token"]?.takeIf { it.isNotBlank() } ?: return null
        val expiresAt = params["expires_at"]?.toLongOrNull()
            ?: params["expires_in"]?.toLongOrNull()?.let { nowEpochSec + it }
            ?: (nowEpochSec + 3600L)

        return AuthCallbackTokens(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtEpochSec = expiresAt
        )
    }

    private fun decode(raw: String): String =
        runCatching { URLDecoder.decode(raw, StandardCharsets.UTF_8.name()) }.getOrDefault(raw)
}
