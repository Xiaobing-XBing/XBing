package io.github.mangi.eta.ui.screens.providers

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mangi.eta.R
import io.github.mangi.eta.agent.auth.DeepSeekAccountDetails
import io.github.mangi.eta.data.model.ProviderAuthModes
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ProviderAccountControls(
    state: ProviderLoginState,
    authMode: String,
    enabled: Boolean,
    browserError: String?,
    onOpenBrowser: () -> Unit,
    onManageUsage: () -> Unit,
    onRecharge: () -> Unit,
    onLogin: () -> Unit,
    onDisconnect: () -> Unit,
    onCancel: () -> Unit,
) {
    val prompt = state.prompt
    val account = state.account
    val loggedIn = account != null && !account.needsReauthentication
    val needsLogin = !loggedIn || !account.planEnabled
    val brand = when (authMode) {
        ProviderAuthModes.XAI_GROK -> "Grok"
        ProviderAuthModes.DEEPSEEK_ACCOUNT -> "DeepSeek"
        else -> "Codex"
    }
    val title = account?.email ?: account?.displayName ?: stringResource(R.string.provider_i18n_account_title, brand)
    val summary = browserError ?: state.message ?: when (state.phase) {
        ProviderLoginPhase.Loading -> stringResource(R.string.provider_i18n_login_loading)
        ProviderLoginPhase.Saving -> stringResource(R.string.provider_i18n_login_saving)
        ProviderLoginPhase.Disconnecting -> stringResource(R.string.provider_i18n_login_disconnecting)
        ProviderLoginPhase.Authorizing -> stringResource(
            if (prompt == null) R.string.provider_i18n_login_preparing else R.string.provider_i18n_login_browser_prompt,
        )
        ProviderLoginPhase.SyncingModels -> stringResource(R.string.provider_i18n_login_syncing_models)
        ProviderLoginPhase.Idle -> when {
            account == null -> stringResource(
                when (authMode) {
                    ProviderAuthModes.OPENAI_CHATGPT -> R.string.provider_i18n_login_chatgpt_hint
                    ProviderAuthModes.XAI_GROK -> R.string.provider_i18n_login_grok_hint
                    ProviderAuthModes.DEEPSEEK_ACCOUNT -> R.string.provider_i18n_login_deepseek_hint
                    else -> R.string.provider_i18n_login_chatgpt_hint
                },
            )
            account.needsReauthentication -> stringResource(R.string.provider_i18n_login_reauth)
            !account.planEnabled -> stringResource(R.string.provider_i18n_login_plan_disabled)
            authMode == ProviderAuthModes.OPENAI_CHATGPT -> stringResource(R.string.provider_i18n_logged_in_codex)
            authMode == ProviderAuthModes.XAI_GROK -> stringResource(R.string.provider_i18n_logged_in_grok)
            ProviderAuthModes.DEEPSEEK_ACCOUNT == authMode -> stringResource(R.string.provider_i18n_logged_in_deepseek)
            else -> stringResource(R.string.provider_i18n_logged_in_grok)
        }
    }
    val openBrowserText = stringResource(R.string.provider_i18n_open_browser)
    val cancelText = stringResource(R.string.action_cancel)
    val loginActionText = if (loggedIn) {
        stringResource(R.string.provider_i18n_reauthorize)
    } else {
        stringResource(R.string.provider_i18n_sign_in_with, brand)
    }
    val manageUsageText = stringResource(R.string.provider_i18n_manage_usage)
    val viewUsageText = stringResource(R.string.provider_i18n_view_usage)
    val signOutText = stringResource(R.string.provider_i18n_sign_out)

    BasicComponent(title = title, summary = summary)
    AnimatedVisibility(
        visible = authMode == ProviderAuthModes.DEEPSEEK_ACCOUNT && loggedIn,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        ) {
            DeepSeekAccountOverview(
                details = state.deepSeekDetails,
                loading = state.phase == ProviderLoginPhase.Loading ||
                    state.phase == ProviderLoginPhase.SyncingModels,
                enabled = enabled,
                onRecharge = onRecharge,
            )
        }
    }
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
        prompt?.userCode?.let { userCode ->
            SelectionContainer {
                Text(
                    text = userCode,
                    style = MiuixTheme.textStyles.headline1,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.isBusy) {
                if (prompt != null) {
                    TextButton(text = openBrowserText, onClick = onOpenBrowser, modifier = Modifier.weight(1f))
                }
                if (state.phase in setOf(ProviderLoginPhase.Saving, ProviderLoginPhase.Authorizing, ProviderLoginPhase.SyncingModels)) {
                    TextButton(text = cancelText, onClick = onCancel, modifier = Modifier.weight(1f))
                }
            } else {
                if (needsLogin) {
                    TextButton(
                        text = loginActionText,
                        enabled = enabled,
                        onClick = onLogin,
                        modifier = Modifier.weight(1f),
                    )
                } else if (authMode == ProviderAuthModes.OPENAI_CHATGPT ||
                    authMode == ProviderAuthModes.DEEPSEEK_ACCOUNT
                ) {
                    TextButton(
                        text = if (authMode == ProviderAuthModes.DEEPSEEK_ACCOUNT) viewUsageText else manageUsageText,
                        enabled = enabled,
                        onClick = onManageUsage,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (loggedIn) {
                    TextButton(text = signOutText, enabled = enabled, onClick = onDisconnect, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DeepSeekAccountOverview(
    details: DeepSeekAccountDetails?,
    loading: Boolean,
    enabled: Boolean,
    onRecharge: () -> Unit,
) {
    val wallet = details?.wallet
    val walletCurrency = wallet?.currency ?: "CNY"
    val usageCurrency = details?.usageCurrency ?: walletCurrency
    val walletValue = wallet?.let { formatMoney(it.currency, it.total) } ?: "—"
    val usageValue = details?.monthlyCost?.let { formatMoney(usageCurrency, it) } ?: "—"
    val usageCaption = details?.monthlyTokens?.let {
        stringResource(R.string.provider_i18n_deepseek_tokens, formatTokens(it))
    }
    val noData = details == null ||
        (wallet == null && details.monthlyCost == null && details.monthlyTokens == null)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DeepSeekMetricTile(
            label = stringResource(R.string.provider_i18n_deepseek_wallet),
            value = walletValue,
            caption = null,
            modifier = Modifier.weight(1f),
        )
        DeepSeekMetricTile(
            label = stringResource(R.string.provider_i18n_deepseek_usage),
            value = usageValue,
            caption = usageCaption,
            modifier = Modifier.weight(1f),
        )
    }
    if (noData) {
        Text(
            text = stringResource(
                if (loading) {
                    R.string.provider_i18n_deepseek_details_loading
                } else {
                    R.string.provider_i18n_deepseek_details_unavailable
                },
            ),
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.End,
    ) {
        TextButton(
            text = stringResource(R.string.provider_i18n_recharge),
            enabled = enabled,
            onClick = onRecharge,
            minHeight = 36.dp,
        )
    }
}

@Composable
private fun DeepSeekMetricTile(
    label: String,
    value: String,
    caption: String?,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceContainerHigh.copy(alpha = 0.78f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = colors.onSurfaceVariantSummary,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MiuixTheme.textStyles.title4.copy(fontSize = 18.sp, lineHeight = 22.sp),
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!caption.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = caption,
                style = MiuixTheme.textStyles.footnote2,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

internal fun formatMoney(currency: String, value: String): String {
    val amount = runCatching {
        BigDecimal(value).setScale(2, RoundingMode.HALF_UP)
    }.getOrNull() ?: return "—"
    val code = currency.trim().uppercase(Locale.ROOT)
    val prefix = when {
        code == "CNY" -> "¥"
        code == "USD" -> "\$"
        code.isBlank() -> ""
        else -> "$code "
    }
    return prefix + amount.toPlainString()
}

private fun formatTokens(value: Long): String = when {
    value >= 1_000_000_000L -> String.format(Locale.US, "%.2fB", value / 1_000_000_000.0)
    value >= 1_000_000L -> String.format(Locale.US, "%.2fM", value / 1_000_000.0)
    value >= 1_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0)
    else -> value.toString()
}

internal fun openProviderAccountLink(context: Context, url: String): String? = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    null
} catch (_: ActivityNotFoundException) {
    context.getString(R.string.provider_i18n_no_browser)
} catch (_: SecurityException) {
    context.getString(R.string.provider_i18n_cannot_open_browser)
}
