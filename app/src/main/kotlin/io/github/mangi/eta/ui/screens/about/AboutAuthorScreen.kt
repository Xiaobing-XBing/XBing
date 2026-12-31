package io.github.mangi.eta.ui.screens.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mangi.eta.BuildConfig
import io.github.mangi.eta.R
import io.github.mangi.eta.ui.components.ScaffoldPage
import io.github.mangi.eta.ui.components.rememberSymbolPainter
import io.github.mangi.eta.ui.components.xbingCardFrame
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.NewMessage
import top.yukonga.miuix.kmp.icon.symbol.PrivacySecurity
import top.yukonga.miuix.kmp.icon.symbol.ShortVideo
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.launch

/** 快手、QQ 频道和 GitHub 仓库只作为点击跳转，不在页面上展示地址。 */
private const val AUTHOR_HOME_URL =
    "https://v.m.chenzhongtech.com/fw/user/Xiaobing--520?cc=share_qqms&followRefer=151&shareMethod=CARD&kpn=KUAISHOU&subBiz=PROFILE&shareId=19220743245467&shareToken=X-92qAaDp6zQ6BL7&shareResourceType=PROFILE_SELF&shareMode=APP&efid=3xhf97jba8mfb5q&originShareId=19220743245467&appType=21&shareObjectId=4715626181&shareUrlOpened=0&timestamp=1798340803522&qq_aio_chat_type=2"
private const val UPDATE_CHANNEL_URL = "https://pd.qq.com/s/7qc6h9nfvm?b=9"

private val HomeAccent = Color(0xFFFF6B95)
private val ChannelAccent = Color(0xFF7C6CFF)
private val VersionAccent = Color(0xFF2F7DF6)
private val LicenseAccent = Color(0xFF21B58A)

@Composable
internal fun AboutAuthorScreen(
    onBack: () -> Unit,
    onOpenLicense: () -> Unit,
    onOpenUpdateLog: () -> Unit,
) {
    val context = LocalContext.current
    val version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    ScaffoldPage(
        title = stringResource(R.string.ui_about_author_title),
        onBack = onBack,
    ) {
        item(key = "author_intro") {
            AboutIntroCard()
        }
        item(key = "author_links") {
            AboutGlassCard {
                AboutArrowRow(
                    symbol = MiuixIcons.Symbol.NewMessage,
                    tint = ChannelAccent,
                    title = stringResource(R.string.about_update_channel_title),
                    summary = stringResource(R.string.about_update_channel_summary),
                    onClick = { openLink(context, UPDATE_CHANNEL_URL) },
                )
                AboutArrowRow(
                    symbol = MiuixIcons.Symbol.Document,
                    tint = VersionAccent,
                    title = stringResource(R.string.about_source_repo_title),
                    summary = stringResource(R.string.about_source_repo_summary),
                    onClick = { openLink(context, AppUpdateChecker.REPO_URL) },
                )
                AboutArrowRow(
                    symbol = MiuixIcons.Symbol.ShortVideo,
                    tint = HomeAccent,
                    title = stringResource(R.string.about_author_homepage_title),
                    summary = stringResource(R.string.about_author_homepage_summary),
                    onClick = { openLink(context, AUTHOR_HOME_URL) },
                )
            }
        }
        item(key = "about_xbing") {
            AboutGlassCard {
                AboutInfoRow(
                    symbol = MiuixIcons.Symbol.Info,
                    tint = VersionAccent,
                    title = stringResource(R.string.about_version_title),
                    value = version,
                )
                AboutArrowRow(
                    symbol = MiuixIcons.Symbol.Download,
                    tint = VersionAccent,
                    title = stringResource(R.string.about_check_update_title),
                    summary = if (checking) {
                        stringResource(R.string.about_check_update_checking)
                    } else {
                        stringResource(R.string.about_check_update_summary)
                    },
                    onClick = {
                        if (!checking) {
                            checking = true
                            scope.launch {
                                AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                                    .onSuccess { info ->
                                        checking = false
                                        if (info == null) {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.update_up_to_date),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        } else {
                                            updateInfo = info
                                            showUpdateDialog = true
                                        }
                                    }
                                    .onFailure {
                                        checking = false
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.update_check_failed),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                            }
                        }
                    },
                )
                AboutArrowRow(
                    symbol = MiuixIcons.Symbol.Document,
                    tint = VersionAccent,
                    title = stringResource(R.string.about_update_log_title),
                    summary = stringResource(R.string.about_update_log_summary),
                    onClick = onOpenUpdateLog,
                )
                AboutArrowRow(
                    symbol = MiuixIcons.Symbol.PrivacySecurity,
                    tint = LicenseAccent,
                    title = stringResource(R.string.about_license_title),
                    summary = stringResource(R.string.about_license_summary),
                    onClick = onOpenLicense,
                )
            }
        }
    }

    AppUpdateDialog(
        show = showUpdateDialog,
        info = updateInfo,
        onDismiss = { showUpdateDialog = false },
        onDownloadInApp = {
            val info = updateInfo
            val started = info != null && AppUpdateDownloader.enqueue(context, info)
            showUpdateDialog = false
            Toast.makeText(
                context,
                context.getString(
                    if (started) R.string.update_download_started else R.string.update_download_failed,
                ),
                Toast.LENGTH_SHORT,
            ).show()
        },
        onOpenBrowser = {
            val info = updateInfo
            val url = info?.apkUrl?.takeIf { it.isNotBlank() } ?: info?.releaseUrl
            if (url != null) openLink(context, url)
            showUpdateDialog = false
        },
    )
}

