package io.github.mangi.eta.ui.screens.permissions

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.mangi.eta.R
import io.github.mangi.eta.ui.components.ScaffoldPage
import io.github.mangi.eta.ui.components.StatusSuccess
import io.github.mangi.eta.ui.model.PermissionGroupUi
import io.github.mangi.eta.ui.model.PermissionHealthAction
import io.github.mangi.eta.ui.model.PermissionHealthItemUi
import io.github.mangi.eta.ui.model.PermissionHealthUiState
import io.github.mangi.eta.ui.model.PermissionStatusUi
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PermissionHealthScreen(
    state: PermissionHealthUiState,
    onAction: (PermissionHealthAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    ScaffoldPage(
        title = stringResource(R.string.ui_permission_health_3048bb),
        onBack = { onAction(PermissionHealthAction.NavigateBack) },
        modifier = modifier,
    ) {
        PermissionGroupUi.entries.forEach { group ->
            val groupItems = state.items.filter { it.group == group }
            if (groupItems.isNotEmpty()) {
                item(key = "group_${group.name}") {
                    SmallTitle(stringResource(group.titleRes()))
                    Card(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        groupItems.forEach { item ->
                            PermissionItemRow(
                                item = item,
                                onActionClick = { onAction(PermissionHealthAction.OpenItemAction(item.id)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionItemRow(
    item: PermissionHealthItemUi,
    onActionClick: () -> Unit,
) {
    val granted = item.status == PermissionStatusUi.Available || item.status == PermissionStatusUi.Warning
    val statusColor = if (granted) StatusSuccess else MiuixTheme.colorScheme.onSurfaceVariantSummary
    BasicComponent(
        onClick = onActionClick,
        content = {
            Text(
                text = item.title,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
            )
        },
        endActions = {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(
                        if (granted) R.string.status_authorized else R.string.status_unauthorized,
                    ),
                    style = MiuixTheme.textStyles.footnote2.copy(fontWeight = FontWeight.Medium),
                    color = statusColor,
                    maxLines = 1,
                )
            }
        },
    )
}

@StringRes
private fun PermissionGroupUi.titleRes(): Int = when (this) {
    PermissionGroupUi.Core -> R.string.permissions_group_core
    PermissionGroupUi.Data -> R.string.permissions_group_data
    PermissionGroupUi.Advanced -> R.string.permissions_group_advanced
}
