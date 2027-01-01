package io.github.mangi.eta.ui.screens.about

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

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

internal enum class UpdateCheckFailure {
    NETWORK,
    RELEASE,
    MANIFEST,
    SIGNATURE,
    UNKNOWN,
}

internal class UpdateCheckException(
    val failure: UpdateCheckFailure,
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause)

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
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun checkForUpdate(
        currentVersionCode: Int,
    ): Result<AppUpdateInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val signerCertificate = AppUpdateSigning.releaseCertificate()
                val signerSha256 = AppUpdateSigning.OFFICIAL_SIGNER_SHA256
                val latest = fetchLatestRelease()
                val tag = latest.optString("tag_name").trim()
                if (!RELEASE_TAG_PATTERN.matches(tag)) {
                    throw UpdateCheckException(UpdateCheckFailure.RELEASE, "invalid_release_tag")
                }
                val versionName = tag.substring(1)
                val assets = latest.optJSONArray("assets") ?: JSONArray()

                val manifestAsset = findAsset(assets, UPDATE_MANIFEST_ASSET)
                    ?: throw UpdateCheckException(UpdateCheckFailure.RELEASE, "missing_update_manifest")
                val signatureAsset = findAsset(assets, UPDATE_MANIFEST_SIGNATURE_ASSET)
                    ?: throw UpdateCheckException(
                        UpdateCheckFailure.RELEASE,
                        "missing_update_manifest_signature",
                    )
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
                    throw UpdateCheckException(
                        UpdateCheckFailure.SIGNATURE,
                        "update_manifest_signature_invalid",
                    )
                }
                val manifest = try {
                    UpdateManifestVerifier.parseManifest(manifestBytes)
                } catch (failure: IllegalArgumentException) {
                    throw UpdateCheckException(
                        UpdateCheckFailure.MANIFEST,
                        "invalid_update_manifest",
                        failure,
                    )
                }
                if (manifest.signerSha256 != signerSha256) {
                    throw UpdateCheckException(UpdateCheckFailure.SIGNATURE, "update_signer_mismatch")
                }
                if (manifest.versionName != versionName) {
                    throw UpdateCheckException(UpdateCheckFailure.MANIFEST, "update_version_mismatch")
                }
                if (manifest.versionCode <= currentVersionCode) {
                    return@runCatching null
                }

                val apkAsset = findAsset(assets, manifest.apkFile)
                    ?: throw UpdateCheckException(UpdateCheckFailure.RELEASE, "missing_update_apk")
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
        val request = Request.Builder()
            .url(LATEST_RELEASE_API)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "XBing")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .build()
        return execute(request).use { response ->
            if (!response.isSuccessful) {
                throw UpdateCheckException(
                    UpdateCheckFailure.NETWORK,
                    "GitHub API HTTP ${response.code}",
                )
            }
            val body = response.body?.string()
                ?: throw UpdateCheckException(UpdateCheckFailure.RELEASE, "empty_release_response")
            try {
                JSONObject(body)
            } catch (failure: Exception) {
                throw UpdateCheckException(UpdateCheckFailure.RELEASE, "invalid_release_json", failure)
            }
        }
    }

    private fun execute(request: Request): okhttp3.Response = try {
        httpClient.newCall(request).execute()
    } catch (failure: IOException) {
        throw UpdateCheckException(
            UpdateCheckFailure.NETWORK,
            failure.message ?: "network_error",
            failure,
        )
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
            throw UpdateCheckException(UpdateCheckFailure.RELEASE, "unexpected_asset_url")
        }
    }

    private fun fetchAsset(url: String, maxBytes: Int): ByteArray {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "XBing")
            .build()
        return execute(request).use { response ->
            if (!response.isSuccessful) {
                throw UpdateCheckException(
                    UpdateCheckFailure.NETWORK,
                    "GitHub asset HTTP ${response.code}",
                )
            }
            val body = response.body
                ?: throw UpdateCheckException(UpdateCheckFailure.RELEASE, "empty_asset_body")
            if (body.contentLength() > maxBytes) {
                throw UpdateCheckException(UpdateCheckFailure.RELEASE, "update_asset_too_large")
            }
            val output = ByteArrayOutputStream()
            body.byteStream().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) {
                        throw UpdateCheckException(UpdateCheckFailure.RELEASE, "update_asset_too_large")
                    }
                    output.write(buffer, 0, read)
                }
            }
            output.toByteArray()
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