@Composable
private fun AboutIntroCard() {
    val colors = MiuixTheme.colorScheme
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp, bottom = 14.dp)
            .xbingCardFrame(
                borderColor = colors.primary.copy(alpha = 0.16f),
                cornerRadius = 28.dp,
            ),
        cornerRadius = 28.dp,
        insideMargin = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
        colors = GlassCardDefaults.colors(
            color = colors.surfaceContainer.copy(alpha = 0.84f),
            contentColor = colors.onSurface,
        ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.about_intro_title),
                style = MiuixTheme.textStyles.title3.copy(
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = colors.onSurface,
            )
            Text(
                text = stringResource(R.string.about_intro_message),
                style = MiuixTheme.textStyles.body2.copy(
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun AboutGlassCard(content: @Composable () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 14.dp)
            .xbingCardFrame(
                borderColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.16f),
            ),
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(vertical = 4.dp),
        colors = GlassCardDefaults.colors(
            color = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.84f),
            contentColor = MiuixTheme.colorScheme.onSurface,
        ),
    ) {
        content()
    }
}

@Composable
private fun AboutArrowRow(
    symbol: VariableSymbol,
    tint: Color,
    title: String,
    summary: String?,
    onClick: () -> Unit,
) {
    BasicComponent(
        startAction = { AboutIconTile(symbol, tint) },
        endActions = {
            Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronForward),
                contentDescription = null,
                modifier = Modifier.size(20.dp).align(Alignment.CenterVertically),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        },
        onClick = onClick,
        content = {
            AboutRowText(title, summary)
        },
    )
}

@Composable
private fun AboutInfoRow(
    symbol: VariableSymbol,
    tint: Color,
    title: String,
    summary: String? = null,
    value: String? = null,
) {
    BasicComponent(
        startAction = { AboutIconTile(symbol, tint) },
        endActions = if (value != null) {
            {
                Text(
                    text = value,
                    style = MiuixTheme.textStyles.body2.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }
        } else {
            null
        },
        content = {
            AboutRowText(title, summary)
        },
    )
}

@Composable
private fun AboutRowText(title: String, summary: String?) {
    Text(
        text = title,
        style = MiuixTheme.textStyles.body1.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.1.sp,
        ),
        color = MiuixTheme.colorScheme.onSurface,
    )
    if (!summary.isNullOrBlank()) {
        Spacer(Modifier.height(2.dp))
        Text(
            text = summary,
            style = MiuixTheme.textStyles.footnote1.copy(
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun AboutIconTile(symbol: VariableSymbol, tint: Color) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = rememberSymbolPainter(symbol),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint,
        )
    }
}

internal fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        showOpenFailed(context)
    } catch (_: SecurityException) {
        showOpenFailed(context)
    }
}

private fun showOpenFailed(context: Context) {
    Toast.makeText(context.applicationContext, context.getString(R.string.about_link_open_failed), Toast.LENGTH_SHORT).show()
}
