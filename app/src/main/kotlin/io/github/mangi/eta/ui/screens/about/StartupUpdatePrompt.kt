package io.github.mangi.eta.ui.screens.about

import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.mangi.eta.BuildConfig
import io.github.mangi.eta.R
import kotlinx.coroutines.delay

/**
 * Startup-only reminder. State lives outside composition so rotating the screen does not show
 * the same reminder twice. A cold start resets it and checks again after the splash is gone.
 */
private object StartupUpdateState {
    var checked = false
    var info by mutableStateOf<AppUpdateInfo?>(null)
    var showDialog by mutableStateOf(false)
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
        AppUpdateChecker.checkForUpdate(context.applicationContext, BuildConfig.VERSION_CODE)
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
            val url = info.apkUrl.takeIf { it.isNotBlank() } ?: info.releaseUrl
            if (url.isNotBlank()) openLink(context, url)
            StartupUpdateState.showDialog = false
        },
    )
}
