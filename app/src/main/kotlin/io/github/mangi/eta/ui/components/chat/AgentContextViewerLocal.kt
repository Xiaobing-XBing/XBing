package io.github.mangi.eta.ui.components.chat

import androidx.compose.runtime.compositionLocalOf

/** 聊天页提供“查看上下文”入口；没有提供时只用现有用量弹层。 */
internal val LocalAgentContextViewer = compositionLocalOf<(() -> Unit)?> { null }
