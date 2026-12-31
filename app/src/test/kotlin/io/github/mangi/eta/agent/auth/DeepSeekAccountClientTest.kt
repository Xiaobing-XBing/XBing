package io.github.mangi.eta.agent.auth

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class DeepSeekAccountClientTest {
    @Test
    fun walletCombinesRechargeAndBonusInPreferredCurrency() {
        val wallet = parseDeepSeekWallet(
            JSONObject(
                """
                {
                  "normal_wallets":[{"currency":"CNY","balance":"10.00"},{"currency":"USD","balance":"2.00"}],
                  "bonus_wallets":[{"currency":"CNY","balance":"5.00"}]
                }
                """.trimIndent(),
            ),
        )

        assertEquals("CNY", wallet?.currency)
        assertEquals("15.00", wallet?.total)
        assertEquals("10.00", wallet?.topUp)
        assertEquals("5.00", wallet?.bonus)
    }

    @Test
    fun monthlyCostSkipsRequestCounters() {
        val cost = parseDeepSeekUsageCost(
            JSONObject(
                """
                {
                  "currency":"CNY",
                  "total":[{"model":"deepseek-chat","usage":[
                    {"type":"cacheHit","amount":"1.20"},
                    {"type":"cacheMiss","amount":"0.80"},
                    {"type":"request","amount":"12"}
                  ]}],
                  "days":[]
                }
                """.trimIndent(),
            ),
        )

        assertEquals("CNY", cost?.currency)
        assertEquals("2.00", cost?.amount)
    }

    @Test
    fun monthlyTokensSumDailyDataWhenTotalIsAbsent() {
        val tokens = parseDeepSeekUsageTokens(
            JSONObject(
                """
                {
                  "days":[{"date":"2026-12-27","data":[{"usage":[
                    {"type":"cacheHit","amount":1000},
                    {"type":"cacheMiss","amount":"2000"},
                    {"type":"output","amount":500},
                    {"type":"request","amount":7}
                  ]}]}]
                }
                """.trimIndent(),
            ),
        )

        assertEquals(3500L, tokens)
    }

    @Test
    fun listShapedCostPayloadUsesTheFirstUsableContainer() {
        val cost = parseDeepSeekUsageCost(
            JSONArray(
                """
                [
                  {"currency":"USD","total":[{"usage":[{"type":"output","amount":"1.25"}]}]},
                  {"currency":"CNY","total":[{"usage":[{"type":"output","amount":"9.00"}]}]}
                ]
                """.trimIndent(),
            ),
        )

        assertEquals("USD", cost?.currency)
        assertEquals("1.25", cost?.amount)
    }
}
