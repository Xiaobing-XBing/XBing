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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mangi.eta.BuildConfig
import io.github.mangi.eta.R
import io.github.mangi.eta.ui.app.LocalAppearanceSettings
import io.github.mangi.eta.ui.components.effect.BgEffectBackground
import io.github.mangi.eta.ui.components.TopBarBackButton
import io.github.mangi.eta.ui.components.rememberSymbolPainter
import io.github.mangi.eta.ui.layout.WidePageContent
import io.github.mangi.eta.ui.layout.horizontalCutoutPadding
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/** 快手、QQ 频道和 GitHub 仓库只作为点击跳转，不在页面上展示地址。 */
private const val AUTHOR_HOME_URL =
    "https://v.m.chenzhongtech.com/fw/user/Xiaobing--520?cc=share_qqms&followRefer=151&shareMethod=CARD&kpn=KUAISHOU&subBiz=PROFILE&shareId=19220743245467&shareToken=X-92qAaDp6zQ6BL7&shareResourceType=PROFILE_SELF&shareMode=APP&efid=3xhf97jba8mfb5q&originShareId=19220743245467&appType=21&shareObjectId=4715626181&shareUrlOpened=0&timestamp=1798340803522&qq_aio_chat_type=2"
private const val UPDATE_CHANNEL_URL = "https://pd.qq.com/s/cjvavqydhp?b=9"
private const val THIRD_PARTY_NOTICES_URL =
    "https://github.com/Xiaobing-XBing/XBing/blob/main/docs/THIRD_PARTY_NOTICES.md"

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

    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var topSpacerHeightPx by remember { mutableIntStateOf(0) }
    var heroHeightDp by remember { mutableStateOf(300.dp) }
    val scrollProgress by remember(listState, topSpacerHeightPx) {
        derivedStateOf {
            when {
                topSpacerHeightPx <= 0 -> 0f
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset.toFloat() / topSpacerHeightPx).coerceIn(0f, 1f)
            }
        }
    }
    val heroAlpha = 1f - scrollProgress
    val heroScale = 1f - scrollProgress * 0.05f
    val dynamicBackground = isRuntimeShaderSupported() &&
        LocalAppearanceSettings.current.progressiveBlurEnabled
    val title = stringResource(R.string.ui_about_author_title)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .aboutPastelBackground(),
    ) {
        BgEffectBackground(
            dynamicBackground = dynamicBackground,
            modifier = Modifier.fillMaxSize(),
            isFullSize = true,
            alpha = { heroAlpha },
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    GlassTopAppBar(
                        title = title,
                        isContentScrolled = listState.canScrollBackward,
                        expandable = false,
                        titleAlpha = { ((scrollProgress - 0.5f) / 0.35f).coerceIn(0f, 1f) },
                        backgroundAlpha = { ((scrollProgress - 0.55f) / 0.45f).coerceIn(0f, 1f) },
                        navigationIcon = { TopBarBackButton(onClick = onBack) },
                    )
                },
            ) { innerPadding ->
                WidePageContent { sidePadding ->
                    Box(Modifier.fillMaxSize()) {
                        AboutHero(
                            versionName = BuildConfig.VERSION_NAME,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(
                                    top = innerPadding.calculateTopPadding() + 92.dp,
                                    start = sidePadding + 16.dp,
                                    end = sidePadding + 16.dp,
                                )
                                .onSizeChanged { size ->
                                    heroHeightDp = with(density) { size.height.toDp() }
                                }
                                .graphicsLayer {
                                    alpha = heroAlpha
                                    scaleX = heroScale
                                    scaleY = heroScale
                                },
                        )
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalCutoutPadding()
                                .scrollEndHaptic()
                                .overScrollVertical(),
                            contentPadding = PaddingValues(
                                start = sidePadding + 16.dp,
                                end = sidePadding + 16.dp,
                                top = innerPadding.calculateTopPadding(),
                                bottom = innerPadding.calculateBottomPadding() + 28.dp,
                            ),
                        ) {
                            item(key = "about_spacer") {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(heroHeightDp + 218.dp)
                                        .onSizeChanged { topSpacerHeightPx = it.height },
                                )
                            }
                            item(key = "about_links") {
                                Column(
                                    modifier = Modifier
                                        .fillParentMaxHeight()
                                        .padding(bottom = 12.dp),
                                ) {
                                    AboutLinksCard(
                                        checking = checking,
                                        onCheckUpdate = {
                                            if (!checking) {
                                                checking = true
                                                scope.launch {
                                                    AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_CODE)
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
                                        onOpenUpdateLog = onOpenUpdateLog,
                                        onOpenSource = { openLink(context, AppUpdateChecker.REPO_URL) },
                                        onOpenThirdParty = { openLink(context, THIRD_PARTY_NOTICES_URL) },
                                        onOpenLicense = onOpenLicense,
                                        onOpenChannel = { openLink(context, UPDATE_CHANNEL_URL) },
                                        onOpenAuthor = { openLink(context, AUTHOR_HOME_URL) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    AppUpdateDialog(
        show = showUpdateDialog,
        info = updateInfo,
        onDismiss = { showUpdateDialog = false },
        onDownloadInApp = {
            val info = updateInfo
            showUpdateDialog = false
            if (info != null) beginAppUpdateInstall(context, info)
        },
        onOpenBrowser = {
            val info = updateInfo
            val url = info?.apkBrowserUrl?.takeIf { it.isNotBlank() } ?: info?.releaseUrl
            if (url != null) openLink(context, url)
            showUpdateDialog = false
        },
    )
}

@Composable
private fun Modifier.aboutPastelBackground(): Modifier {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val base = if (isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color(0xFF160D33),
                0.45f to Color(0xFF1E1545),
                1f to Color(0xFF34173A),
            ),
        )
    } else {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color(0xFFE6DEFF),
                0.42f to Color(0xFFE8DFFF),
                0.76f to Color(0xFFF8E1FA),
                1f to Color(0xFFFFE5F0),
            ),
        )
    }
    return background(base).drawBehind {
        if (isDark) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x556F4DFF), Color(0x006F4DFF)),
                    center = Offset(size.width * 0.08f, size.height * 0.05f),
                    radius = size.width * 0.85f,
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.08f, size.height * 0.05f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x33A26BFF), Color(0x00A26BFF)),
                    center = Offset(size.width * 0.92f, size.height * 0.28f),
                    radius = size.width * 0.75f,
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.92f, size.height * 0.28f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x44FF6B9E), Color(0x00FF6B9E)),
                    center = Offset(size.width * 0.88f, size.height * 0.86f),
                    radius = size.width * 0.9f,
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * 0.88f, size.height * 0.86f),
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99FFFFFF), Color(0x00FFFFFF)),
                    center = Offset(size.width * 0.5f, size.height * 0.22f),
                    radius = size.width * 0.9f,
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * 0.5f, size.height * 0.22f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55A98BFF), Color(0x00A98BFF)),
                    center = Offset(size.width * 0.96f, size.height * 0.34f),
                    radius = size.width * 0.8f,
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.96f, size.height * 0.34f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x66FF9FD0), Color(0x00FF9FD0)),
                    center = Offset(size.width * 0.9f, size.height * 0.86f),
                    radius = size.width * 0.92f,
                ),
                radius = size.width * 0.92f,
                center = Offset(size.width * 0.9f, size.height * 0.86f),
            )
        }
    }
}

