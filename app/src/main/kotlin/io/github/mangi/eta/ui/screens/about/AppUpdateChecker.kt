package io.github.mangi.eta.ui.screens.about

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import io.github.mangi.eta.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

internal data class AppUpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val releaseUrl: String,
)

internal object AppUpdateChecker {
    private const val REPO_OWNER = "Xiaobing-XBing"
    private const val REPO_NAME = "XBing"
    const val REPO_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
    const val RELEASES_URL = "$REPO_URL/releases"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    suspend fun checkForUpdate(currentVersionName: String): Result<AppUpdateInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val latest = fetchLatestRelease()
                val version = latest.optString("tag_name").trim().removePrefix("v").removePrefix("V")
                if (version.isBlank()) throw IOException("Missing release tag")
                if (!isNewer(version, currentVersionName)) {
                    null
                } else {
                    val assets = latest.optJSONArray("assets") ?: JSONArray()
                    val apkUrl = findApkUrl(assets)
                    AppUpdateInfo(
                        versionName = version,
                        releaseNotes = latest.optString("body").trim(),
                        apkUrl = apkUrl,
                        releaseUrl = latest.optString("html_url"),
                    )
                }
            }
        }

    private fun fetchLatestRelease(): JSONObject {
        val connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "XBing")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }
        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("GitHub API HTTP ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun findApkUrl(assets: JSONArray): String {
        var fallback: String? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            if (!name.endsWith(".apk", ignoreCase = true) || url.isBlank()) continue
            if (name.startsWith("XBing-", ignoreCase = true)) return url
            if (fallback == null) fallback = url
        }
        return fallback.orEmpty()
    }

    private fun isNewer(candidate: String, current: String): Boolean =
        compareVersions(candidate, current) > 0

    private fun compareVersions(left: String, right: String): Int {
        val a = versionParts(left)
        val b = versionParts(right)
        val count = maxOf(a.size, b.size)
        for (index in 0 until count) {
            val av = a.getOrElse(index) { 0 }
            val bv = b.getOrElse(index) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    private fun versionParts(value: String): List<Int> =
        value.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .split('.')
            .mapNotNull { part -> Regex("\\d+").find(part)?.value?.toIntOrNull() }
}

internal object AppUpdateDownloader {
    fun enqueue(context: Context, info: AppUpdateInfo): Boolean {
        if (info.apkUrl.isBlank()) return false
        return try {
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                ?: return false
            val fileName = "XBing-v${info.versionName}.apk"
            val request = DownloadManager.Request(Uri.parse(info.apkUrl))
                .setTitle("XBing ${info.versionName}")
                .setDescription(context.getString(R.string.update_download_description))
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                )
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
            manager.enqueue(request)
            true
        } catch (_: Exception) {
            false
        }
    }
}
