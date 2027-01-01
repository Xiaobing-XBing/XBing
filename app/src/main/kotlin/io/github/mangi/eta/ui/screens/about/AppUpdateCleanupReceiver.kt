package io.github.mangi.eta.ui.screens.about

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlin.concurrent.thread

/** 新的 XBing 版本启动后来收尾，删除刚安装的更新包和校验文件。 */
internal class AppUpdateCleanupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        thread(name = "XBingUpdateCleanup") {
            try {
                AppUpdateFiles.cleanupAfterInstall(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
