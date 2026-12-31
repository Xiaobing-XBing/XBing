package io.github.mangi.eta.ui.screens.about

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.util.Base64

class UpdateManifestVerifierTest {
    private val rsaKey = generateKeyPair("RSA", 2048)

    @Test
    fun validManifestVerifiesAndParses() {
        val bytes = manifestJson().toByteArray()
        val signature = sign(bytes, rsaKey.private, "SHA256withRSA")

        assertTrue(UpdateManifestVerifier.verifySignature(bytes, signature, rsaKey.public))

        val manifest = UpdateManifestVerifier.parseManifest(bytes)
        assertEquals("0.0.12", manifest.versionName)
        assertEquals(2_027_010_101, manifest.versionCode)
        assertEquals("XBing-v0.0.12.apk", manifest.apkFile)
        assertEquals("a".repeat(64), manifest.apkSha256)
        assertEquals("b".repeat(64), manifest.signerSha256)
        assertEquals("修复问题", manifest.releaseNotes)
    }

    @Test
    fun modifiedManifestFailsSignature() {
        val bytes = manifestJson().toByteArray()
        val signature = sign(bytes, rsaKey.private, "SHA256withRSA")
        val modified = bytes.decodeToString().replace("0.0.12", "0.0.13").toByteArray()

        assertFalse(UpdateManifestVerifier.verifySignature(modified, signature, rsaKey.public))
    }

    @Test
    fun signatureFromAnotherKeyFails() {
        val bytes = manifestJson().toByteArray()
        val anotherKey = generateKeyPair("RSA", 2048)
        val signature = sign(bytes, anotherKey.private, "SHA256withRSA")

        assertFalse(UpdateManifestVerifier.verifySignature(bytes, signature, rsaKey.public))
    }

    @Test
    fun missingOrMalformedSignatureFails() {
        val bytes = manifestJson().toByteArray()

        assertFalse(UpdateManifestVerifier.verifySignature(bytes, "", rsaKey.public))
        assertFalse(UpdateManifestVerifier.verifySignature(bytes, "not base64", rsaKey.public))
    }

    @Test
    fun ecSignaturesUseTheMatchingAlgorithm() {
        val key = generateKeyPair("EC", 256)
        val bytes = manifestJson().toByteArray()
        val signature = sign(bytes, key.private, "SHA256withECDSA")

        assertTrue(UpdateManifestVerifier.verifySignature(bytes, signature, key.public))
    }

    @Test
    fun wrongFieldTypesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifestVerifier.parseManifest(
                manifestJson(schemaVersion = "1").toByteArray(),
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifestVerifier.parseManifest(
                manifestJson(versionCode = "2027010101").toByteArray(),
            )
        }
    }

    @Test
    fun pathLikeApkNamesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifestVerifier.parseManifest(
                manifestJson(apkFile = "../XBing.apk").toByteArray(),
            )
        }
    }

    @Test
    fun malformedHashesAreRejectedAndUppercaseHashesAreNormalized() {
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifestVerifier.parseManifest(
                manifestJson(apkSha256 = "not-a-sha256").toByteArray(),
            )
        }

        val manifest = UpdateManifestVerifier.parseManifest(
            manifestJson(apkSha256 = "A".repeat(64)).toByteArray(),
        )
        assertEquals("a".repeat(64), manifest.apkSha256)
    }

    private fun manifestJson(
        schemaVersion: Any = 1,
        versionName: String = "0.0.12",
        versionCode: Any = 2_027_010_101,
        apkFile: String = "XBing-v0.0.12.apk",
        apkSha256: String = "a".repeat(64),
        signerSha256: String = "b".repeat(64),
        releaseNotes: String = "修复问题",
    ): String = JSONObject().apply {
        put("schemaVersion", schemaVersion)
        put("versionName", versionName)
        put("versionCode", versionCode)
        put("apkFile", apkFile)
        put("apkSha256", apkSha256)
        put("signerSha256", signerSha256)
        put("releaseNotes", releaseNotes)
    }.toString()

    private fun sign(bytes: ByteArray, privateKey: PrivateKey, algorithm: String): String =
        Signature.getInstance(algorithm).run {
            initSign(privateKey)
            update(bytes)
            Base64.getEncoder().encodeToString(sign())
        }

    private fun generateKeyPair(algorithm: String, size: Int): KeyPair =
        KeyPairGenerator.getInstance(algorithm).apply { initialize(size) }.generateKeyPair()
}
