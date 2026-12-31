package io.github.mangi.eta.agent.auth

import android.content.Context
import android.os.Build
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/** DeepSeek 官方账号授权的入口、客户端标识和设备标识。 */
internal object DeepSeekOAuth {
    const val PLATFORM_ORIGIN = "https://platform.deepseek.com"
    const val AUTH_INIT_URL = "https://platform.deepseek.com/auth-api/v0/dsh/auth_init"
    const val AUTH_EXCHANGE_URL = "https://platform.deepseek.com/auth-api/v0/dsh/auth_exchange"
    const val AUTH_CANCEL_URL = "https://platform.deepseek.com/auth-api/v0/dsh/auth_cancel"
    const val AUTHORIZE_URL_PREFIX = "https://platform.deepseek.com/dsh/authorize"

    /** 平台按 DSH 客户端身份做版本校验，不能上报 XBing 自己的版本号。 */
    const val CLIENT_VERSION = "0.3.0-rc.5"

    private const val DEVICE_PREFS = "xbing_deepseek_auth"
    private const val DEVICE_ID_KEY = "device_id"

    fun locale(): String = if (Locale.getDefault().language.equals("zh", ignoreCase = true)) "zh_CN" else "en_US"

    fun clientHeaders(): Map<String, String> {
        val timezoneOffsetSeconds = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 1_000
        return mapOf(
            "x-client-platform" to "web",
            "x-client-version" to CLIENT_VERSION,
            "x-client-bundle-id" to "",
            "x-client-locale" to locale(),
            "x-client-timezone-offset" to timezoneOffsetSeconds.toString(),
        )
    }

    /**
     * 平台用设备标识区分登录设备。与官方实现一致，首次登录生成随机 UUID 并持久化，
     * 不再由手机型号推导，避免泄漏设备特征或在不同登录间变化。
     */
    @Synchronized
    fun deviceId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(DEVICE_PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(DEVICE_ID_KEY, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(DEVICE_ID_KEY, created).apply()
        return created
    }

    fun deviceModel(): String = "Android-${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"}"

    fun osVersion(): String = Build.VERSION.RELEASE.orEmpty()
}
