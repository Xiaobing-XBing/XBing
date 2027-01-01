package io.github.mangi.eta.ui.screens.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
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
import top.yukonga.miuix.kmp.basic.SmallTitle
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
private const val THIRD_PARTY_NOTICES_URL =
    "https://github.com/Xiaobing-XBing/XBing/blob/main/docs/THIRD_PARTY_NOTICES.md"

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
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    ScaffoldPage(
        title = stringResource(R.string.ui_about_author_title),
        onBack = onBack,
    ) {
        item(key = "about_brand") {
            AboutBrandHeader(BuildConfig.VERSION_NAME)
        }
        item(key = "about_updates_title") {
            SmallTitle(stringResource(R.string.about_section_updates))
        }
        item(key = "about_updates") {
            AboutGlassCard {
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
                                AppUpdateChecker.checkForUpdate(
                                    BuildConfig.VERSION_CODE,
                                )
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
                                            updateCheckErrorMessage(context, it),
                                            Toast.LENGTH_LONG,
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
                    symbol = MiuixIcons.Symbol.Info,
                    tint = VersionAccent,
                    title = stringResource(R.string.about_github_releases_title),
                    summary = stringResource(R.string.about_github_releases_summary),
                    onClick = { openLink(context, AppUpdateChecker.RELEASES_URL) },
                )
            }
        }
        item(key = "about_project_title") {
            SmallTitle(stringResource(R.string.about_section_project))
        }
        item(key = "about_project") {
            AboutGlassCard {
                AboutArrowRow(
                    symbol = MiuixIcons.Symbol.Document,
                    tint = VersionAccent,
                    title = stringResource(R.string.about_source_repo_title),
                    summary = stringResource(R.string.about_source_repo_summary),
                    onClick = { openLink(context, AppUpdateChecker.REPO_URL) },
                )
                AboutArrowRow(
                    symbol = MiuixIcons.Symbol.Info,
                    tint = VersionAccent,
                    title = stringResource(R.string.about_third_party_title),
                    summary = stringResource(R.string.about_third_party_summary),
                    onClick = { openLink(context, THIRD_PARTY_NOTICES_URL) },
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
        item(key = "about_author_title") {
            SmallTitle(stringResource(R.string.about_section_author))
        }
        item(key = "about_author") {
            AboutGlassCard {
                AboutArrowRow(
                    symbol = MiuixIcons.Symbol.NewMessage,
                    tint = ChannelAccent,
                    title = stringResource(R.string.about_update_channel_title),
                    summary = stringResource(R.string.about_update_channel_summary),
                    onClick = { openLink(context, UPDATE_CHANNEL_URL) },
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
private fun AboutBrandHeader(versionName: String) {
    val colors = MiuixTheme.colorScheme
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp, bottom = 4.dp)
            .xbingCardFrame(
                borderColor = colors.primary.copy(alpha = 0.22f),
                cornerRadius = 26.dp,
            ),
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        colors = GlassCardDefaults.colors(
            color = colors.surfaceContainer.copy(alpha = 0.84f),
            contentColor = colors.onSurface,
        ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                bitmap = ImageBitmap.imageResource(R.drawable.ic_brand_xbing),
                contentDescription = null,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MiuixTheme.textStyles.title3.copy(
                            fontSize = 22.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp,
                        ),
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = versionName,
                            style = MiuixTheme.textStyles.footnote2.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.primary,
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.about_source_line),
                    style = MiuixTheme.textStyles.footnote1.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    ),
                    color = colors.onSurfaceVariantSummary,
                )
            }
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
            .size(34.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = rememberSymbolPainter(symbol),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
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

private fun updateCheckErrorMessage(context: Context, error: Throwable): String {
    val base = when ((error as? UpdateCheckException)?.failure) {
        UpdateCheckFailure.NETWORK -> R.string.update_check_failed_network
        UpdateCheckFailure.RELEASE -> R.string.update_check_failed_release
        UpdateCheckFailure.MANIFEST -> R.string.update_check_failed_manifest
        UpdateCheckFailure.SIGNATURE -> R.string.update_check_failed_signature
        UpdateCheckFailure.UNKNOWN, null -> R.string.update_check_failed
    }
    val detail = error.message
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.take(140)
    return if (detail == null) {
        context.getString(base)
    } else {
        "${context.getString(base)}（$detail）"
    }
}

private fun showOpenFailed(context: Context) {
    Toast.makeText(context.applicationContext, context.getString(R.string.about_link_open_failed), Toast.LENGTH_SHORT).show()
}
