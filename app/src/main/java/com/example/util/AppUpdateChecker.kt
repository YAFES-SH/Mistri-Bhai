package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object AppLinks {
    const val GITHUB_REPO_URL = "https://github.com/Yafesh-sh/Mistri-Bhai"
    const val GITHUB_RELEASES_URL = "https://github.com/Yafesh-sh/Mistri-Bhai/releases"
    const val GITHUB_LATEST_RELEASE_PAGE = "https://github.com/Yafesh-sh/Mistri-Bhai/releases/latest"
    const val GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/Yafesh-sh/Mistri-Bhai/releases/latest"
    const val GITHUB_RELEASE_BY_TAG_API = "https://api.github.com/repos/Yafesh-sh/Mistri-Bhai/releases/tags/"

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

    fun shareAppDownloadLink(context: Context, downloadUrl: String, isBn: Boolean) {
        val safeUrl = downloadUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: GITHUB_LATEST_RELEASE_PAGE
        val shareText = if (isBn) {
            "মিস্ত্রি ভাই (Mistri Bhai) — আপনার এলাকার বিশ্বস্ত মিস্ত্রি খুঁজুন সহজেই! কোনো GPS বা NID লাগে না, ১০০% ফ্রি ও ওপেন-সোর্স।\n\nডাউনলোড করুন (Android):\n$safeUrl"
        } else {
            "Mistri Bhai — Find trusted local workers across Bangladesh! Zero GPS, zero NID, 100% free & open-source.\n\nDownload APK (Android):\n$safeUrl"
        }
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Mistri Bhai Android App")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            val chooser = Intent.createChooser(
                sendIntent,
                if (isBn) "অ্যাপ লিংক শেয়ার করুন" else "Share Mistri Bhai"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            // No share handler available
        }
    }
}

sealed class AppUpdateResult {
    data class UpToDate(val currentVersion: String) : AppUpdateResult()
    data class UpdateAvailable(
        val latestVersion: String,
        val downloadUrl: String,
        val releasePageUrl: String,
        val releaseNotes: String,
        val isDirectApk: Boolean
    ) : AppUpdateResult()
    data class Error(val reason: String) : AppUpdateResult()
}

sealed class ApkDownloadState {
    data object Idle : ApkDownloadState()
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : ApkDownloadState()
    data class Completed(val apkFile: File) : ApkDownloadState()
    data class Failed(val reason: String) : ApkDownloadState()
}

enum class InstallLaunchResult {
    LAUNCHED,
    NEEDS_UNKNOWN_SOURCES_PERMISSION,
    FAILED
}

data class ReleaseEntry(
    val version: String,
    val title: String,
    val publishedDate: String,
    val lines: List<String>,
    val htmlUrl: String,
    val isNewUpdate: Boolean = false
)

sealed class ReleasesFeedState {
    data object Loading : ReleasesFeedState()
    data class Success(val releases: List<ReleaseEntry>) : ReleasesFeedState()
    data class Error(val reason: String) : ReleasesFeedState()
}

suspend fun fetchCurrentAndLatestReleases(currentVersion: String): ReleasesFeedState = withContext(Dispatchers.IO) {
    try {
        val latestJson = fetchReleaseJson(AppLinks.GITHUB_LATEST_RELEASE_API)
        val latestEntry = latestJson?.toReleaseEntry(isNewUpdate = false)

        val results = buildList {
            if (latestEntry != null && isRemoteVersionNewer(latestEntry.version, currentVersion)) {
                // Suggested new version (not yet installed)
                add(latestEntry.copy(isNewUpdate = true))
                // Also fetch the currently installed version's release notes directly
                val cleanCurrentTag = currentVersion.trim().removePrefix("v").removePrefix("V")
                val currentJson = fetchReleaseJson("${AppLinks.GITHUB_RELEASE_BY_TAG_API}v$cleanCurrentTag")
                    ?: fetchReleaseJson("${AppLinks.GITHUB_RELEASE_BY_TAG_API}$cleanCurrentTag")
                currentJson?.toReleaseEntry(isNewUpdate = false)?.let { add(it) }
            } else if (latestEntry != null && latestEntry.version.equals(currentVersion.trim().removePrefix("v").removePrefix("V"), ignoreCase = true)) {
                // Latest release is the currently installed version
                add(latestEntry)
            } else {
                // Current version may differ from latest (e.g. local/newer build): look up exact tag
                val cleanCurrentTag = currentVersion.trim().removePrefix("v").removePrefix("V")
                val currentJson = fetchReleaseJson("${AppLinks.GITHUB_RELEASE_BY_TAG_API}v$cleanCurrentTag")
                    ?: fetchReleaseJson("${AppLinks.GITHUB_RELEASE_BY_TAG_API}$cleanCurrentTag")
                currentJson?.toReleaseEntry(isNewUpdate = false)?.let { add(it) }
            }
        }
        ReleasesFeedState.Success(results)
    } catch (e: Exception) {
        ReleasesFeedState.Error(e.localizedMessage ?: "Network error")
    }
}

