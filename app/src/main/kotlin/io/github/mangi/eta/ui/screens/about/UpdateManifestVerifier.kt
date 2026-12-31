package io.github.mangi.eta.ui.screens.about

import org.json.JSONObject
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.util.Base64

internal const val UPDATE_MANIFEST_ASSET = "update-manifest.json"
internal const val UPDATE_MANIFEST_SIGNATURE_ASSET = "update-manifest.json.sig"

internal data class UpdateManifest(
    val versionName: String,
    val versionCode: Int,
    val apkFile: String,
    val apkSha256: String,
    val signerSha256: String,
    val releaseNotes: String,
)

/**
 * 解析和校验带分离签名的更新清单。
 *
 * 验签针对下载到的原始字节，解析只在验签通过后进行，避免 JSON 规范化差异。
 * 私钥只在离线发版时使用；这里只接触公钥和公开字段。
 */
internal object UpdateManifestVerifier {
    private const val SCHEMA_VERSION = 1
    private const val MAX_SIGNATURE_BYTES = 16 * 1024
    private const val MAX_SIGNATURE_CHARS = 16 * 1024
    private val SHA256_PATTERN = Regex("^[0-9a-f]{64}$")
    private val VERSION_NAME_PATTERN = Regex("^[0-9A-Za-z][0-9A-Za-z._+-]*$")
    private val APK_FILE_PATTERN = Regex("^[0-9A-Za-z][0-9A-Za-z._+-]*\\.apk$")

    fun signatureAlgorithm(publicKey: PublicKey): String? = when (publicKey.algorithm.uppercase()) {
        "RSA" -> "SHA256withRSA"
        "EC" -> "SHA256withECDSA"
        else -> null
    }

    fun verifySignature(
        manifestBytes: ByteArray,
        signatureBase64: String,
        publicKey: PublicKey,
    ): Boolean {
        val signatureBytes = decodeSignature(signatureBase64) ?: return false
        val algorithm = signatureAlgorithm(publicKey) ?: return false
        return runCatching {
            Signature.getInstance(algorithm).run {
                initVerify(publicKey)
                update(manifestBytes)
                verify(signatureBytes)
            }
        }.getOrDefault(false)
    }

    fun parseManifest(manifestBytes: ByteArray): UpdateManifest {
        val root = try {
            JSONObject(String(manifestBytes, Charsets.UTF_8))
        } catch (failure: Exception) {
            throw IllegalArgumentException("invalid_manifest_json", failure)
        }
        require(strictInt(root, "schemaVersion") == SCHEMA_VERSION) { "unsupported_manifest_schema" }
        val versionName = requireString(root, "versionName")
        require(VERSION_NAME_PATTERN.matches(versionName) && !versionName.startsWith("v", ignoreCase = true)) {
            "invalid_version_name"
        }
        val versionCode = strictInt(root, "versionCode")
        require(versionCode > 0) { "invalid_version_code" }
        val apkFile = requireString(root, "apkFile")
        require(APK_FILE_PATTERN.matches(apkFile) && !apkFile.contains("..")) { "invalid_apk_file" }
        val apkSha256 = normalizeSha256(requireString(root, "apkSha256"))
            ?: throw IllegalArgumentException("invalid_apk_sha256")
        val signerSha256 = normalizeSha256(requireString(root, "signerSha256"))
            ?: throw IllegalArgumentException("invalid_signer_sha256")
        val releaseNotes = requireString(root, "releaseNotes")
        return UpdateManifest(
            versionName = versionName,
            versionCode = versionCode,
            apkFile = apkFile,
            apkSha256 = apkSha256,
            signerSha256 = signerSha256,
            releaseNotes = releaseNotes,
        )
    }

    fun normalizeSha256(value: String): String? =
        value.trim().lowercase().takeIf { SHA256_PATTERN.matches(it) }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun decodeSignature(value: String): ByteArray? {
        val compact = value.filterNot { it.isWhitespace() }
        if (compact.isEmpty() || compact.length > MAX_SIGNATURE_CHARS) return null
        return runCatching { Base64.getDecoder().decode(compact) }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() && it.size <= MAX_SIGNATURE_BYTES }
    }

    private fun requireString(json: JSONObject, name: String): String =
        json.opt(name) as? String ?: throw IllegalArgumentException("${name}_must_be_string")

    private fun strictInt(json: JSONObject, name: String): Int = when (val value = json.opt(name)) {
        is Int -> value
        is Long -> {
            if (value < Int.MIN_VALUE.toLong() || value > Int.MAX_VALUE.toLong()) {
                throw IllegalArgumentException("${name}_out_of_range")
            }
            value.toInt()
        }
        else -> throw IllegalArgumentException("${name}_must_be_integer")
    }
}
