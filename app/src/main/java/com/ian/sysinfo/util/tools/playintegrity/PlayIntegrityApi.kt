package com.ian.sysinfo.util.tools.playintegrity

import android.content.Context
import android.util.Base64
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object PlayIntegrityApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    suspend fun requestToken(context: Context, nonce: String): String = withContext(Dispatchers.IO) {
        val manager = IntegrityManagerFactory.create(context)
        val request = IntegrityTokenRequest.builder()
            .setNonce(nonce)
            .build()
        val response = manager.requestIntegrityToken(request).await()
        response.token()
    }

    suspend fun verifyWithServer(
        serverUrl: String,
        token: String,
        nonce: String
    ): PlayIntegrityResponse = withContext(Dispatchers.IO) {
        val url = "$serverUrl/api/playintegrity/check?token=$token&nonce=$nonce"
        val request = Request.Builder().get().url(url).build()
        val response = client.newCall(request).execute()

        if (!response.isSuccessful) {
            val body = response.body?.string() ?: "Empty response"
            throw Exception("Server error ${response.code}: $body")
        }

        val body = response.body?.string() ?: throw Exception("Empty response body")
        val json = org.json.JSONObject(body)

        if (json.has("error")) {
            throw Exception(json.getString("error"))
        }

        gson.fromJson(body, PlayIntegrityResponse::class.java)
    }

    suspend fun getNonceFromServer(serverUrl: String): String = withContext(Dispatchers.IO) {
        val url = "$serverUrl/api/playintegrity/nonce"
        val request = Request.Builder().get().url(url).build()
        val response = client.newCall(request).execute()

        if (!response.isSuccessful) {
            throw Exception("Failed to get nonce: ${response.code}")
        }

        response.body?.string() ?: throw Exception("Empty nonce response")
    }

    fun generateLocalNonce(length: Int = 50): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val sb = StringBuilder(length)
        for (i in 0 until length) {
            sb.append(chars[(Math.random() * chars.length).toInt()])
        }
        return Base64.encodeToString(sb.toString().toByteArray(Charsets.UTF_8), Base64.URL_SAFE)
    }
}
