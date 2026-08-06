package com.ian.sysinfo.util

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import com.ian.sysinfo.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class UpdateResult {
    data object UpToDate : UpdateResult()
    data class Available(
        val version: String,
        val apkUrl: String,
        val changelog: String
    ) : UpdateResult()
    data class Error(val message: String) : UpdateResult()
}

object UpdateChecker {

    private const val REPO_OWNER = "iicebearz"
    private const val REPO_NAME = "IAN-Sysinfo"
    private const val API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun check(): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .get()
                .url(API_URL)
                .addHeader("Accept", "application/vnd.github.v3+json")
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext UpdateResult.Error("Empty response")

            if (!response.isSuccessful) {
                return@withContext UpdateResult.Error("HTTP ${response.code}")
            }

            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "")
            val latestVersion = tagName.removePrefix("v").trim()

            if (latestVersion.isBlank()) {
                return@withContext UpdateResult.Error("No version in release")
            }

            val currentVersion = BuildConfig.VERSION_NAME.trim()
            if (!isNewer(latestVersion, currentVersion)) {
                return@withContext UpdateResult.UpToDate
            }

            val apkUrl = findApkUrl(json)
            if (apkUrl.isNullOrBlank()) {
                return@withContext UpdateResult.Error("No APK in release")
            }

            val changelog = json.optString("body", "").trim()

            UpdateResult.Available(
                version = latestVersion,
                apkUrl = apkUrl,
                changelog = changelog
            )
        } catch (e: Exception) {
            UpdateResult.Error(e.message ?: "Unknown error")
        }
    }

    private fun findApkUrl(json: JSONObject): String? {
        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            if (name.endsWith(".apk")) {
                return asset.optString("browser_download_url", "")
            }
        }
        return null
    }

    fun isNewer(latest: String, current: String): Boolean {
        val latestParts = latest.split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = current.split(".").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(latestParts.size, currentParts.size)

        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    fun downloadApk(context: Context, apkUrl: String): Long {
        val fileName = "IAN-SysInfo-${System.currentTimeMillis()}.apk"
        val request = DownloadManager.Request(Uri.parse(apkUrl))
            .setTitle("Downloading update")
            .setDescription("IAN SysInfo update")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return dm.enqueue(request)
    }

}
