package io.github.mangi.eta.ui.screens.about

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

internal data class AppUpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val releaseNotes: String,
    val apkUrl: String,
    val releaseUrl: String,
    val apkSha256: String,
    val signerSha256: String,
)

private data class UpdateReleaseAsset(
    val name: String,
    val url: String,
)

internal object AppUpdateChecker {
    private const val REPO_OWNER = "Xiaobing-XBing"
    private const val REPO_NAME = "XBing"
    const val REPO_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
    const val RELEASES_URL = "$REPO_URL/releases"
    internal const val RELEASE_ASSET_PREFIX = "$REPO_URL/releases/download/"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val MAX_MANIFEST_BYTES = 256 * 1024
    private const val MAX_SIGNATURE_BYTES = 16 * 1024
    private val RELEASE_TAG_PATTERN = Regex("^[vV][0-9A-Za-z][0-9A-Za-z._+-]*$")

    suspend fun checkForUpdate(
        context: Context,
        currentVersionCode: Int,
    ): Result<AppUpdateInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appContext = context.applicationContext
                val signerCertificate = AppUpdateSigning.installedCertificate(appContext)
                val signerSha256 = UpdateManifestVerifier.sha256Hex(signerCertificate.encoded)
                val latest = fetchLatestRelease()
                val tag = latest.optString("tag_name").trim()
                if (!RELEASE_TAG_PATTERN.matches(tag)) throw IOException("Invalid release tag")
                val versionName = tag.substring(1)
                val assets = latest.optJSONArray("assets") ?: JSONArray()

                val manifestAsset = findAsset(assets, UPDATE_MANIFEST_ASSET)
                    ?: throw IOException("Missing update manifest")
                val signatureAsset = findAsset(assets, UPDATE_MANIFEST_SIGNATURE_ASSET)
                    ?: throw IOException("Missing update manifest signature")
                requireOfficialAssetUrl(manifestAsset.url)
                requireOfficialAssetUrl(signatureAsset.url)

                val manifestBytes = fetchAsset(manifestAsset.url, MAX_MANIFEST_BYTES)
                val signatureBase64 = String(
                    fetchAsset(signatureAsset.url, MAX_SIGNATURE_BYTES),
                    Charsets.UTF_8,
                )
                if (!UpdateManifestVerifier.verifySignature(
                        manifestBytes,
                        signatureBase64,
                        signerCertificate.publicKey,
                    )
                ) {
                    throw SecurityException("update_manifest_signature_invalid")
                }
                val manifest = try {
                    UpdateManifestVerifier.parseManifest(manifestBytes)
                } catch (failure: IllegalArgumentException) {
                    throw IOException("Invalid update manifest", failure)
                }
                if (manifest.signerSha256 != signerSha256) {
                    throw SecurityException("update_signer_mismatch")
                }
                if (manifest.versionName != versionName) {
                    throw IOException("Update manifest version mismatch")
                }
                if (manifest.versionCode <= currentVersionCode) {
                    return@runCatching null
                }

                val apkAsset = findAsset(assets, manifest.apkFile)
                    ?: throw IOException("Missing update APK")
                requireOfficialAssetUrl(apkAsset.url)
                AppUpdateInfo(
                    versionName = manifest.versionName,
                    versionCode = manifest.versionCode,
                    releaseNotes = manifest.releaseNotes,
                    apkUrl = apkAsset.url,
                    releaseUrl = "$RELEASES_URL/tag/$tag",
                    apkSha256 = manifest.apkSha256,
                    signerSha256 = manifest.signerSha256,
                )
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

    private fun findAsset(assets: JSONArray, name: String): UpdateReleaseAsset? {
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            if (asset.optString("name") != name) continue
            val url = asset.optString("browser_download_url")
            if (url.isNotBlank()) return UpdateReleaseAsset(name, url)
        }
        return null
    }

    private fun requireOfficialAssetUrl(url: String) {
        if (!url.startsWith(RELEASE_ASSET_PREFIX)) {
            throw IOException("Unexpected update asset URL")
        }
    }

    private fun fetchAsset(url: String, maxBytes: Int): ByteArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "XBing")
        }
        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("GitHub asset HTTP ${connection.responseCode}")
            }
            if (connection.contentLengthLong > maxBytes) {
                throw IOException("GitHub asset too large")
            }
            connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) throw IOException("GitHub asset too large")
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }
}

internal object AppUpdateDownloader {
    fun enqueue(context: Context, info: AppUpdateInfo): Boolean =
        if (info.apkUrl.startsWith(AppUpdateChecker.RELEASE_ASSET_PREFIX)) {
            AppUpdateDownloadService.start(context, info)
        } else {
            false
        }
}
