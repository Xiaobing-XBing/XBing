package io.github.mangi.eta.ui.screens.about

import android.content.Context
import android.os.Environment
import io.github.mangi.eta.BuildConfig
import java.io.File

/**
 * 软件内更新文件的位置、安装后的清理，以及对历史更新残留的保守清理。
 *
 * 只有带同名 `SHA256SUMS-<版本>.txt` 的 APK 才会在启动时被当作应用生成的更新包清理；
 * 用户自己复制进来的 APK 不会被误删。本次下载的文件还会单独记录路径，安装完成后精确删除。
 */
internal object AppUpdateFiles {
    private const val PREFS_NAME = "xbing_update_files"
    private const val KEY_APK_PATH = "pending_apk_path"
    private const val KEY_CHECKSUM_PATH = "pending_checksum_path"
    private const val KEY_VERSION_CODE = "pending_version_code"
    private const val UPDATE_DIRECTORY = "小丙的文件/XBing"
    private const val STALE_PART_AGE_MS = 10 * 60 * 1000L

    private val APK_NAME = Regex("^XBing-v([0-9A-Za-z._+-]+)\\.apk$")
    private val PART_NAME = Regex("^XBing-v([0-9A-Za-z._+-]+)\\.apk\\.part$")
    private val CHECKSUM_NAME = Regex("^SHA256SUMS-([0-9A-Za-z._+-]+)\\.txt$")

    fun updateDirectory(): File = File(Environment.getExternalStorageDirectory(), UPDATE_DIRECTORY)

    fun recordPendingInstall(context: Context, apk: File, checksum: File, versionCode: Int) {
        prefs(context.applicationContext).edit()
            .putString(KEY_APK_PATH, apk.absolutePath)
            .putString(KEY_CHECKSUM_PATH, checksum.absolutePath)
            .putInt(KEY_VERSION_CODE, versionCode)
            .commit()
    }

    /** 新版本启动后执行：精确删除本次更新的文件，并顺手清理旧的下载残留。 */
    fun cleanupAfterInstall(context: Context) {
        val appContext = context.applicationContext
        val directory = updateDirectory()
        val prefs = prefs(appContext)
        val pendingVersionCode = prefs.getInt(KEY_VERSION_CODE, 0)
        if (pendingVersionCode in 1..BuildConfig.VERSION_CODE) {
            deleteTrackedFile(prefs.getString(KEY_APK_PATH, null), directory)
            deleteTrackedFile(prefs.getString(KEY_CHECKSUM_PATH, null), directory)
            prefs.edit().clear().commit()
        }
        cleanupStale(appContext)
        AppUpdateDownloadService.cancelNotification(appContext)
    }

    /**
     * 清理应用生成的旧更新包、对应校验文件和超时未完成的临时文件。
     * 在后台线程调用，避免在启动或广播回调里做文件扫描。
     */
    fun cleanupStale(context: Context) {
        val appContext = context.applicationContext
        val directory = updateDirectory()
        val prefs = prefs(appContext)
        val pendingVersionCode = prefs.getInt(KEY_VERSION_CODE, 0)
        if (pendingVersionCode in 1..BuildConfig.VERSION_CODE) {
            deleteTrackedFile(prefs.getString(KEY_APK_PATH, null), directory)
            deleteTrackedFile(prefs.getString(KEY_CHECKSUM_PATH, null), directory)
            prefs.edit().clear().commit()
        }
        if (!directory.isDirectory) return
        val files = directory.listFiles() ?: return
        val now = System.currentTimeMillis()
        for (file in files) {
            if (!file.isFile) continue
            when {
                PART_NAME.matches(file.name) -> {
                    if (now - file.lastModified() >= STALE_PART_AGE_MS) {
                        runCatching { file.delete() }
                    }
                }

                APK_NAME.matches(file.name) -> {
                    val version = APK_NAME.find(file.name)?.groupValues?.getOrNull(1) ?: continue
                    val checksum = File(directory, "SHA256SUMS-$version.txt")
                    val versionCode = runCatching {
                        appContext.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
                            ?.longVersionCode
                    }.getOrNull() ?: continue
                    if (checksum.isFile && versionCode <= BuildConfig.VERSION_CODE.toLong()) {
                        runCatching { file.delete() }
                        runCatching { checksum.delete() }
                    }
                }

                CHECKSUM_NAME.matches(file.name) -> {
                    val version = CHECKSUM_NAME.find(file.name)?.groupValues?.getOrNull(1)
                        ?: continue
                    if (!File(directory, "XBing-v$version.apk").isFile) {
                        runCatching { file.delete() }
                    }
                }
            }
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun deleteTrackedFile(path: String?, directory: File) {
        val file = path?.let(::File) ?: return
        val parent = runCatching { file.canonicalFile.parentFile }.getOrNull() ?: return
        val updateDirectory = runCatching { directory.canonicalFile }.getOrNull() ?: return
        if (parent == updateDirectory) {
            runCatching { file.delete() }
        }
    }
}
