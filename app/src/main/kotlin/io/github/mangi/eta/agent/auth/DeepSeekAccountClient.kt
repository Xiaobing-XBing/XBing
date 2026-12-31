package io.github.mangi.eta.agent.auth

import io.github.mangi.eta.agent.runtime.AgentRunController
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth
import org.json.JSONArray
import org.json.JSONObject

/** Reads DeepSeek account wallet and current-month usage using the signed-in account token. */
internal class DeepSeekAccountClient(
    private val http: OAuthHttpClient = OAuthHttpClient(),
) {
    fun fetch(token: String, controller: AgentRunController): DeepSeekAccountDetails {
        controller.throwIfCancelled()
        val wallet = bestEffort(controller) { fetchWallet(token, controller) }
        val month = YearMonth.now()
        val usage = bestEffort(controller) { fetchUsage(token, month, controller) } ?: DeepSeekUsage()
        return DeepSeekAccountDetails(
            wallet = wallet,
            usageCurrency = usage.currency ?: wallet?.currency ?: "CNY",
            monthlyCost = usage.cost,
            monthlyTokens = usage.tokens,
        )
    }

    private data class DeepSeekUsage(
        val currency: String? = null,
        val cost: String? = null,
        val tokens: Long? = null,
    )

    private fun fetchWallet(token: String, controller: AgentRunController): DeepSeekWalletSummary? {
        val bizData = getBizData(
            "${DeepSeekOAuth.PLATFORM_ORIGIN}/api/v0/users/get_user_summary",
            token,
            controller,
        ) ?: return null
        return parseDeepSeekWallet(bizData)
    }

    private fun fetchUsage(token: String, month: YearMonth, controller: AgentRunController): DeepSeekUsage {
        val base = "${DeepSeekOAuth.PLATFORM_ORIGIN}/api/v0/usage"
        val period = "month=${month.monthValue}&year=${month.year}"
        val costBiz = getBizData("$base/cost?$period", token, controller)
        val amountBiz = getBizData("$base/amount?$period", token, controller)
        val cost = parseDeepSeekUsageCost(costBiz)
        return DeepSeekUsage(
            currency = cost?.currency,
            cost = cost?.amount,
            tokens = parseDeepSeekUsageTokens(amountBiz),
        )
    }

    /**
     * Account endpoints use x-dsh-auth-token; the platform's web usage endpoints may instead
     * expect a Bearer token, so retry with that header when the first request is rejected.
     */
    private fun getBizData(
        url: String,
        token: String,
        controller: AgentRunController,
    ): Any? {
        for (bearer in listOf(false, true)) {
            val headers = DeepSeekOAuth.clientHeaders() + if (bearer) {
                mapOf("Authorization" to "Bearer $token")
            } else {
                mapOf("x-dsh-auth-token" to token)
            }
            val response = try {
                http.get(url, controller, headers)
            } catch (error: ProviderAuthException) {
                controller.throwIfCancelled()
                continue
            }
            controller.throwIfCancelled()
            if (response.status == 401 || response.status == 403) continue
            if (!response.successful) return null
            val root = response.json
            val code = root.optInt("code", -1)
            if (code != 0) {
                if (code == 40002 || code == 40003) continue
                return null
            }
            val data = root.optJSONObject("data") ?: return null
            val bizCode = data.optInt("biz_code", -1)
            if (bizCode != 0) {
                if (bizCode == 40002 || bizCode == 40003) continue
                return null
            }
            return data.opt("biz_data")
        }
        return null
    }

    private fun <T> bestEffort(controller: AgentRunController, block: () -> T?): T? = try {
        block()
    } catch (error: Exception) {
        controller.throwIfCancelled()
        null
    }
}

internal data class DeepSeekUsageCost(
    val currency: String,
    val amount: String,
)

internal fun parseDeepSeekWallet(value: Any?): DeepSeekWalletSummary? {
    val root = value as? JSONObject ?: return null
    val normal = walletBalances(root.optJSONArray("normal_wallets"))
    val bonus = walletBalances(root.optJSONArray("bonus_wallets"))
    val currencies = normal.keys + bonus.keys
    if (currencies.isEmpty()) return null
    val currency = currencies.firstOrNull { it == "CNY" } ?: currencies.first()
    val normalBalance = normal[currency] ?: BigDecimal.ZERO
    val bonusBalance = bonus[currency] ?: BigDecimal.ZERO
    return DeepSeekWalletSummary(
        currency = currency,
        total = moneyString(normalBalance + bonusBalance),
        topUp = normal[currency]?.let(::moneyString),
        bonus = bonus[currency]?.let(::moneyString),
    )
}

