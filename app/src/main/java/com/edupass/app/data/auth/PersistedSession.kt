package com.edupass.app.data.auth

import com.edupass.app.data.remote.dto.StudentProfile
import com.edupass.app.data.remote.dto.UserProfile
import com.google.gson.JsonParser
import java.util.Base64

/**
 * Complete authenticated session persisted securely on device.
 *
 * Security notes:
 * - Never log any field containing tokens.
 * - [toString] is overridden to avoid leaking tokens in crash/debug logs.
 */
data class PersistedSession(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val expiresAtEpochSeconds: Long?,
    val mustChangePassword: Boolean,
    val profile: UserProfile,
    val studentProfile: StudentProfile? = null
) {
    /**
     * Effective expiry timestamp in Unix epoch seconds, preferring explicit
     * backend metadata and falling back to the JWT `exp` claim.
     */
    fun effectiveExpiryEpochSeconds(): Long? {
        return expiresAtEpochSeconds ?: JwtExpiryParser.extractExpEpochSeconds(accessToken)
    }

    /**
     * Returns true when the access token is already expired or will expire
     * within [skewSeconds]. Returns false if no expiry claim is available.
     */
    fun isAccessTokenExpired(
        nowEpochSeconds: Long,
        skewSeconds: Long = DEFAULT_EXPIRY_SKEW_SECONDS
    ): Boolean {
        val exp = effectiveExpiryEpochSeconds() ?: return false
        return nowEpochSeconds + skewSeconds >= exp
    }

    override fun toString(): String {
        return "PersistedSession(role=${profile.role}, mustChangePassword=$mustChangePassword, " +
            "hasExpiry=${effectiveExpiryEpochSeconds() != null})"
    }

    companion object {
        const val DEFAULT_EXPIRY_SKEW_SECONDS = 60L
    }
}

/**
 * Parses the `exp` claim from a JWT payload without verifying the signature.
 *
 * This is used strictly for proactive client-side refresh scheduling.
 * All authorization and signature verification remain strictly on the backend.
 */
object JwtExpiryParser {
    fun extractExpEpochSeconds(jwt: String): Long? {
        val parts = jwt.split('.')
        if (parts.size < 2) return null
        return try {
            val decodedBytes = Base64.getUrlDecoder().decode(parts[1])
            val payload = JsonParser.parseString(String(decodedBytes, Charsets.UTF_8)).asJsonObject
            val expElement = payload.get("exp") ?: return null
            if (expElement.isJsonPrimitive && expElement.asJsonPrimitive.isNumber) {
                expElement.asLong
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
