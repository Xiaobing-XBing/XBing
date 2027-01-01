package io.github.mangi.eta.ui.screens.about

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Environment
import android.os.IBinder
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import io.github.mangi.eta.BuildConfig
import io.github.mangi.eta.R
import io.github.mangi.eta.ui.MainActivity
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * 应用内更新下载。
 *
 * DownloadManager 在 Android 10+ 不能写入“小丙的文件/XBing”这类自定义公共目录，
 * 因此用前台 dataSync 服务直接把 APK 写入指定目录，完成后自动拉起安装界面并保留通知入口。
 *
 * 安装前必须同时通过清单哈希、官方签名证书、包名和版本校验；任何一项失败都不会暴露安装入口。
 */
internal class AppUpdateDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    @Volatile
    private var activeCall: Call? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val url = intent?.getStringExtra(EXTRA_URL).orEmpty()
        val version = intent?.getStringExtra(EXTRA_VERSION).orEmpty()
        val versionCode = intent?.getIntExtra(EXTRA_VERSION_CODE, 0) ?: 0
        val apkSha256 = UpdateManifestVerifier.normalizeSha256(
            intent?.getStringExtra(EXTRA_APK_SHA256).orEmpty(),
        )
        val signerSha256 = UpdateManifestVerifier.normalizeSha256(
            intent?.getStringExtra(EXTRA_SIGNER_SHA256).orEmpty(),
        )
        if (url.isBlank() ||
            !AppUpdateChecker.isOfficialUpdateAssetUrl(url) ||
            version.isBlank() ||
            versionCode <= 0 ||
            apkSha256 == null ||
            signerSha256 == null
        ) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (job?.isActive == true) {
            return START_NOT_STICKY
        }
        if (!enterForeground(version)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val expected = ExpectedUpdate(
            versionName = version,
            versionCode = versionCode,
            apkSha256 = apkSha256,
            signerSha256 = signerSha256,
        )
        job = scope.launch {
            try {
                val file = download(url, expected, safeVersion(version))
                val checksum = File(
                    updateDirectory(),
                    "SHA256SUMS-${safeVersion(version)}.txt",
                )
                AppUpdateFiles.recordPendingInstall(
                    applicationContext,
                    file,
                    checksum,
                    expected.versionCode,
                )
                val installPending = installPendingIntent(file)
                autoOpenInstaller(file)
                stopForeground(STOP_FOREGROUND_REMOVE)
                completeNotification(version, installPending)
                stopSelf(startId)
            } catch (cancelled: CancellationException) {
                cleanupPart(version)
                stopForeground(STOP_FOREGROUND_REMOVE)
                throw cancelled
            } catch (failure: Exception) {
                if (!isActive) {
                    cleanupPart(version)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    throw CancellationException()
                }
                stopForeground(STOP_FOREGROUND_REMOVE)
                failureNotification(failure)
                stopSelf(startId)
            } finally {
                activeCall = null
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        activeCall?.cancel()
        job?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun enterForeground(version: String): Boolean = try {
        startForeground(
            NOTIFICATION_ID,
            progressNotification(version, null),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        true
    } catch (_: RuntimeException) {
        false
    }

    private suspend fun download(
        url: String,
        expected: ExpectedUpdate,
        safeVersion: String,
    ): File {
        if (!Environment.isExternalStorageManager()) {
            throw IOException("all_files_access_required")
        }
        if (expected.versionCode <= BuildConfig.VERSION_CODE) {
            throw UpdateVerificationException("update_not_newer")
        }

        val directory = updateDirectory()
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("update_directory_unavailable")
        }
        val target = File(directory, "XBing-v$safeVersion.apk")
        val part = File(directory, "${target.name}.part")
        part.delete()

        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "XBing")
            .header("Accept", "application/octet-stream")
            .build()
        val call = client.newCall(request)
        activeCall = call
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body ?: throw IOException("empty_response_body")
                val total = body.contentLength()
                var downloaded = 0L
                var lastUpdate = 0L
                body.byteStream().use { input ->
                    FileOutputStream(part).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastUpdate >= PROGRESS_UPDATE_MS) {
                                lastUpdate = now
                                val percent = if (total > 0L) {
                                    ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                } else {
                                    null
                                }
                                postProgress(progressNotification(expected.versionName, percent))
                            }
                        }
                        output.flush()
                    }
                }
                if (total > 0L && downloaded != total) {
                    throw IOException("incomplete_download")
                }
            }
        } finally {
            activeCall = null
            call.cancel()
        }

        val actual = sha256(part)
        if (actual != expected.apkSha256) {
            part.delete()
            throw UpdateVerificationException("apk_hash_mismatch")
        }
        val verified = runCatching { verifyDownloadedApk(part, expected) }.getOrDefault(false)
        if (!verified) {
            part.delete()
            throw UpdateVerificationException("apk_identity_mismatch")
        }
        currentCoroutineContext().ensureActive()
        if (target.exists() && !target.delete()) {
            part.delete()
            throw IOException("previous_update_unavailable")
        }
        if (!part.renameTo(target)) {
            part.delete()
            throw IOException("update_rename_failed")
        }
        runCatching {
            File(directory, "SHA256SUMS-$safeVersion.txt")
                .writeText("$actual  ${target.name}\n")
        }
        return target
    }

    private fun verifyDownloadedApk(file: File, expected: ExpectedUpdate): Boolean {
        val packageInfo = packageManager.getPackageArchiveInfo(
            file.absolutePath,
            AppUpdateSigning.signingInfoFlags(),
        ) ?: return false
        if (packageInfo.packageName != BuildConfig.APPLICATION_ID) return false
        if (packageInfo.versionName != expected.versionName) return false
        if (packageInfo.longVersionCode != expected.versionCode.toLong()) return false
        val apkCertificate = AppUpdateSigning.certificateOf(packageInfo)
        val releaseCertificate = AppUpdateSigning.releaseCertificate()
        val apkFingerprint = UpdateManifestVerifier.sha256Hex(apkCertificate.encoded)
        val officialFingerprint = AppUpdateSigning.OFFICIAL_SIGNER_SHA256
        return expected.signerSha256 == officialFingerprint &&
            apkFingerprint == officialFingerprint &&
            apkCertificate.encoded.contentEquals(releaseCertificate.encoded)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun cleanupPart(version: String) {
        val safeVersion = safeVersion(version)
        File(updateDirectory(), "XBing-v$safeVersion.apk.part").delete()
    }

    private fun completeNotification(
        version: String,
        installPending: PendingIntent?,
    ) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val title = getString(R.string.update_download_complete_title, version)
        val text = getString(R.string.update_download_complete_text)
        val content = installPending ?: openAppPending()
        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_xb)
            .setColor(BRAND_COLOR)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(content)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
        if (installPending != null) {
            builder.addAction(
                Notification.Action.Builder(
                    null,
                    getString(R.string.update_download_install_action),
                    installPending,
                ).build(),
            )
        }
        runCatching { manager.notify(NOTIFICATION_ID, builder.build()) }
    }

    private fun failureNotification(failure: Exception) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val text = when {
            failure.message == "all_files_access_required" ->
                getString(R.string.update_download_all_files_required)
            failure is UpdateVerificationException ->
                getString(R.string.update_download_verify_failed)
            else -> getString(R.string.update_download_failed_text)
        }
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_xb)
            .setColor(BRAND_COLOR)
            .setContentTitle(getString(R.string.update_download_failed_title))
            .setContentText(text)
            .setContentIntent(openAppPending())
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    private fun postProgress(notification: Notification) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    private fun progressNotification(version: String, percent: Int?): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_xb)
            .setColor(BRAND_COLOR)
            .setContentTitle("XBing $version")
            .setContentText(getString(R.string.update_download_description))
            .setContentIntent(openAppPending())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, percent ?: 0, percent == null)
            .build()

    private fun openAppPending(): PendingIntent = PendingIntent.getActivity(
        this,
        OPEN_REQUEST_CODE,
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun installPendingIntent(file: File): PendingIntent? {
        val intent = installIntent(file) ?: return null
        return runCatching {
            PendingIntent.getActivity(
                this,
                INSTALL_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }.getOrNull()
    }

    private fun installIntent(file: File): Intent? = runCatching {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }.getOrNull()

    /**
     * 下载和校验完成后直接拉起系统安装界面。Android 仍会请用户确认一次安装；
     * 如果后台启动 Activity 被系统限制，完成通知里的“安装”入口仍然可用。
     */
    private fun autoOpenInstaller(file: File) {
        if (!packageManager.canRequestPackageInstalls()) return
        val intent = installIntent(file) ?: return
        runCatching { startActivity(intent) }
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.update_download_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
    }

    private data class ExpectedUpdate(
        val versionName: String,
        val versionCode: Int,
        val apkSha256: String,
        val signerSha256: String,
    )

    private class UpdateVerificationException(message: String) : IOException(message)

    companion object {
        private const val CHANNEL_ID = "xbing_update_download"
        private const val NOTIFICATION_ID = 22_101
        private const val OPEN_REQUEST_CODE = 22_102
        private const val INSTALL_REQUEST_CODE = 22_103
        private const val PROGRESS_UPDATE_MS = 400L
        private const val BRAND_COLOR = 0xFF4285F4.toInt()
        private const val EXTRA_URL = "update_url"
        private const val EXTRA_VERSION = "update_version"
        private const val EXTRA_VERSION_CODE = "update_version_code"
        private const val EXTRA_APK_SHA256 = "update_apk_sha256"
        private const val EXTRA_SIGNER_SHA256 = "update_signer_sha256"

        fun start(context: Context, info: AppUpdateInfo): Boolean {
            if (info.apkUrl.isBlank()) return false
            return try {
                val intent = Intent(context, AppUpdateDownloadService::class.java).apply {
                    putExtra(EXTRA_URL, info.apkUrl)
                    putExtra(EXTRA_VERSION, info.versionName)
                    putExtra(EXTRA_VERSION_CODE, info.versionCode)
                    putExtra(EXTRA_APK_SHA256, info.apkSha256)
                    putExtra(EXTRA_SIGNER_SHA256, info.signerSha256)
                }
                ContextCompat.startForegroundService(context.applicationContext, intent)
                true
            } catch (_: RuntimeException) {
                false
            }
        }

        internal fun updateDirectory(): File =
            AppUpdateFiles.updateDirectory()

        fun cancelNotification(context: Context) {
            context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }

        private fun safeVersion(version: String): String =
            version.trim()
                .replace(Regex("[^0-9A-Za-z._-]"), "_")
                .ifBlank { "unknown" }
    }
}
