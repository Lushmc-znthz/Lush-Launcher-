package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

sealed class MicrosoftAuthResult {
    data class DeviceCodeIssued(
        val userCode: String,
        val deviceCode: String,
        val verificationUri: String,
        val intervalSeconds: Int,
        val expiresInSeconds: Int,
        val message: String
    ) : MicrosoftAuthResult()

    data class Pending(val status: String) : MicrosoftAuthResult()

    data class Authenticated(
        val username: String,
        val uuid: String,
        val accessToken: String,
        val refreshToken: String,
        val expiresInSeconds: Long,
        val hasOwnership: Boolean,
        val capeName: String?
    ) : MicrosoftAuthResult()

    data class Error(val message: String) : MicrosoftAuthResult()
}

/**
 * Implements the official Microsoft OAuth 2.0 Device Code flow + Xbox Live + XSTS +
 * Minecraft Services ownership & profile verification. Never stores user passwords.
 */
class MicrosoftAuthService(private val client: OkHttpClient) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun requestDeviceCode(clientId: String): MicrosoftAuthResult = withContext(Dispatchers.IO) {
        if (clientId.isBlank()) {
            return@withContext MicrosoftAuthResult.Error(
                "Enter your Microsoft Azure App Client ID in Accounts to initiate official OAuth device sign-in."
            )
        }
        runCatching {
            val form = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("scope", "XboxLive.signin offline_access")
                .build()
            val req = Request.Builder()
                .url("https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode")
                .post(form)
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val err = runCatching { JSONObject(body).optString("error_description") }.getOrNull()
                    return@withContext MicrosoftAuthResult.Error(
                        err?.ifBlank { null } ?: "Microsoft OAuth error (${resp.code}). Verify your Azure Client ID."
                    )
                }
                val json = JSONObject(body)
                MicrosoftAuthResult.DeviceCodeIssued(
                    userCode = json.getString("user_code"),
                    deviceCode = json.getString("device_code"),
                    verificationUri = json.optString("verification_uri", "https://www.microsoft.com/link"),
                    intervalSeconds = json.optInt("interval", 5),
                    expiresInSeconds = json.optInt("expires_in", 900),
                    message = json.optString("message", "Open the verification link and enter the code.")
                )
            }
        }.getOrElse { ex ->
            MicrosoftAuthResult.Error("Network error: ${ex.localizedMessage ?: "Unable to reach Microsoft OAuth."}")
        }
    }

    suspend fun pollAndAuthenticate(clientId: String, deviceCode: String): MicrosoftAuthResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val form = FormBody.Builder()
                    .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                    .add("client_id", clientId.trim())
                    .add("device_code", deviceCode)
                    .build()
                val req = Request.Builder()
                    .url("https://login.microsoftonline.com/consumers/oauth2/v2.0/token")
                    .post(form)
                    .build()
                val tokenPair = client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    if (!resp.isSuccessful) {
                        val err = json.optString("error")
                        if (err == "authorization_pending" || err == "slow_down") {
                            return@withContext MicrosoftAuthResult.Pending(
                                "Waiting for browser approval…"
                            )
                        }
                        return@withContext MicrosoftAuthResult.Error(
                            json.optString("error_description", "Token exchange failed (${resp.code}).")
                        )
                    }
                    Triple(
                        json.getString("access_token"),
                        json.optString("refresh_token", ""),
                        json.optLong("expires_in", 3600L)
                    )
                }

                // 1) Xbox Live Authenticate
                val xblPayload = JSONObject().apply {
                    put("Properties", JSONObject().apply {
                        put("AuthMethod", "RPS")
                        put("SiteName", "user.auth.xboxlive.com")
                        put("RpsTicket", "d=${tokenPair.first}")
                    })
                    put("RelyingParty", "http://auth.xboxlive.com")
                    put("TokenType", "JWT")
                }
                val xblResp = postJson("https://user.auth.xboxlive.com/user/authenticate", xblPayload)
                val xblToken = xblResp.getString("Token")
                val userHash = xblResp.getJSONObject("DisplayClaims")
                    .getJSONArray("xui").getJSONObject(0).getString("uhs")

                // 2) XSTS Authorize
                val xstsPayload = JSONObject().apply {
                    put("Properties", JSONObject().apply {
                        put("SandboxId", "RETAIL")
                        put("UserTokens", JSONArray().put(xblToken))
                    })
                    put("RelyingParty", "rp://api.minecraftservices.com/")
                    put("TokenType", "JWT")
                }
                val xstsResp = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", xstsPayload)
                val xstsToken = xstsResp.getString("Token")

                // 3) Minecraft Services login_with_xbox
                val mcPayload = JSONObject().apply {
                    put("identityToken", "XBL3.0 x=$userHash;$xstsToken")
                }
                val mcLogin = postJson(
                    "https://api.minecraftservices.com/authentication/login_with_xbox",
                    mcPayload
                )
                val mcAccessToken = mcLogin.getString("access_token")

                // 4) Entitlement / ownership check
                val hasOwnership = checkEntitlement(mcAccessToken)
                if (!hasOwnership) {
                    return@withContext MicrosoftAuthResult.Error(
                        "This Microsoft account does not own Minecraft: Java Edition."
                    )
                }

                // 5) Fetch Minecraft profile
                val profileReq = Request.Builder()
                    .url("https://api.minecraftservices.com/minecraft/profile")
                    .addHeader("Authorization", "Bearer $mcAccessToken")
                    .get()
                    .build()
                client.newCall(profileReq).execute().use { resp ->
                    val pBody = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext MicrosoftAuthResult.Error(
                            "Could not load Minecraft profile (${resp.code})."
                        )
                    }
                    val pJson = JSONObject(pBody)
                    val capes = pJson.optJSONArray("capes")
                    val activeCape = if (capes != null && capes.length() > 0) {
                        (0 until capes.length())
                            .map { capes.getJSONObject(it) }
                            .firstOrNull { it.optString("state") == "ACTIVE" }
                            ?.optString("alias")
                    } else null

                    MicrosoftAuthResult.Authenticated(
                        username = pJson.getString("name"),
                        uuid = pJson.getString("id"),
                        accessToken = mcAccessToken,
                        refreshToken = tokenPair.second,
                        expiresInSeconds = tokenPair.third,
                        hasOwnership = true,
                        capeName = activeCape
                    )
                }
            }.getOrElse { ex ->
                MicrosoftAuthResult.Error("Auth failed: ${ex.localizedMessage ?: "Unexpected error."}")
            }
        }

    private fun postJson(url: String, body: JSONObject): JSONObject {
        val req = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
            .post(body.toString().toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { resp ->
            val str = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code} from $url")
            return JSONObject(str)
        }
    }

    private fun checkEntitlement(mcToken: String): Boolean {
        val req = Request.Builder()
            .url("https://api.minecraftservices.com/entitlements/mcstore")
            .addHeader("Authorization", "Bearer $mcToken")
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use false
            val json = JSONObject(resp.body?.string().orEmpty())
            val items = json.optJSONArray("items") ?: return@use false
            (0 until items.length()).any { idx ->
                val name = items.getJSONObject(idx).optString("name")
                name == "game_minecraft" || name == "product_minecraft"
            }
        }
    }
}
