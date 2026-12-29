package com.example.lynkdash

import android.content.Context
import android.util.Base64
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

/** Αποθήκευση tokens (SharedPreferences, ιδιωτικά στην εφαρμογή). */
class TokenStore(ctx: Context) {
    private val p = ctx.getSharedPreferences("tokens", Context.MODE_PRIVATE)
    private fun s(k: String) = p.getString(k, null)
    private fun s(k: String, v: String?) = p.edit().putString(k, v).apply()

    var access: String? get() = s("access"); set(v) = s("access", v)
    var refresh: String? get() = s("refresh"); set(v) = s("refresh", v)
    var ccc: String? get() = s("ccc"); set(v) = s("ccc", v)
    var userId: String? get() = s("userId"); set(v) = s("userId", v)
    var vin: String get() = s("vin") ?: ""; set(v) = s("vin", v)

    fun clear() { val v = vin; p.edit().clear().apply(); vin = v; Net.clearPins() }
    val loggedIn get() = refresh != null
}

object Auth {
    private val http = OkHttpClient()
    private val JSON = "application/json".toMediaType()
    private var verifier = ""

    private fun b64(b: ByteArray) =
        Base64.encodeToString(b, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)

    /** URL για το WebView (login + CAPTCHA/MFA γίνονται εκεί). */
    fun buildAuthorizeUrl(): String {
        verifier = b64(ByteArray(48).also { SecureRandom().nextBytes(it) })
        val challenge = b64(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        fun e(s: String) = URLEncoder.encode(s, "UTF-8")
        return "${LynkConfig.AUTHORIZE_URL}?response_type=code" +
            "&client_id=${e(LynkConfig.CLIENT_ID)}" +
            "&redirect_uri=${e(LynkConfig.REDIRECT_URI)}" +
            "&scope=${e(LynkConfig.SCOPE_AUTHORIZE)}" +
            "&code_challenge=$challenge&code_challenge_method=S256"
    }

    /** code -> access/refresh -> CCC token -> userId. Καλείται σε background thread. */
    fun exchangeCode(code: String, store: TokenStore) {
        val body = FormBody.Builder()
            .add("client_info", "1")
            .add("scope", LynkConfig.SCOPE_TOKEN)
            .add("code", code)
            .add("grant_type", "authorization_code")
            .add("code_verifier", verifier)
            .add("redirect_uri", LynkConfig.REDIRECT_URI)
            .add("client_id", LynkConfig.CLIENT_ID)
            .build()
        val req = Request.Builder().url(LynkConfig.TOKEN_URL)
            .header("accept", "application/json")
            .header("x-client-ver", "1.2.22")
            .header("user-agent", LynkConfig.TOKEN_USER_AGENT)
            .post(body).build()
        val j = send(req)
        j.optString("refresh_token").takeIf { it.isNotEmpty() }?.let { store.refresh = it }
        val at = j.optString("access_token")
        store.access = at
        store.ccc = sendDeviceLogin(at)
        ensureUserId(store)
    }

    /** Refresh token -> νέο access -> νέο CCC token. */
    fun refresh(store: TokenStore): Boolean {
        val rt = store.refresh ?: return false
        return runCatching {
            val body = FormBody.Builder()
                .add("refresh_token", rt)
                .add("grant_type", "refresh_token")
                .build()
            val req = Request.Builder().url(LynkConfig.REFRESH_URL)
                .header("accept", "application/json")
                .header("user-agent", LynkConfig.REFRESH_USER_AGENT)
                .post(body).build()
            val j = send(req)
            val newRt = j.optString("refresh_token")
            require(newRt.isNotEmpty()) { "no refresh token" }
            store.refresh = newRt
            val at = j.getString("access_token")
            store.access = at
            store.ccc = sendDeviceLogin(at)
        }.isSuccess
    }

    /** Έγκυρο CCC token (ανανεώνεται αν έληξε). */
    fun cccToken(store: TokenStore): String {
        val t = store.ccc
        if (t == null || isExpired(t)) {
            if (!refresh(store)) throw UnauthorizedException()
        }
        return store.ccc ?: throw UnauthorizedException()
    }

    fun ensureUserId(store: TokenStore): String? {
        store.userId?.let { return it }
        val ccc = store.ccc ?: return null
        if (store.vin.isBlank()) return null
        val req = Request.Builder()
            .url(LynkConfig.DRIVERS_URL.replace("{vin}", store.vin))
            .header("accept", "application/json")
            .header("Authorization", "Bearer $ccc").build()
        val id = runCatching {
            send(req).getJSONArray("drivers").getJSONObject(0).getString("userId")
        }.getOrNull()
        store.userId = id
        return id
    }

    private fun sendDeviceLogin(accessToken: String): String {
        val json = JSONObject().put("deviceUuid", UUID.randomUUID().toString()).put("isLogin", true)
        val req = Request.Builder().url(LynkConfig.VALIDATE_SESSION_URL)
            .header("user-agent", LynkConfig.REFRESH_USER_AGENT)
            .header("accept", "application/json")
            .header("X-Auth-Token", accessToken)
            .header("api-version", "1")
            .post(json.toString().toRequestBody(JSON)).build()
        return send(req).getString("cccToken")
    }

    private fun send(req: Request): JSONObject {
        val resp = try { Net.client(req.url.host).newCall(req).execute() }
        catch (e: java.io.IOException) {
            throw java.io.IOException("${req.url.host}${req.url.encodedPath} → ${e.javaClass.simpleName}: ${e.message}", e)
        }
        resp.use { r ->
            val txt = r.body?.string().orEmpty()
            if (!r.isSuccessful) error("HTTP ${r.code} ${req.url.host}${req.url.encodedPath}: ${txt.take(300)}")
            return JSONObject(txt)
        }
    }

    private fun isExpired(jwt: String): Boolean = runCatching {
        val payload = jwt.split(".")[1]
        val exp = JSONObject(String(Base64.decode(payload, Base64.URL_SAFE))).getLong("exp")
        exp < System.currentTimeMillis() / 1000 + 30
    }.getOrDefault(true)
}
