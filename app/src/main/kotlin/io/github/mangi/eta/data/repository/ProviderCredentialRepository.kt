package io.github.mangi.eta.data.repository

import android.content.Context
import io.github.mangi.eta.R
import io.github.mangi.eta.agent.auth.DeepSeekOAuth
import io.github.mangi.eta.agent.auth.DeepSeekAccountDetails
import io.github.mangi.eta.agent.auth.EncryptedProviderCredentialStorage
import io.github.mangi.eta.agent.auth.LiveProviderOAuthClient
import io.github.mangi.eta.agent.auth.ProviderAccountSummary
import io.github.mangi.eta.agent.auth.ProviderAuthException
import io.github.mangi.eta.agent.auth.ProviderCredentialSessions
import io.github.mangi.eta.agent.auth.ProviderCredentialBinding
import io.github.mangi.eta.agent.auth.ProviderLoginPrompt
import io.github.mangi.eta.agent.runtime.AgentRunController
import io.github.mangi.eta.core.AppStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 仅由 XBing 主进程初始化和访问；调用方在 I/O 线程执行，不将返回的令牌写入配置。 */
internal object ProviderCredentialRepository {
    @Volatile private var sessions: ProviderCredentialSessions? = null
    private val accountVersionState = MutableStateFlow(0L)

    /** 登录/退出后递增，列表页据此重新读取账号信息。 */
    val accountVersion: StateFlow<Long> = accountVersionState.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (sessions != null) return
        val appContext = context.applicationContext
        sessions = ProviderCredentialSessions(
            EncryptedProviderCredentialStorage(context),
            LiveProviderOAuthClient(
                deepSeekDeviceId = { DeepSeekOAuth.deviceId(appContext) },
            ),
        )
    }

    fun account(providerId: String, authMode: String): ProviderAccountSummary? =
        sessions().account(providerId, authMode)

    fun deepSeekAccountDetails(
        providerId: String,
        authMode: String,
        controller: AgentRunController,
    ): DeepSeekAccountDetails? = sessions().deepSeekAccountDetails(providerId, authMode, controller)

    fun binding(providerId: String, authMode: String): ProviderCredentialBinding = sessions().binding(providerId, authMode)

    fun isCurrent(binding: ProviderCredentialBinding): Boolean = sessions().isCurrent(binding)

    fun login(
        providerId: String,
        authMode: String,
        controller: AgentRunController,
        onPrompt: (ProviderLoginPrompt) -> Unit,
    ): ProviderAccountSummary {
        val summary = sessions().login(providerId, authMode, controller, onPrompt)
        notifyAccountChanged()
        return summary
    }

    fun accessToken(providerId: String, authMode: String, controller: AgentRunController,
        rejectedAccessToken: String? = null): String =
        sessions().accessToken(providerId, authMode, controller, rejectedAccessToken)

    fun disconnect(providerId: String, authMode: String, controller: AgentRunController): Boolean? {
        val result = sessions().disconnect(providerId, authMode, controller)
        notifyAccountChanged()
        return result
    }

    fun forget(providerId: String) {
        sessions().forget(providerId)
        notifyAccountChanged()
    }

    private fun notifyAccountChanged() {
        accountVersionState.update { it + 1 }
    }

    private fun sessions(): ProviderCredentialSessions = sessions
        ?: throw ProviderAuthException(
            "oauth_not_initialized",
            AppStrings.get(
                R.string.repo_err_auth_service_not_ready,
                "登录服务尚未就绪，请重新打开 XBing",
            ),
        )
}
