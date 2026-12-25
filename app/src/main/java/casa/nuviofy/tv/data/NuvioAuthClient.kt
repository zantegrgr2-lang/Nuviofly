package casa.nuviofy.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

class NuvioAuthClient {

    fun normalizeServerUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) return NUVIO_DEFAULT_SERVER_URL
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }
    }

    suspend fun signInWithPassword(
        serverUrl: String,
        apiKey: String,
        email: String,
        password: String
    ): Result<NuvioSession> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(serverUrl)
            val cleanEmail = email.trim()
            require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
                "Enter a valid Nuvio account email"
            }
            require(password.length >= 6) {
                "Password must be at least 6 characters"
            }

            val payload = JSONObject().apply {
                put("email", cleanEmail)
                put("password", password)
            }
            val (code, body) = executeJsonRequest(
                url = "$base/auth/v1/token?grant_type=password",
                method = "POST",
                body = payload.toString(),
                apiKey = apiKey
            )
            if (code !in 200..299) {
                throw IllegalStateException(extractErrorMessage(code, body, "Sign-in failed"))
            }
            parseAuthResponse(body = body, serverUrl = base, apiKey = apiKey.trim(), fallbackEmail = cleanEmail)
        }
    }

    suspend fun signUpWithPassword(
        serverUrl: String,
        apiKey: String,
        email: String,
        password: String,
        displayName: String
    ): Result<NuvioSession> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(serverUrl)
            val cleanEmail = email.trim()
            val cleanName = displayName.trim()
            require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
                "Enter a valid email address"
            }
            require(password.length >= 6) {
                "Password must be at least 6 characters"
            }

            val payload = JSONObject().apply {
                put("email", cleanEmail)
                put("password", password)
                if (cleanName.isNotEmpty()) {
                    put("data", JSONObject().apply {
                        put("full_name", cleanName)
                        put("name", cleanName)
                    })
                }
            }
            val (code, body) = executeJsonRequest(
                url = "$base/auth/v1/signup",
                method = "POST",
                body = payload.toString(),
                apiKey = apiKey
            )
            if (code !in 200..299) {
                throw IllegalStateException(extractErrorMessage(code, body, "Account creation failed"))
            }
            val root = JSONObject(body)
            val token = root.optString("access_token")
            if (token.isBlank()) {
                throw IllegalStateException(
                    "Account created! Check $cleanEmail to verify your address, then sign in."
                )
            }
            parseAuthResponse(body = body, serverUrl = base, apiKey = apiKey.trim(), fallbackEmail = cleanEmail)
        }
    }

    suspend fun signInWithToken(
        serverUrl: String,
        apiKey: String,
        rawAccessToken: String,
        refreshToken: String = ""
    ): Result<NuvioSession> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(serverUrl)
            val cleanToken = rawAccessToken.trim().removePrefix("Bearer ").trim()
            require(cleanToken.length >= 16) {
                "Paste a valid Nuvio TV access token"
            }
            val (code, body) = executeJsonRequest(
                url = "$base/auth/v1/user",
                method = "GET",
                body = null,
                apiKey = apiKey,
                bearerToken = cleanToken
            )
            if (code !in 200..299) {
                throw IllegalStateException(extractErrorMessage(code, body, "Session token was rejected"))
            }
            val userObj = JSONObject(body)
            val uid = userObj.optString("id")
            val email = userObj.optString("email")
            val meta = userObj.optJSONObject("user_metadata")
            val displayName = meta?.optString("full_name")?.takeIf { it.isNotBlank() }
                ?: meta?.optString("name")?.takeIf { it.isNotBlank() }
                ?: meta?.optString("username")?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@").ifBlank { "Nuvio Viewer" }
            NuvioSession(
                userId = uid,
                email = email,
                displayName = displayName,
                accessToken = cleanToken,
                refreshToken = refreshToken.trim(),
                serverUrl = base,
                apiKey = apiKey.trim(),
                expiresAtMs = System.currentTimeMillis() + 3600_000L,
                signedInAtMs = System.currentTimeMillis()
            )
        }
    }

    suspend fun refreshSession(session: NuvioSession): Result<NuvioSession> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(session.serverUrl)
            if (session.refreshToken.isBlank()) {
                return@runCatching signInWithToken(base, session.apiKey, session.accessToken).getOrThrow()
            }
            val payload = JSONObject().apply {
                put("refresh_token", session.refreshToken)
            }
            val (code, body) = executeJsonRequest(
                url = "$base/auth/v1/token?grant_type=refresh_token",
                method = "POST",
                body = payload.toString(),
                apiKey = session.apiKey
            )
            if (code !in 200..299) {
                throw IllegalStateException(extractErrorMessage(code, body, "Could not refresh session"))
            }
            parseAuthResponse(
                body = body,
                serverUrl = base,
                apiKey = session.apiKey,
                fallbackEmail = session.email
            )
        }
    }

    suspend fun startTvPairing(
        serverUrl: String,
        apiKey: String
    ): Result<NuvioTvPairingSession> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(serverUrl)
            val (code, body) = executeJsonRequest(
                url = "$base/functions/v1/tv-login-start",
                method = "POST",
                body = JSONObject().apply { put("client", "android") }.toString(),
                apiKey = apiKey
            )
            if (code !in 200..299) {
                throw IllegalStateException(
                    extractErrorMessage(
                        code = code,
                        body = body,
                        fallback = "TV pairing endpoint returned HTTP $code. Open nuvio.tv/tv-login or sign in with Email/Token."
                    )
                )
            }
            val json = JSONObject(body)
            val userCode = json.optString("user_code").ifBlank { json.optString("code") }
            val deviceCode = json.optString("device_code").ifBlank { userCode }
            val verifyUrl = json.optString("verification_uri").ifBlank {
                json.optString("url").ifBlank { NUVIO_TV_LINK_WEB_URL }
            }
            val expires = json.optInt("expires_in", 300).coerceIn(30, 1800)
            require(userCode.isNotBlank()) { "Nuvio server did not return a pairing code" }
            NuvioTvPairingSession(
                code = userCode,
                verifyUrl = verifyUrl,
                deviceCode = deviceCode,
                expiresInSec = expires
            )
        }
    }

    suspend fun pollTvPairing(
        serverUrl: String,
        apiKey: String,
        deviceCode: String
    ): Result<NuvioSession?> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(serverUrl)
            val payload = JSONObject().apply {
                put("device_code", deviceCode)
            }
            val (code, body) = executeJsonRequest(
                url = "$base/functions/v1/tv-login-poll",
                method = "POST",
                body = payload.toString(),
                apiKey = apiKey
            )
            if (code == 202 || code == 428) return@runCatching null
            if (code !in 200..299) {
                val lower = body.lowercase()
                if (lower.contains("pending") || lower.contains("waiting")) return@runCatching null
                throw IllegalStateException(extractErrorMessage(code, body, "TV pairing poll failed"))
            }
            val root = JSONObject(body)
            val status = root.optString("status").lowercase()
            if (status == "pending" || status == "waiting") return@runCatching null
            val token = root.optString("access_token")
            if (token.isBlank()) return@runCatching null
            parseAuthResponse(body = body, serverUrl = base, apiKey = apiKey.trim(), fallbackEmail = "")
        }
    }

    suspend fun signOut(session: NuvioSession): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeServerUrl(session.serverUrl)
            if (session.accessToken.isNotBlank()) {
                executeJsonRequest(
                    url = "$base/auth/v1/logout",
                    method = "POST",
                    body = "{}",
                    apiKey = session.apiKey,
                    bearerToken = session.accessToken
                )
            }
        }
    }

    private fun parseAuthResponse(
        body: String,
        serverUrl: String,
        apiKey: String,
        fallbackEmail: String
    ): NuvioSession {
        val root = JSONObject(body)
        val accessToken = root.optString("access_token")
        require(accessToken.isNotBlank()) { "Nuvio server response did not include an access token" }
        val refreshToken = root.optString("refresh_token")
        val expiresIn = root.optLong("expires_in", 3600L).coerceAtLeast(60L)
        val userObj = root.optJSONObject("user")
        val userId = userObj?.optString("id").orEmpty()
        val email = userObj?.optString("email")?.takeIf { it.isNotBlank() } ?: fallbackEmail
        val meta = userObj?.optJSONObject("user_metadata")
        val displayName = meta?.optString("full_name")?.takeIf { it.isNotBlank() }
            ?: meta?.optString("name")?.takeIf { it.isNotBlank() }
            ?: meta?.optString("username")?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").ifBlank { "Nuvio Viewer" }

        return NuvioSession(
            userId = userId,
            email = email,
            displayName = displayName,
            accessToken = accessToken,
            refreshToken = refreshToken,
            serverUrl = serverUrl,
            apiKey = apiKey,
            expiresAtMs = System.currentTimeMillis() + (expiresIn * 1000L),
            signedInAtMs = System.currentTimeMillis()
        )
    }

    private fun extractErrorMessage(code: Int, body: String, fallback: String): String {
        val parsed = runCatching {
            val json = JSONObject(body)
            json.optString("msg").ifBlank {
                json.optString("error_description").ifBlank {
                    json.optString("message").ifBlank {
                        json.optString("error")
                    }
                }
            }
        }.getOrDefault("")
        if (parsed.isNotBlank()) {
            return if (parsed.contains("apikey", ignoreCase = true) || code == 401) {
                "$parsed (check your Nuvio Publishable API Key in Server Settings)"
            } else {
                parsed
            }
        }
        return when (code) {
            400 -> "Invalid credentials or request ($fallback)"
            401, 403 -> "Unauthorized — check your credentials or Nuvio Publishable API Key"
            404 -> "Nuvio auth endpoint not found at this server URL"
            429 -> "Too many login attempts — please wait a moment and try again"
            else -> "$fallback (HTTP $code)"
        }
    }

    private fun executeJsonRequest(
        url: String,
        method: String,
        body: String?,
        apiKey: String,
        bearerToken: String? = null
    ): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Nuviofy/2.1.5 (Android)")
            if (apiKey.isNotBlank()) {
                setRequestProperty("apikey", apiKey.trim())
            }
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        return try {
            if (body != null) {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            code to text
        } finally {
            conn.disconnect()
        }
    }
}