private fun JSONObject.toReleaseEntry(isNewUpdate: Boolean): ReleaseEntry? {
    if (optBoolean("draft", false)) return null
    val rawTag = optString("tag_name").trim()
    if (rawTag.isBlank()) return null
    val version = rawTag.removePrefix("v").removePrefix("V")
    return ReleaseEntry(
        version = version,
        title = optString("name").trim().ifBlank { "v$version" },
        publishedDate = optString("published_at").trim().take(10),
        lines = cleanMarkdownLines(optString("body")),
        htmlUrl = optString("html_url").trim().ifBlank { AppLinks.GITHUB_RELEASES_URL },
        isNewUpdate = isNewUpdate
    )
}

suspend fun fetchLatestApkDownloadUrl(fallbackUrl: String = AppLinks.GITHUB_LATEST_RELEASE_PAGE): String =
    withContext(Dispatchers.IO) {
        try {
            val release = fetchLatestReleaseJson() ?: return@withContext fallbackUrl
            extractApkAssetUrl(release) ?: release.optString("html_url").ifBlank { fallbackUrl }
        } catch (_: Exception) {
            fallbackUrl
        }
    }

suspend fun checkLatestGitHubRelease(currentVersion: String): AppUpdateResult = withContext(Dispatchers.IO) {
    try {
        val json = fetchLatestReleaseJson()
            ?: return@withContext AppUpdateResult.Error("GitHub unavailable")
        val rawTag = json.optString("tag_name").trim()
        if (rawTag.isBlank()) {
            return@withContext AppUpdateResult.Error("Missing release tag")
        }
        val latestVersion = rawTag.removePrefix("v").removePrefix("V")
        val releasePageUrl = json.optString("html_url").ifBlank { AppLinks.GITHUB_RELEASES_URL }
        val notes = stripMarkdownReleaseNotes(json.optString("body"))
        val apkAssetUrl = extractApkAssetUrl(json)
        val downloadUrl = apkAssetUrl ?: releasePageUrl

        if (isRemoteVersionNewer(latestVersion, currentVersion)) {
            AppUpdateResult.UpdateAvailable(
                latestVersion = latestVersion,
                downloadUrl = downloadUrl,
                releasePageUrl = releasePageUrl,
                releaseNotes = notes,
                isDirectApk = apkAssetUrl != null
            )
        } else {
            AppUpdateResult.UpToDate(currentVersion = currentVersion)
        }
    } catch (e: Exception) {
        AppUpdateResult.Error(e.localizedMessage ?: "Network error")
    }
}

fun downloadApkInApp(
    context: Context,
    downloadUrl: String,
    version: String
): Flow<ApkDownloadState> = flow {
    if (!downloadUrl.startsWith("https://", ignoreCase = true)) {
        emit(ApkDownloadState.Failed("Invalid download URL"))
        return@flow
    }

    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    // Remove older cached APKs to keep storage lean
    updatesDir.listFiles()?.forEach { old ->
        runCatching { old.delete() }
    }

    val safeVersion = version.replace(Regex("[^a-zA-Z0-9._-]"), "")
    val targetFile = File(updatesDir, "MistriBhai-$safeVersion.apk")
    val tempFile = File(updatesDir, "MistriBhai-$safeVersion.apk.tmp")

    var connection: HttpURLConnection? = null
    try {
        emit(ApkDownloadState.Downloading(0L, -1L))
        connection = openFollowingRedirects(downloadUrl, maxRedirects = 6)
        val responseCode = connection.responseCode
        if (responseCode != HttpURLConnection.HTTP_OK) {
            emit(ApkDownloadState.Failed("HTTP $responseCode"))
            return@flow
        }

        val totalBytes = connection.contentLengthLong
        var downloadedBytes = 0L
        var lastEmittedBytes = 0L

        connection.inputStream.use { input ->
            FileOutputStream(tempFile).use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    downloadedBytes += read
                    if (downloadedBytes - lastEmittedBytes >= 128 * 1024 ||
                        (totalBytes > 0 && downloadedBytes == totalBytes)
                    ) {
                        lastEmittedBytes = downloadedBytes
                        emit(ApkDownloadState.Downloading(downloadedBytes, totalBytes))
                    }
                }
                output.flush()
            }
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        emit(ApkDownloadState.Completed(targetFile))
    } catch (e: kotlinx.coroutines.CancellationException) {
        runCatching { tempFile.delete() }
        throw e
    } catch (e: Exception) {
        runCatching { tempFile.delete() }
        emit(ApkDownloadState.Failed(e.localizedMessage ?: "Download failed"))
    } finally {
        connection?.disconnect()
    }
}.flowOn(Dispatchers.IO)

