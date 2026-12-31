package io.github.mangi.eta.ui.screens.about

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import java.io.ByteArrayInputStream
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

/**
 * 更新链路的签名证书读取。
 *
 * 以当前已安装 App 的签名证书为信任锚点：清单和新 APK 都必须由同一张证书对应的私钥签名，
 * 不依赖 GitHub 页面内容，也不需要在 App 内保存私钥。
 */
internal object AppUpdateSigning {
    fun installedCertificate(context: Context): X509Certificate {
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
        )
        return certificateOf(packageInfo)
    }

    fun certificateOf(packageInfo: PackageInfo): X509Certificate {
        val signers = packageInfo.signingInfo?.apkContentsSigners
            ?: throw IllegalStateException("missing_apk_signers")
        if (signers.size != 1) {
            throw IllegalStateException("unexpected_apk_signer_count")
        }
        val factory = CertificateFactory.getInstance("X.509")
        return factory.generateCertificate(ByteArrayInputStream(signers.single().toByteArray()))
            as? X509Certificate
            ?: throw IllegalStateException("invalid_apk_signer_certificate")
    }
}
