package io.github.mangi.eta.ui.app

import io.github.mangi.eta.EtaApp
import io.github.mangi.eta.core.AndroidAgentLogger
import io.github.mangi.eta.core.safeLogType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 设置写入放到应用级作用域，避免用户改完设置立刻离开页面或重启时，
 * 界面组合作用域被销毁而取消尚未完成的 DataStore 写入。
 */
internal fun persistSetting(
    fallbackScope: CoroutineScope,
    block: suspend () -> Unit,
) {
    val targetScope = EtaApp.container?.applicationScope ?: fallbackScope
    // 从调用线程立即开始，保证连续修改按用户操作顺序进入 DataStore 队列。
    targetScope.launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            AndroidAgentLogger.warnThrottled("settings_persist_failed") {
                "Settings persistence failed: type=${failure.safeLogType()}"
            }
        }
    }
}