@Composable
private fun AboutHero(
    versionName: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            bitmap = ImageBitmap.imageResource(R.drawable.ic_brand_xbing),
            contentDescription = stringResource(R.string.app_name),
            filterQuality = FilterQuality.High,
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(24.dp)),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MiuixTheme.textStyles.title1.copy(
                fontSize = 35.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
            ),
            color = colors.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "v$versionName",
            style = MiuixTheme.textStyles.body2.copy(
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
            color = colors.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.about_source_line),
            style = MiuixTheme.textStyles.footnote1.copy(
                fontSize = 12.sp,
                lineHeight = 18.sp,
            ),
            color = colors.onSurfaceVariantSummary.copy(alpha = 0.86f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AboutLinksCard(
    checking: Boolean,
    onCheckUpdate: () -> Unit,
    onOpenUpdateLog: () -> Unit,
    onOpenSource: () -> Unit,
    onOpenThirdParty: () -> Unit,
    onOpenLicense: () -> Unit,
    onOpenChannel: () -> Unit,
    onOpenAuthor: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val isLight = colors.background.luminance() >= 0.5f
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        insideMargin = PaddingValues(vertical = 4.dp),
        colors = GlassCardDefaults.colors(
            color = if (isLight) {
                Color.White.copy(alpha = 0.72f)
            } else {
                colors.surfaceContainer.copy(alpha = 0.74f)
            },
            contentColor = colors.onSurface,
        ),
    ) {
        AboutLinkRow(
            title = if (checking) {
                stringResource(R.string.about_check_update_checking)
            } else {
                stringResource(R.string.about_check_update_title)
            },
            onClick = onCheckUpdate,
            enabled = !checking,
        )
        AboutLinkRow(
            title = stringResource(R.string.about_update_log_title),
            onClick = onOpenUpdateLog,
        )
        AboutLinkRow(
            title = stringResource(R.string.about_source_repo_title),
            onClick = onOpenSource,
        )
        AboutLinkRow(
            title = stringResource(R.string.about_third_party_title),
            onClick = onOpenThirdParty,
        )
        AboutLinkRow(
            title = stringResource(R.string.about_license_title),
            onClick = onOpenLicense,
        )
        AboutLinkRow(
            title = stringResource(R.string.about_update_channel_title),
            summary = stringResource(R.string.about_update_channel_summary),
            onClick = onOpenChannel,
        )
        AboutLinkRow(
            title = stringResource(R.string.about_author_homepage_title),
            onClick = onOpenAuthor,
        )
    }
}

/** 关于页链接行：相对 Miuix 默认行加大标题与说明字号，读起来更轻松。 */
@Composable
private fun AboutLinkRow(
    title: String,
    summary: String? = null,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = MiuixTheme.colorScheme
    BasicComponent(
        onClick = if (enabled) onClick else null,
        enabled = enabled,
        endActions = {
            Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronForward),
                contentDescription = null,
                modifier = Modifier
                    .size(21.dp)
                    .align(Alignment.CenterVertically),
                tint = colors.onSurfaceVariantSummary,
            )
        },
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.headline1.copy(
                fontSize = 19.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = if (enabled) colors.onSurface else colors.disabledOnSurface,
        )
        if (!summary.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = summary,
                style = MiuixTheme.textStyles.footnote1.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                ),
                color = colors.onSurfaceVariantSummary,
            )
        }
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
