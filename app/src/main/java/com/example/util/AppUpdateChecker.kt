package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AppLinks {
    const val GITHUB_REPO_URL = "https://github.com/Yafesh-sh/Mistri-Bhai"
    const val GITHUB_RELEASES_URL = "https://github.com/Yafesh-sh/Mistri-Bhai/releases"
    const val GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/Yafesh-sh/Mistri-Bhai/releases/latest"

    fun openSafeHttpsUrl(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}

sealed class AppUpdateResult {
    data class UpToDate(val currentVersion: String) : AppUpdateResult()
    data class UpdateAvailable(
        val latestVersion: String,
        val downloadUrl: String,
        val releasePageUrl: String,
        val releaseNotes: String
    ) : AppUpdateResult()
    data class Error(val reason: String) : AppUpdateResult()
}

suspend fun checkLatestGitHubRelease(currentVersion: String): AppUpdateResult = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(AppLinks.GITHUB_LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "MistriBhai-Android/$currentVersion")
        }
        val code = connection.responseCode
        if (code != HttpURLConnection.HTTP_OK) {
            return@withContext AppUpdateResult.Error("HTTP $code")
        }
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(body)
        val rawTag = json.optString("tag_name").trim()
        if (rawTag.isBlank()) {
            return@withContext AppUpdateResult.Error("Missing release tag")
        }
        val latestVersion = rawTag.removePrefix("v").removePrefix("V")
        val releasePageUrl = json.optString("html_url").ifBlank { AppLinks.GITHUB_RELEASES_URL }
        val notes = json.optString("body").trim().take(280)

        var apkUrl: String? = null
        var fallbackDebugApkUrl: String? = null
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").lowercase()
                val url = asset.optString("browser_download_url")
                if (name.endsWith(".apk") && url.startsWith("https://")) {
                    if (name.contains("debug")) {
                        if (fallbackDebugApkUrl == null) fallbackDebugApkUrl = url
                    } else {
                        apkUrl = url
                        break
                    }
                }
            }
        }
        val downloadUrl = apkUrl ?: fallbackDebugApkUrl ?: releasePageUrl

        if (isRemoteVersionNewer(latestVersion, currentVersion)) {
            AppUpdateResult.UpdateAvailable(
                latestVersion = latestVersion,
                downloadUrl = downloadUrl,
                releasePageUrl = releasePageUrl,
                releaseNotes = notes
            )
        } else {
            AppUpdateResult.UpToDate(currentVersion = currentVersion)
        }
    } catch (e: Exception) {
        AppUpdateResult.Error(e.localizedMessage ?: "Network error")
    } finally {
        connection?.disconnect()
    }
}

internal fun isRemoteVersionNewer(remote: String, current: String): Boolean {
    val remoteParts = parseVersionParts(remote)
    val currentParts = parseVersionParts(current)
    val maxLen = maxOf(remoteParts.size, currentParts.size)
    for (i in 0 until maxLen) {
        val r = remoteParts.getOrElse(i) { 0 }
        val c = currentParts.getOrElse(i) { 0 }
        if (r != c) return r > c
    }
    return false
}

private fun parseVersionParts(raw: String): List<Int> =
    raw.trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore("-")
        .substringBefore("+")
        .split(".")
        .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
