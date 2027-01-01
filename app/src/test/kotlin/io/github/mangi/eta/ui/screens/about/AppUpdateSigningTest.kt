package io.github.mangi.eta.ui.screens.about

import org.junit.Assert.assertEquals
import org.junit.Test

class AppUpdateSigningTest {
    @Test
    fun embeddedReleaseCertificateMatchesPinnedFingerprint() {
        val certificate = AppUpdateSigning.releaseCertificate()
        assertEquals(
            AppUpdateSigning.OFFICIAL_SIGNER_SHA256,
            UpdateManifestVerifier.sha256Hex(certificate.encoded),
        )
    }
}
