package io.github.mangi.eta.ui.screens.about

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mangi.eta.R
import io.github.mangi.eta.ui.components.ScaffoldPage
import io.github.mangi.eta.ui.components.xbingCardFrame
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AboutLicenseScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val licenseText = remember(context) {
        runCatching {
            context.assets.open("licenses/GPL-3.0.txt").bufferedReader().use { it.readText() }
        }.getOrElse {
            context.getString(R.string.about_license_unavailable)
        }
    }

    ScaffoldPage(
        title = stringResource(R.string.about_license_title),
        onBack = onBack,
    ) {
        item(key = "license_note") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(top = 8.dp, bottom = 14.dp)
                    .xbingCardFrame(
                        borderColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.16f),
                    ),
                cornerRadius = 26.dp,
                insideMargin = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                colors = GlassCardDefaults.colors(
                    color = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.84f),
                    contentColor = MiuixTheme.colorScheme.onSurface,
                ),
            ) {
                Text(
                    text = stringResource(R.string.about_license_note),
                    style = MiuixTheme.textStyles.body2.copy(
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                    ),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        item(key = "license_text") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 14.dp)
                    .xbingCardFrame(
                        borderColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.16f),
                    ),
                cornerRadius = 26.dp,
                insideMargin = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                colors = GlassCardDefaults.colors(
                    color = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.84f),
                    contentColor = MiuixTheme.colorScheme.onSurface,
                ),
            ) {
                SelectionContainer {
                    Text(
                        text = licenseText,
                        style = MiuixTheme.textStyles.body2.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                        ),
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
