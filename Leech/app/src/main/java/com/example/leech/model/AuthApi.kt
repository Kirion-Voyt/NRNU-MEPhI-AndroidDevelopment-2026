package com.example.leech.model

import com.example.leech.BuildConfig
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class AuthTokens(
    val access: String,
    val refresh: String,
    val expiresInSeconds: Long,
    val refreshExpiresInSeconds: Long
)

class AuthRejected(val status: Int) : IOException()

class AuthApi {
    fun login(form: LoginForm): AuthTokens = request(
        "/auth/login",
        JSONObject().put("login", form.login.trim()).put("password", form.password)
    ).tokens()

    fun refresh(token: String): AuthTokens =
        request("/auth/refresh", JSONObject().put("refresh_token", token)).tokens()

    fun logout(token: String) {
        request("/auth/logout", JSONObject().put("refresh_token", token))
    }

    private fun JSONObject.tokens() = AuthTokens(
        access = getString("access_token"),
        refresh = getString("refresh_token"),
        expiresInSeconds = getLong("expires_in"),
        refreshExpiresInSeconds = getLong("refresh_expires_in")
    )

    private fun request(path: String, body: JSONObject): JSONObject {
        val base = BuildConfig.AUTH_BASE_URL
        if (base.isBlank()) throw IOException("Authentication server is not configured")
        val connection = URL(base.trimEnd('/') + path).openConnection() as HttpsURLConnection
        try {
            connection.requestMethod = "POST"
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 5000
            connection.readTimeout = 8000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            val payload = body.toString().toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(payload.size)
            connection.outputStream.use { it.write(payload) }
            val status = connection.responseCode
            if (status == 400 || status == 401 || status == 429) throw AuthRejected(status)
            if (status != 200) throw IOException("Authentication service unavailable")
            return JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }
}
