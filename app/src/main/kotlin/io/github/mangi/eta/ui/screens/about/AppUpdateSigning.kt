package io.github.mangi.eta.ui.screens.about

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import java.io.ByteArrayInputStream
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Base64

/**
 * 更新链路的签名证书读取。
 *
 * 更新链路信任内置的官方发布证书，不依赖 GitHub 页面内容，也不需要在 App 内保存私钥。
 * 当前安装包的证书另用于提示被重新打包的版本。
 */
internal enum class InstallSignatureStatus {
    OFFICIAL,
    MISMATCH,
    UNKNOWN,
}

internal object AppUpdateSigning {
    const val OFFICIAL_SIGNER_SHA256 =
        "6a30eda2a9d2bf19fa3a4efa1d834a79c809323efb34a4fa44192738b5cec8cc"

    private val OFFICIAL_CERTIFICATE_BASE64 =
        "MIIFaDCCA1CgAwIBAgIJANWz7JLHyCHxMA0GCSqGSIb3DQEBDAUAMGExCzAJBgNVBAYTAkNOMRAwDgYDVQQIEwdVbmtub3duMRAw" +
            "DgYDVQQHEwdVbmtub3duMQ4wDAYDVQQKEwVYQmluZzEOMAwGA1UECxMFWEJpbmcxDjAMBgNVBAMTBVhCaW5nMCAXDTI2MTIyNjEy" +
            "MTUwMVoYDzIwNTQwNTEzMTIxNTAxWjBhMQswCQYDVQQGEwJDTjEQMA4GA1UECBMHVW5rbm93bjEQMA4GA1UEBxMHVW5rbm93bjEO" +
            "MAwGA1UEChMFWEJpbmcxDjAMBgNVBAsTBVhCaW5nMQ4wDAYDVQQDEwVYQmluZzCCAiIwDQYJKoZIhvcNAQEBBQADggIPADCCAgoC" +
            "ggIBANuNGw3rZ2UmTUYGYBjnUoRhj+6qpUGmz2u/CSudTB6l7RvP4A4IXzCjqFeA867+Py7Uk03M/7VlFQfFd79odOwcgmHzV3ix" +
            "YyXxNE9/W6aOD+RaP7fr3H3TKm5f0yTMYbDc1IeK21u0XGXNvlf7VjyMtmUJJkfyVimwY8erLeUH1uVWUVfYr1YRhPxlQyOcEOIg" +
            "qfNY0R6/lWRryx0sq465MevXDlcoXkIU4rt2OmVy1Au2WNpFH3m/Nrdpw2U++odLDWZX++O9p2O1QPW+ac8XA4JVK5fxp76IkCQY" +
            "Jw7ip3O/CpvKWNtxrPCR1Z1W6fThOei2r6nYRr+gw037egnHXzKq0ZKC84/8AyjyfwnuEWMChviPC/+mz5aSVRe+wh31BlwwUD/V" +
            "exVCK0MbyetqSetJ583tqCi0jsF0fmmbS7KqLuOZG9H8tzS2tVqX+zGOt8Jbwwe4n1WsZ5DaIJ1IVnYIVagym1b6BnZkakm442VN" +
            "BdvmdY/N5Ev8nt0yWbkwnD9MSMN988bWZeO2zB528npkmtkAodZ1b1cB3jM5do9+6HrJ42kLo7Cn/LPiDecpNeZDap7Jy7gGZ5Nc" +
            "5E71bI+Apa6deCiv9VxssuuPdEU61Yy+2VH7SnW8Mvvj4dHxBVnsNl1sAjXDaJ/zg1hMz25nASQFHQGLpimVnL0xAgMBAAGjITAf" +
            "MB0GA1UdDgQWBBRd1nghh8lbRRALSqQl03y0/cRhdDANBgkqhkiG9w0BAQwFAAOCAgEAQlk0QNemyr5hqWpBmKqeIEZ7RBfKBFZ+" +
            "cVTKFzwxdbFzqzSHwduMwbpLcqslekovSd1IoT5Pb3D/OF1xWmcpejNCF/Qcqcc0qgP4+bWpseiQWByt7GeBtabDkj2wL66bBpYk" +
            "oCx5gEZkiiB2abTN24gTQaIs542WFnSJLmlOrCzhB/z+nOOjHQGEiYQC4KSF3zW5d9S0vuiCXWp40J2FJcTHWewSmFtTfLMUKwcl" +
            "oUGfj7gn1Kcn8W2748hGBhROwUWidkz9pknnwmVD2ZzjVeyCX6GfDHomFpVLK7KmG1ehEUdgPv1d7ykdEX+40yjLlcYCCl08oEp9" +
            "nZDN+KqXBwHO5NJhDWcKE/0cd2ZDJwqGhDl1bjrzQthCxOBG+jDCBOGvNRwere4co/u42u2PY/HNSmwvlGAfhF2tjFieRtjt6Zpa" +
            "aBXKdcB6aIhY+PhYVs7AkDX0L2q4xg6Zklb0rz4V/excwkjREWJyDGVxA1K6fOjsXhhUysoyPzzQRTyrBqJwjYvwvPMTT/giLMEX" +
            "uT99aIhimhazd0lLmB/jnTs7nfgr7CKVfS6jr+MBYanCRhMUbKsRypGhUQxsP7G3jAL3uEFitlt8F5KuuCWYLUIXzmwalby8tus2" +
            "U9ooFNWCDxNBcSgHKPD/ryAtFb3p3AzquYb7JnRylW9jGON7nVM="

    private val officialCertificate: X509Certificate by lazy {
        val certificateBytes = Base64.getDecoder().decode(OFFICIAL_CERTIFICATE_BASE64)
        val factory = CertificateFactory.getInstance("X.509")
        factory.generateCertificate(ByteArrayInputStream(certificateBytes)) as? X509Certificate
            ?: error("invalid_official_certificate")
    }

    fun releaseCertificate(): X509Certificate = officialCertificate

    @Suppress("DEPRECATION")
    fun signingInfoFlags(): PackageManager.PackageInfoFlags =
        PackageManager.PackageInfoFlags.of(
            (PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES).toLong(),
        )

    fun installedCertificate(context: Context): X509Certificate {
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            signingInfoFlags(),
        )
        return certificateOf(packageInfo)
    }

    @Suppress("DEPRECATION")
    fun certificateOf(packageInfo: PackageInfo): X509Certificate {
        // 某些系统在只请求 GET_SIGNING_CERTIFICATES 时会返回空的签名信息；
        // 同时请求旧字段，并在新字段为空时回退。
        val signers = packageInfo.signingInfo?.apkContentsSigners
            ?: packageInfo.signatures
            ?: throw IllegalStateException("missing_apk_signers")
        if (signers.size != 1) {
            throw IllegalStateException("unexpected_apk_signer_count")
        }
        val factory = CertificateFactory.getInstance("X.509")
        return factory.generateCertificate(ByteArrayInputStream(signers.single().toByteArray()))
            as? X509Certificate
            ?: throw IllegalStateException("invalid_apk_signer_certificate")
    }

    fun installStatus(context: Context): InstallSignatureStatus {
        val actual = runCatching {
            UpdateManifestVerifier.sha256Hex(installedCertificate(context).encoded)
        }.getOrNull() ?: return InstallSignatureStatus.UNKNOWN
        return if (actual == OFFICIAL_SIGNER_SHA256) {
            InstallSignatureStatus.OFFICIAL
        } else {
            InstallSignatureStatus.MISMATCH
        }
    }
}