internal fun parseDeepSeekUsageCost(value: Any?): DeepSeekUsageCost? {
    val container = primaryUsageContainer(value) ?: return null
    val totalEntries = container.optJSONArray("total")?.takeIf { it.length() > 0 }
    val cost = totalEntries?.let(::usageCostOf)
        ?: usageCostOfDays(container.optJSONArray("days"))
    if (cost == null && totalEntries == null && container.optJSONArray("days") == null) return null
    val currency = container.optString("currency").trim().uppercase().ifBlank { "CNY" }
    return DeepSeekUsageCost(
        currency = currency,
        amount = moneyString(cost ?: BigDecimal.ZERO),
    )
}

internal fun parseDeepSeekUsageTokens(value: Any?): Long? {
    val container = primaryUsageContainer(value) ?: return null
    val totalEntries = container.optJSONArray("total")?.takeIf { it.length() > 0 }
    val tokens = totalEntries?.let(::usageTokensOf)
        ?: usageTokensOfDays(container.optJSONArray("days"))
    return tokens
}

private fun walletBalances(wallets: JSONArray?): Map<String, BigDecimal> {
    if (wallets == null) return emptyMap()
    val result = mutableMapOf<String, BigDecimal>()
    for (index in 0 until wallets.length()) {
        val wallet = wallets.optJSONObject(index) ?: continue
        val currency = wallet.optString("currency").trim().uppercase()
        val balance = wallet.optString("balance").trim().toBigDecimalOrNull() ?: continue
        if (currency.isBlank()) continue
        result[currency] = (result[currency] ?: BigDecimal.ZERO) + balance
    }
    return result
}

private fun primaryUsageContainer(value: Any?): JSONObject? = when (value) {
    is JSONObject -> value
    is JSONArray -> (0 until value.length())
        .mapNotNull { value.optJSONObject(it) }
        .let { containers ->
            containers.firstOrNull { container ->
                (container.optJSONArray("total")?.length() ?: 0) > 0 ||
                    (container.optJSONArray("days")?.length() ?: 0) > 0
            } ?: containers.firstOrNull()
        }

    else -> null
}

private fun usageCostOf(entries: JSONArray?): BigDecimal? {
    if (entries == null) return null
    var total: BigDecimal? = null
    for (index in 0 until entries.length()) {
        val entry = entries.optJSONObject(index) ?: continue
        val usage = entry.optJSONArray("usage") ?: continue
        for (usageIndex in 0 until usage.length()) {
            val item = usage.optJSONObject(usageIndex) ?: continue
            if (item.optString("type").equals("request", ignoreCase = true)) continue
            val amount = decimalValue(item.opt("cost")) ?: decimalValue(item.opt("amount")) ?: continue
            total = (total ?: BigDecimal.ZERO) + amount
        }
    }
    return total
}

private fun usageCostOfDays(days: JSONArray?): BigDecimal? {
    if (days == null) return null
    var total: BigDecimal? = null
    for (index in 0 until days.length()) {
        val day = days.optJSONObject(index) ?: continue
        val cost = usageCostOf(day.optJSONArray("data")) ?: continue
        total = (total ?: BigDecimal.ZERO) + cost
    }
    return total
}

private fun usageTokensOf(entries: JSONArray?): Long? {
    if (entries == null) return null
    var total: Long? = null
    for (index in 0 until entries.length()) {
        val entry = entries.optJSONObject(index) ?: continue
        val usage = entry.optJSONArray("usage") ?: continue
        for (usageIndex in 0 until usage.length()) {
            val item = usage.optJSONObject(usageIndex) ?: continue
            if (item.optString("type").equals("request", ignoreCase = true)) continue
            val amount = decimalValue(item.opt("amount")) ?: continue
            val value = amount.setScale(0, RoundingMode.HALF_UP).toLong()
            total = (total ?: 0L) + value
        }
    }
    return total
}

private fun usageTokensOfDays(days: JSONArray?): Long? {
    if (days == null) return null
    var total: Long? = null
    for (index in 0 until days.length()) {
        val day = days.optJSONObject(index) ?: continue
        val tokens = usageTokensOf(day.optJSONArray("data")) ?: continue
        total = (total ?: 0L) + tokens
    }
    return total
}

private fun decimalValue(value: Any?): BigDecimal? = when (value) {
    is Number -> value.toString().toBigDecimalOrNull()
    is String -> value.trim().toBigDecimalOrNull()
    else -> null
}

private fun moneyString(value: BigDecimal): String =
    value.setScale(2, RoundingMode.HALF_UP).toPlainString()
