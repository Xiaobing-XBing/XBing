package io.github.mangi.eta.ui.screens.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mangi.eta.BuildConfig
import io.github.mangi.eta.R
import io.github.mangi.eta.ui.app.XbingPalette
import io.github.mangi.eta.ui.components.ScaffoldPage
import io.github.mangi.eta.ui.components.xbingCardFrame
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class UpdateLogRelease(
    val version: String,
    val fixes: List<Int>,
    val features: List<Int>,
)

/** Append-only history: never delete or shorten an existing release entry. */
private val UPDATE_LOG_RELEASES = listOf(
    UpdateLogRelease(
        version = "0.1.5",
        fixes = listOf(
            R.string.update_log_fix_restore_about_font,
            R.string.update_log_fix_update_group_name,
        ),
        features = emptyList(),
    ),
    UpdateLogRelease(
        version = "0.1.4",
        fixes = listOf(
            R.string.update_log_fix_lavender_palette,
            R.string.update_log_fix_about_list_font,
        ),
        features = emptyList(),
    ),
    UpdateLogRelease(
        version = "0.0.17",
        fixes = listOf(
            R.string.update_log_fix_single_roleplay,
            R.string.update_log_fix_qq_channel,
        ),
        features = listOf(
            R.string.update_log_add_3d_brand_icon,
            R.string.update_log_add_beginner_home,
        ),
    ),
    UpdateLogRelease(
        version = "0.0.16",
        fixes = listOf(
            R.string.update_log_fix_update_permission_gate,
            R.string.update_log_fix_update_auto_install,
            R.string.update_log_fix_update_cleanup,
        ),
        features = listOf(
            R.string.update_log_add_dynamic_about_background,
            R.string.update_log_add_blue_fish_character,
            R.string.update_log_add_restore_default_characters,
        ),
    ),
    UpdateLogRelease(
        version = "0.0.15",
        fixes = listOf(
            R.string.update_log_fix_update_network,
        ),
        features = listOf(
            R.string.update_log_fix_about_channel,
        ),
    ),
    UpdateLogRelease(
        version = "0.0.14",
        fixes = emptyList(),
        features = listOf(
            R.string.update_log_add_about_pastel,
        ),
    ),
    UpdateLogRelease(
        version = "0.0.13",
        fixes = listOf(
            R.string.update_log_fix_update_check,
            R.string.update_log_fix_update_error,
        ),
        features = listOf(
            R.string.update_log_add_official_signature,
        ),
    ),
    UpdateLogRelease(
        version = "0.0.12",
        fixes = listOf(
            R.string.update_log_fix_settings_persist,
        ),
        features = listOf(
            R.string.update_log_add_context_viewer,
            R.string.update_log_add_spend_cache,
            R.string.update_log_add_signed_update,
            R.string.update_log_add_startup_title,
        ),
    ),
    UpdateLogRelease(
        version = "0.0.11",
        fixes = listOf(
            R.string.update_log_fix_accessibility_visible,
            R.string.update_log_fix_concise_copy,
        ),
        features = listOf(
            R.string.update_log_add_about_redesign,
            R.string.update_log_add_about_sources,
        ),
    ),
    UpdateLogRelease(
        version = "0.0.10",
        fixes = listOf(
            R.string.update_log_fix_icon_text_scale,
            R.string.update_log_fix_lossless_images,
        ),
        features = listOf(
            R.string.update_log_add_ios_motion,
            R.string.update_log_add_startup_update,
        ),
    ),
    UpdateLogRelease(
        version = "0.0.9",
        fixes = listOf(
            R.string.update_log_fix_home_simplified,
            R.string.update_log_fix_provider_cleanup,
        ),
        features = listOf(
            R.string.update_log_add_update_center,
            R.string.update_log_add_source_repo,
        ),
    ),
    UpdateLogRelease(
        version = "0.0.8",
        fixes = listOf(
            R.string.update_log_fix_switch_colors,
            R.string.update_log_fix_buttons,
            R.string.update_log_fix_splash,
            R.string.update_log_fix_visual,
            R.string.update_log_fix_dark_contrast,
            R.string.update_log_fix_permission_pills,
            R.string.update_log_fix_brand_glow,
            R.string.update_log_fix_brand_logo_hint,
            R.string.update_log_fix_card_frame,
            R.string.update_log_fix_timeline,
            R.string.update_log_fix_tool_colors,
            R.string.update_log_fix_top_bar,
            R.string.update_log_fix_drawer_brand,
            R.string.update_log_fix_card_boxes,
            R.string.update_log_fix_provider_signed_in,
            R.string.update_log_fix_tools_all_on,
        ),
        features = listOf(
            R.string.update_log_add_account_panel,
            R.string.update_log_add_account_usage,
            R.string.update_log_add_account_top_up,
            R.string.update_log_add_home_greeting,
            R.string.update_log_add_history,
            R.string.update_log_add_quote_reply,
            R.string.update_log_add_in_app_images,
        ),
    ),
    UpdateLogRelease(
        version = "0.7",
        fixes = listOf(
            R.string.update_log_v07_fix_deepseek,
            R.string.update_log_v07_fix_permissions,
            R.string.update_log_v07_fix_settings_about,
            R.string.update_log_v07_fix_colors,
            R.string.update_log_v07_fix_cleanup,
            R.string.update_log_v07_fix_kuaishou,
        ),
        features = listOf(
            R.string.update_log_v07_add_channel,
            R.string.update_log_v07_add_update_log,
        ),
    ),
    UpdateLogRelease(
        version = "0.6",
        fixes = listOf(
            R.string.update_log_v06_fix_ghosting,
            R.string.update_log_v06_fix_font,
        ),
        features = listOf(
            R.string.update_log_v06_add_deepseek,
            R.string.update_log_v06_add_about,
            R.string.update_log_v06_add_glass,
        ),
    ),
    UpdateLogRelease(
        version = "0.5",
        fixes = emptyList(),
        features = listOf(
            R.string.update_log_v05_add_login_entry,
            R.string.update_log_v05_add_accounts,
        ),
    ),
    UpdateLogRelease(
        version = "0.4",
        fixes = listOf(
            R.string.update_log_v04_fix_scheduled,
            R.string.update_log_v04_fix_branding,
        ),
        features = listOf(
            R.string.update_log_v04_add_visual,
            R.string.update_log_v04_add_splash,
            R.string.update_log_v04_add_flow,
            R.string.update_log_v04_add_type,
        ),
    ),
)