fun installDownloadedApk(context: Context, apkFile: File): InstallLaunchResult {
    if (!apkFile.exists()) return InstallLaunchResult.FAILED
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !context.packageManager.canRequestPackageInstalls()
    ) {
        return try {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            InstallLaunchResult.NEEDS_UNKNOWN_SOURCES_PERMISSION
        } catch (_: Exception) {
            InstallLaunchResult.FAILED
        }
    }

    return try {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        InstallLaunchResult.LAUNCHED
    } catch (_: Exception) {
        InstallLaunchResult.FAILED
    }
}

internal fun stripMarkdownReleaseNotes(raw: String): String =
    cleanMarkdownLines(raw).take(7).joinToString("\n").take(400)

internal fun cleanMarkdownLines(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw
        .replace("\r\n", "\n")
        .split("\n")
        .mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            if (trimmed.startsWith("## ") && trimmed.contains("Mistri Bhai", ignoreCase = true)) {
                return@mapNotNull null
            }
            if (trimmed.equals("### What's Changed", ignoreCase = true)) {
                return@mapNotNull null
            }
            if (trimmed.startsWith("```") || trimmed == "---" ||
                trimmed.startsWith("<details") || trimmed.startsWith("</details") ||
                trimmed.startsWith("<summary") || trimmed.startsWith("**Full Changelog**") ||
                trimmed.startsWith("Full Changelog:")
            ) {
                return@mapNotNull null
            }
            val out = trimmed
                .replace(Regex("^#{1,6}\\s+"), "")
                .replace(Regex("^[-*]\\s+"), "• ")
                .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
                .replace(Regex("(?<!\\w)\\*([^\\n*]+)\\*(?!\\w)"), "$1")
                .replace("*", "")
                .replace(Regex("<[^>]+>"), "")
                .trim()
            if (out.isEmpty()) null else out
        }
}

private fun fetchLatestReleaseJson(): JSONObject? =
    fetchReleaseJson(AppLinks.GITHUB_LATEST_RELEASE_API)

private fun fetchReleaseJson(endpointUrl: String): JSONObject? {
    var connection: HttpURLConnection? = null
    return try {
        connection = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "MistriBhai-Android")
        }
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        JSONObject(body)
    } finally {
        connection?.disconnect()
    }
}

private fun extractApkAssetUrl(json: JSONObject): String? {
    var fallbackDebugApkUrl: String? = null
    val assets = json.optJSONArray("assets") ?: return null
    for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val name = asset.optString("name").lowercase()
        val url = asset.optString("browser_download_url")
        if (name.endsWith(".apk") && url.startsWith("https://")) {
            if (name.contains("debug")) {
                if (fallbackDebugApkUrl == null) fallbackDebugApkUrl = url
            } else {
                return url
            }
        }
    }
    return fallbackDebugApkUrl
}

private fun openFollowingRedirects(startUrl: String, maxRedirects: Int): HttpURLConnection {
    var currentUrl = startUrl
    repeat(maxRedirects + 1) {
        if (!currentUrl.startsWith("https://", ignoreCase = true)) {
            throw SecurityException("Blocked non-HTTPS redirect")
        }
        val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "MistriBhai-Android")
        }
        val code = conn.responseCode
        if (code in 300..399) {
            val location = conn.getHeaderField("Location")
            conn.disconnect()
            if (location.isNullOrBlank()) {
                throw IllegalStateException("Redirect missing Location header")
            }
            currentUrl = URL(URL(currentUrl), location).toString()
        } else {
            return conn
        }
    }
    throw IllegalStateException("Too many redirects")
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
