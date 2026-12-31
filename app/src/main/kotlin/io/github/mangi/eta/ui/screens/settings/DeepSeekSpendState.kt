package io.github.mangi.eta.ui.screens.settings

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mangi.eta.agent.auth.DeepSeekAccountDetails
import io.github.mangi.eta.agent.runtime.AgentRunCancelledException
import io.github.mangi.eta.agent.runtime.AgentRunController
import io.github.mangi.eta.data.model.ProviderAuthModes
import io.github.mangi.eta.data.model.ProviderSetting
import io.github.mangi.eta.data.repository.ProviderCredentialRepository
import java.math.BigDecimal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val DEEPSEEK_SPEND_REMINDER_KEY = "agent_deepseek_monthly_reminder_yuan"

internal val DeepSeekSpendReminderOptions = listOf(0, 20, 50, 100, 200)

internal data class DeepSeekSpendState(
    val loading: Boolean = true,
    val hasAccount: Boolean = false,
    val details: DeepSeekAccountDetails? = null,
    val unavailable: Boolean = false,
)

/**
 * 设置页顶部读取当前 DeepSeek 账号的余额和本月花费，返回设置页时自动刷新。
 * 仅读取钱包与用量，不写入任何会话或账号数据。
 */
@Composable
internal fun rememberDeepSeekSpendState(provider: ProviderSetting?): DeepSeekSpendState {
    val active = provider?.takeIf { it.authMode == ProviderAuthModes.DEEPSEEK_ACCOUNT }
    val accountVersion by ProviderCredentialRepository.accountVersion.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeVersion by remember(lifecycleOwner) { mutableStateOf(0) }
    var state by remember(active?.id, active?.authMode) {
        mutableStateOf(DeepSeekSpendState(loading = active != null))
    }

    DisposableEffect(lifecycleOwner) {
        var skipInitialResume = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (skipInitialResume) {
                    skipInitialResume = false
                } else {
                    resumeVersion++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(active?.id, active?.authMode, accountVersion, resumeVersion) {
        val current = active ?: return@LaunchedEffect
        state = state.copy(loading = true, unavailable = false)
        val controller = AgentRunController()
        try {
            val account = withContext(Dispatchers.IO) {
                ProviderCredentialRepository.account(current.id, current.authMode)
            }
            if (account == null || account.needsReauthentication) {
                state = DeepSeekSpendState(loading = false, hasAccount = false)
                return@LaunchedEffect
            }
            val details = withContext(Dispatchers.IO) {
                ProviderCredentialRepository.deepSeekAccountDetails(
                    current.id,
                    current.authMode,
                    controller,
                )
            }
            state = DeepSeekSpendState(
                loading = false,
                hasAccount = true,
                details = details,
                unavailable = details == null,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: AgentRunCancelledException) {
            // 页面离开或登录状态切换时取消，不需要展示错误。
        } catch (_: Exception) {
            state = state.copy(loading = false, hasAccount = true, unavailable = true)
        } finally {
            controller.cancel()
        }
    }

    return if (active == null) DeepSeekSpendState(loading = false) else state
}

internal fun deepSeekSpendReminder(preferences: SharedPreferences?): Int =
    preferences?.getString(DEEPSEEK_SPEND_REMINDER_KEY, null)
        ?.toIntOrNull()
        ?.takeIf { it in DeepSeekSpendReminderOptions }
        ?: 0

internal fun saveDeepSeekSpendReminder(
    preferences: SharedPreferences?,
    value: Int,
): Boolean {
    val target = preferences ?: return false
    if (value !in DeepSeekSpendReminderOptions) return false
    return runCatching {
        target.edit().putString(DEEPSEEK_SPEND_REMINDER_KEY, value.toString()).commit()
    }.getOrDefault(false)
}

internal fun isDeepSeekSpendReminderExceeded(
    details: DeepSeekAccountDetails?,
    reminderYuan: Int,
): Boolean {
    if (reminderYuan <= 0) return false
    val monthlyCost = details?.monthlyCost?.toBigDecimalOrNull() ?: return false
    return monthlyCost >= BigDecimal.valueOf(reminderYuan.toLong())
}