@Composable
internal fun UpdateLogScreen(onBack: () -> Unit) {
    ScaffoldPage(
        title = stringResource(R.string.update_log_title),
        onBack = onBack,
    ) {
        item(key = "update_log_history_title") {
            SmallTitle(stringResource(R.string.update_log_history_title))
        }
        item(key = "update_log_history_note") {
            Text(
                text = stringResource(R.string.update_log_history_note),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
            )
        }
        UPDATE_LOG_RELEASES.forEachIndexed { index, release ->
            item(key = "update_log_release_${release.version}") {
                UpdateLogTimelineItem(
                    release = release,
                    isFirst = index == 0,
                    isLast = index == UPDATE_LOG_RELEASES.lastIndex,
                )
            }
        }
    }
}

@Composable
private fun UpdateLogTimelineItem(
    release: UpdateLogRelease,
    isFirst: Boolean,
    isLast: Boolean,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .drawBehind {
                val railX = 9.dp.toPx()
                val dotY = 28.dp.toPx()
                val startY = if (isFirst) dotY else 0f
                val endY = if (isLast) dotY else size.height
                if (endY > startY) {
                    drawLine(
                        color = colors.primary.copy(alpha = 0.24f),
                        start = Offset(railX, startY),
                        end = Offset(railX, endY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(
                    color = colors.primary.copy(alpha = 0.14f),
                    radius = 9.dp.toPx(),
                    center = Offset(railX, dotY),
                )
                drawCircle(
                    brush = Brush.linearGradient(listOf(colors.primary, XbingPalette.Violet)),
                    radius = 5.dp.toPx(),
                    center = Offset(railX, dotY),
                )
            }
            .padding(bottom = 14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Spacer(Modifier.width(24.dp))
        UpdateLogSurface {
            UpdateLogReleaseContent(release)
        }
    }
}

@Composable
private fun UpdateLogReleaseContent(release: UpdateLogRelease) {
    val colors = MiuixTheme.colorScheme
    val current = release.version == BuildConfig.VERSION_NAME
    val versionLabel = if (current) {
        "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    } else {
        release.version
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = versionLabel,
                style = MiuixTheme.textStyles.title3.copy(
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = colors.onSurface,
            )
            if (current) {
                Text(
                    text = stringResource(R.string.update_log_version_label),
                    style = MiuixTheme.textStyles.footnote2.copy(fontWeight = FontWeight.Medium),
                    color = colors.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1,
                )
            }
        }
        if (release.fixes.isNotEmpty()) {
            UpdateLogSectionLabel(stringResource(R.string.update_log_section_fixes))
            release.fixes.forEach { UpdateLogBullet(stringResource(it)) }
        }
        if (release.features.isNotEmpty()) {
            UpdateLogSectionLabel(stringResource(R.string.update_log_section_features))
            release.features.forEach { UpdateLogBullet(stringResource(it)) }
        }
    }
}

@Composable
private fun UpdateLogSectionLabel(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
        color = MiuixTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun UpdateLogSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .xbingCardFrame(
                borderColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.16f),
            ),
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        colors = GlassCardDefaults.colors(
            color = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f),
            contentColor = MiuixTheme.colorScheme.onSurface,
        ),
    ) {
        content()
    }
}

@Composable
private fun UpdateLogBullet(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = "•",
            style = MiuixTheme.textStyles.body1.copy(lineHeight = 24.sp),
            color = MiuixTheme.colorScheme.primary,
            modifier = Modifier.width(18.dp),
        )
        Text(
            text = text,
            style = MiuixTheme.textStyles.body1.copy(
                fontSize = 15.sp,
                lineHeight = 23.sp,
            ),
            color = MiuixTheme.colorScheme.onSurface,
        )
    }
}
