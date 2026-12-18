package com.jimmyjim.ironsync.domain

import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Pure domain rules for enforcing and formatting the 30-user registration ceiling
 * across email sign-up, Google ID token login, and browser OAuth callbacks.
 */
object AuthCapacityPolicy {
    const val MAX_REGISTERED_USERS: Int = 30
    const val USER_LIMIT_REACHED_CODE: String = "USER_LIMIT_REACHED"
    const val USER_LIMIT_REACHED_MESSAGE: String =
        "App user limit reached ($MAX_REGISTERED_USERS/$MAX_REGISTERED_USERS max). New registrations are currently closed."

    fun isCapacityReachedError(rawMessage: String?): Boolean {
        if (rawMessage.isNullOrBlank()) return false
        val normalized = rawMessage.lowercase()
        return normalized.contains(USER_LIMIT_REACHED_CODE.lowercase()) ||
            normalized.contains("30 users") ||
            normalized.contains("maximum limit of 30")
    }

    fun isErrorDisplayMessage(rawMessage: String?): Boolean {
        if (rawMessage.isNullOrBlank()) return false
        val lower = rawMessage.lowercase()
        return isCapacityReachedError(rawMessage) ||
            lower.contains("failed") ||
            lower.contains("error") ||
            lower.contains("cancelled") ||
            lower.contains("closed") ||
            lower.contains("missing") ||
            lower.contains("not configured")
    }

    fun mayTriggerServerUserCap(rawMessage: String?): Boolean {
        if (rawMessage.isNullOrBlank()) return false
        val normalized = rawMessage.lowercase()
        return normalized.contains("database error saving new user") ||
            normalized.contains("unexpected_failure") ||
            isCapacityReachedError(rawMessage)
    }

    fun resolveUserFacingAuthError(rawMessage: String?, isCapacityFull: Boolean): String {
        if (isCapacityReachedError(rawMessage) || (isCapacityFull && mayTriggerServerUserCap(rawMessage))) {
            return USER_LIMIT_REACHED_MESSAGE
        }
        return rawMessage?.trim()?.takeIf { it.isNotBlank() } ?: "Authentication failed"
    }

    /**
     * Extracts URL-decoded `error_description` or `error` from either query parameters
     * or URI fragment of a Supabase OAuth callback URL (`ironsync://login-callback...`).
     */
    fun extractOAuthCallbackError(uriString: String?): String? {
        if (uriString.isNullOrBlank()) return null
        val queryPart = uriString.substringAfter('?', "").substringBefore('#')
        val fragmentPart = uriString.substringAfter('#', "")
        val params = parseUrlFormParams(queryPart) + parseUrlFormParams(fragmentPart)
        return params["error_description"]?.takeIf { it.isNotBlank() }
            ?: params["error"]?.takeIf { it.isNotBlank() }
    }

    private fun parseUrlFormParams(segment: String): Map<String, String> {
        if (segment.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        for (pair in segment.split('&')) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            val key = if (idx >= 0) pair.substring(0, idx) else pair
            val value = if (idx >= 0) pair.substring(idx + 1) else ""
            val decodedKey = runCatching {
                URLDecoder.decode(key, StandardCharsets.UTF_8.name())
            }.getOrDefault(key)
            val decodedVal = runCatching {
                URLDecoder.decode(value, StandardCharsets.UTF_8.name())
            }.getOrDefault(value)
            if (decodedKey.isNotBlank()) {
                result[decodedKey] = decodedVal
            }
        }
        return result
    }
}
