package io.github.mangi.eta.ui.screens.about

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mangi.eta.BuildConfig
import io.github.mangi.eta.R
import io.github.mangi.eta.ui.components.DialogActions
import io.github.mangi.eta.ui.components.currentGlassOverlayBackdrop
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Startup-only reminder. State lives outside composition so rotating the screen does not show
 * the same reminder twice. A cold start resets it and checks again after the splash is gone.
 */
private object StartupUpdateState {
    var checked = false
    var info by mutableStateOf<AppUpdateInfo?>(null)
    var showDialog by mutableStateOf(false)
    var showSignatureWarning by mutableStateOf(false)
}

@Composable
internal fun StartupUpdatePrompt() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        if (StartupUpdateState.checked) return@LaunchedEffect
        // Let the splash and first home frame settle before asking for attention.
        delay(1_900L)
        if (StartupUpdateState.checked) return@LaunchedEffect
        StartupUpdateState.checked = true
        if (!BuildConfig.DEBUG &&
            AppUpdateSigning.installStatus(context) == InstallSignatureStatus.MISMATCH
        ) {
            Log.w("XBingSignature", "Installed package is not signed with the official release key")
            StartupUpdateState.showSignatureWarning = true
            return@LaunchedEffect
        }
        AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_CODE)
            .onSuccess { info ->
                if (info != null) {
                    StartupUpdateState.info = info
                    StartupUpdateState.showDialog = true
                }
            }
            .onFailure { error ->
                Log.w("XBingUpdate", "Startup update check failed", error)
            }
    }

    if (StartupUpdateState.showSignatureWarning) {
        GlassDialog(
            show = true,
            title = stringResource(R.string.signature_warning_title),
            backdrop = currentGlassOverlayBackdrop(),
            onDismissRequest = { StartupUpdateState.showSignatureWarning = false },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.signature_warning_message),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                DialogActions(
                    cancelText = stringResource(R.string.action_close),
                    confirmText = stringResource(R.string.signature_warning_open_release),
                    onCancel = { StartupUpdateState.showSignatureWarning = false },
                    onConfirm = {
                        StartupUpdateState.showSignatureWarning = false
                        openLink(context, AppUpdateChecker.RELEASES_URL)
                    },
                )
            }
        }
    }

    val info = StartupUpdateState.info ?: return
    AppUpdateDialog(
        show = StartupUpdateState.showDialog,
        info = info,
        onDismiss = { StartupUpdateState.showDialog = false },
        onDownloadInApp = {
            val started = AppUpdateDownloader.enqueue(context, info)
            StartupUpdateState.showDialog = false
            Toast.makeText(
                context,
                context.getString(
                    if (started) R.string.update_download_started else R.string.update_download_failed,
                ),
                Toast.LENGTH_SHORT,
            ).show()
        },
        onOpenBrowser = {
            val url = info.apkBrowserUrl?.takeIf { it.isNotBlank() } ?: info.releaseUrl
            if (url.isNotBlank()) openLink(context, url)
            StartupUpdateState.showDialog = false
        },
    )
}
