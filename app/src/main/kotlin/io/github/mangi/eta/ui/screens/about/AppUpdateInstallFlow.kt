package io.github.mangi.eta.ui.screens.about

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.mangi.eta.R
import io.github.mangi.eta.ui.components.currentGlassOverlayBackdrop
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class AppUpdatePermissionStep {
    AllFiles,
    InstallPackages,
}

private object AppUpdateInstallState {
    var pendingInfo: AppUpdateInfo? = null
    var step by mutableStateOf<AppUpdatePermissionStep?>(null)
    var showDialog by mutableStateOf(false)
    var waitingForSettings = false
}

/**
 * 软件内下载前的权限门。
 *
 * 先检查保存更新包所需的所有文件访问权限，再检查自动打开安装界面所需的安装未知应用权限。
 * 用户去系统设置授权后，下一次 ON_RESUME 会自动继续；两项都满足后才开始下载。
 */
internal fun beginAppUpdateInstall(context: Context, info: AppUpdateInfo) {
    val appContext = context.applicationContext
    if (info.apkUrl.isBlank() || !AppUpdateChecker.isOfficialUpdateAssetUrl(info.apkUrl)) {
        Toast.makeText(appContext, R.string.update_download_failed, Toast.LENGTH_SHORT).show()
        return
    }
    AppUpdateInstallState.pendingInfo = info
    AppUpdateInstallState.waitingForSettings = false
    continueAppUpdateInstall(appContext)
}

private fun continueAppUpdateInstall(context: Context) {
    val info = AppUpdateInstallState.pendingInfo ?: return
    val missing = when {
        !Environment.isExternalStorageManager() -> AppUpdatePermissionStep.AllFiles
        !context.packageManager.canRequestPackageInstalls() ->
            AppUpdatePermissionStep.InstallPackages

        else -> null
    }
    if (missing != null) {
        AppUpdateInstallState.step = missing
        AppUpdateInstallState.showDialog = true
        AppUpdateInstallState.waitingForSettings = false
        return
    }

    AppUpdateInstallState.pendingInfo = null
    AppUpdateInstallState.step = null
    AppUpdateInstallState.showDialog = false
    AppUpdateInstallState.waitingForSettings = false
    val started = AppUpdateDownloader.enqueue(context, info)
    Toast.makeText(
        context,
        context.getString(
            if (started) R.string.update_download_started else R.string.update_download_failed,
        ),
        Toast.LENGTH_SHORT,
    ).show()
}

internal fun onAppUpdateInstallResume(context: Context) {
    if (AppUpdateInstallState.pendingInfo == null) return
    if (!AppUpdateInstallState.waitingForSettings) return
    AppUpdateInstallState.waitingForSettings = false
    continueAppUpdateInstall(context.applicationContext)
}

private fun grantAppUpdatePermission(context: Context) {
    val step = AppUpdateInstallState.step ?: return
    val appContext = context.applicationContext
    AppUpdateInstallState.waitingForSettings = true
    AppUpdateInstallState.showDialog = false
    if (!openUpdatePermissionSettings(appContext, step)) {
        AppUpdateInstallState.waitingForSettings = false
        AppUpdateInstallState.showDialog = true
        Toast.makeText(
            appContext,
            R.string.update_permission_settings_failed,
            Toast.LENGTH_SHORT,
        ).show()
    }
}

private fun openUpdatePermissionSettings(
    context: Context,
    step: AppUpdatePermissionStep,
): Boolean {
    val packageUri = Uri.parse("package:${context.packageName}")
    val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
    return when (step) {
        AppUpdatePermissionStep.AllFiles -> {
            startActivityIfAvailable(
                context,
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri),
            ) ||
                startActivityIfAvailable(
                    context,
                    Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
                ) ||
                startActivityIfAvailable(context, appDetails)
        }

        AppUpdatePermissionStep.InstallPackages -> {
            startActivityIfAvailable(
                context,
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri),
            ) ||
                startActivityIfAvailable(context, appDetails)
        }
    }
}

private fun startActivityIfAvailable(context: Context, intent: Intent): Boolean =
    runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

private fun cancelAppUpdateInstall() {
    AppUpdateInstallState.pendingInfo = null
    AppUpdateInstallState.step = null
    AppUpdateInstallState.showDialog = false
    AppUpdateInstallState.waitingForSettings = false
}

@Composable
internal fun AppUpdateInstallPermissionDialog() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onAppUpdateInstallResume(context)
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val step = AppUpdateInstallState.step ?: return
    val title = when (step) {
        AppUpdatePermissionStep.AllFiles -> R.string.update_permission_all_files_title
        AppUpdatePermissionStep.InstallPackages -> R.string.update_permission_install_title
    }
    val message = when (step) {
        AppUpdatePermissionStep.AllFiles -> R.string.update_permission_all_files_message
        AppUpdatePermissionStep.InstallPackages -> R.string.update_permission_install_message
    }
    GlassDialog(
        show = AppUpdateInstallState.showDialog,
        title = stringResource(title),
        backdrop = currentGlassOverlayBackdrop(),
        onDismissRequest = { cancelAppUpdateInstall() },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(message),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            GlassDialogButton(
                onClick = { grantAppUpdatePermission(context) },
                role = GlassDialogButtonRole.Primary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.update_permission_grant),
                    style = MiuixTheme.textStyles.button,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            GlassDialogButton(
                onClick = { cancelAppUpdateInstall() },
                role = GlassDialogButtonRole.Normal,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = MiuixTheme.textStyles.button,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
