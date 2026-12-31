package io.github.mangi.eta.ui.screens.settings

import android.content.Context
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mangi.eta.R
import io.github.mangi.eta.ui.components.DialogActions
import io.github.mangi.eta.ui.components.currentGlassOverlayBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object AppCacheCleanup {
    fun sizeBytes(context: Context): Long =
        cacheDirectories(context).sumOf { directory ->
            runCatching {
                directory.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
            }.getOrDefault(0L)
        }

    fun clear(context: Context): Long {
        val before = sizeBytes(context)
        cacheDirectories(context).forEach { directory ->
            directory.listFiles()?.forEach { child ->
                runCatching { child.deleteRecursively() }
            }
        }
        return (before - sizeBytes(context)).coerceAtLeast(0L)
    }

    private fun cacheDirectories(context: Context) =
        listOfNotNull(context.cacheDir, context.externalCacheDir).filter { it.exists() }
}

@Composable
internal fun CacheCleanupDialog(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cacheBytes by remember { mutableStateOf<Long?>(null) }
    var clearing by remember { mutableStateOf(false) }

    LaunchedEffect(show) {
        if (!show) return@LaunchedEffect
        clearing = false
        cacheBytes = null
        cacheBytes = withContext(Dispatchers.IO) { AppCacheCleanup.sizeBytes(context) }
    }

    val sizeBytes = cacheBytes
    val confirmEnabled = sizeBytes != null && sizeBytes > 0L && !clearing
    GlassDialog(
        show = show,
        title = stringResource(R.string.settings_clean_cache_title),
        backdrop = currentGlassOverlayBackdrop(),
        onDismissRequest = { if (!clearing) onDismiss() },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val sizeText = sizeBytes?.let { Formatter.formatShortFileSize(context, it) }
            Text(
                text = when {
                    sizeBytes == null -> stringResource(R.string.settings_clean_cache_calculating)
                    sizeBytes == 0L -> stringResource(R.string.settings_clean_cache_empty)
                    else -> stringResource(R.string.settings_clean_cache_confirm_text, sizeText.orEmpty())
                },
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Text(
                text = stringResource(R.string.settings_clean_cache_confirm_note),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(4.dp))
            DialogActions(
                confirmText = stringResource(R.string.settings_clean_cache_confirm_action),
                onCancel = onDismiss,
                onConfirm = {
                    if (!clearing && sizeBytes != null && sizeBytes > 0L) {
                        clearing = true
                        scope.launch {
                            val freed = withContext(Dispatchers.IO) { AppCacheCleanup.clear(context) }
                            clearing = false
                            Toast.makeText(
                                context.applicationContext,
                                context.getString(
                                    R.string.settings_clean_cache_success,
                                    Formatter.formatShortFileSize(context, freed),
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                            onDismiss()
                        }
                    }
                },
                cancelEnabled = !clearing,
                confirmEnabled = confirmEnabled,
            )
        }
    }
}
