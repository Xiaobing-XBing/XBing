package io.github.mangi.eta.ui.screens.context

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mangi.eta.R
import io.github.mangi.eta.agent.model.provider.AgentModelClient
import io.github.mangi.eta.ui.components.ScaffoldPage
import io.github.mangi.eta.ui.model.AgentContextUsageUi
import io.github.mangi.eta.ui.model.formatContextUsage
import org.json.JSONArray
import org.json.JSONTokener
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val COLLAPSED_TEXT_CHARS = 240
private const val COLLAPSED_MAX_LINES = 6
private val UserAccent = Color(0xFF2F7DF6)
private val ToolAccent = Color(0xFF21B58A)
private val SummaryAccent = Color(0xFF7C6CFF)

@Composable
internal fun ContextViewerScreen(
    history: List<AgentModelClient.ConversationMessage>,
    usage: AgentContextUsageUi,
    onBack: () -> Unit,
) {
    val visibleMessages = remember(history) {
        history.filterNot(::isVisiblyEmpty)
    }
    val summary = formatContextUsage(
        usage = usage,
        noUsageText = stringResource(R.string.context_no_previous_usage),
        noLimitText = stringResource(R.string.context_no_model_limit),
    )

    ScaffoldPage(
        title = stringResource(R.string.context_viewer_title),
        onBack = onBack,
    ) {
        item(key = "context_summary") {
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(top = 8.dp, bottom = 12.dp),
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = summary,
                        style = MiuixTheme.textStyles.title4.copy(
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.context_viewer_message_count, visibleMessages.size),
                        style = MiuixTheme.textStyles.footnote1.copy(fontSize = 12.5.sp),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.context_viewer_note),
                        style = MiuixTheme.textStyles.footnote1.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                        ),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }

        if (visibleMessages.isEmpty()) {
            item(key = "context_empty") {
                Text(
                    text = stringResource(R.string.context_viewer_empty),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                )
            }
        } else {
            visibleMessages.forEachIndexed { index, message ->
                item(key = "context_message_$index") {
                    ContextMessageCard(
                        message = message,
                        messageKey = index,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextMessageCard(
    message: AgentModelClient.ConversationMessage,
    messageKey: Int,
) {
    val content = remember(message) { extractPlainText(message) }
    val reasoningLabel = stringResource(R.string.context_viewer_reasoning)
    val toolCallsLabel = stringResource(R.string.context_viewer_tool_calls)
    val body = remember(message, content, reasoningLabel, toolCallsLabel) {
        buildMessageBody(message, content, reasoningLabel, toolCallsLabel)
    }
    val estimatedTokens = remember(message, body) { estimateTokens(body) }
    var expanded by remember(message.messageId, messageKey) { mutableStateOf(false) }
    val canCollapse = body.length > COLLAPSED_TEXT_CHARS || body.lineSequence().count() > COLLAPSED_MAX_LINES

    val roleColor = when {
        message.contextSummary -> SummaryAccent
        message.role == "user" -> UserAccent
        message.role == "assistant" -> MiuixTheme.colorScheme.primary
        message.role == "tool" -> ToolAccent
        else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
    }
    val roleLabel = when {
        message.contextSummary -> stringResource(R.string.context_viewer_role_summary)
        message.role == "user" -> stringResource(R.string.context_viewer_role_user)
        message.role == "assistant" -> stringResource(R.string.context_viewer_role_assistant)
        message.role == "tool" -> stringResource(R.string.context_viewer_role_tool)
        message.role == "system" || message.role == "developer" ->
            stringResource(R.string.context_viewer_role_system)
        else -> message.role
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 10.dp),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(roleColor.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = roleLabel,
                        style = MiuixTheme.textStyles.footnote2.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = roleColor,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.context_viewer_token_estimate, estimatedTokens),
                    style = MiuixTheme.textStyles.footnote2.copy(fontSize = 11.sp),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (body.isNotBlank()) {
                Spacer(Modifier.height(9.dp))
                SelectionContainer {
                    Text(
                        text = body,
                        style = MiuixTheme.textStyles.body2.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                        ),
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_MAX_LINES,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (canCollapse) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    text = stringResource(
                        if (expanded) R.string.context_viewer_collapse else R.string.context_viewer_expand,
                    ),
                    onClick = { expanded = !expanded },
                    minHeight = 32.dp,
                    minWidth = 0.dp,
                )
            }
        }
    }
}

private fun isVisiblyEmpty(message: AgentModelClient.ConversationMessage): Boolean =
    message.content.isBlank() &&
        message.contentJson.isBlank() &&
        message.reasoningContent.isBlank() &&
        message.toolCallsJson.isBlank()

private fun buildMessageBody(
    message: AgentModelClient.ConversationMessage,
    content: String,
    reasoningLabel: String,
    toolCallsLabel: String,
): String = buildString {
    if (content.isNotBlank()) append(content)
    if (message.reasoningContent.isNotBlank()) {
        if (isNotEmpty()) append("\n\n")
        append('[').append(reasoningLabel).append("]\n")
        append(message.reasoningContent.trim())
    }
    if (message.toolCallsJson.isNotBlank()) {
        if (isNotEmpty()) append("\n\n")
        append('[').append(toolCallsLabel).append("]\n")
        append(message.toolCallsJson.trim())
    }
}

private fun extractPlainText(message: AgentModelClient.ConversationMessage): String {
    if (message.contentJson.isBlank()) return message.content
    val parsed = runCatching { JSONTokener(message.contentJson).nextValue() }.getOrNull()
        ?: return message.contentJson
    return when (parsed) {
        is JSONArray -> buildString {
            for (index in 0 until parsed.length()) {
                val item = parsed.optJSONObject(index) ?: continue
                if (item.optString("type") in setOf("text", "input_text")) {
                    if (isNotEmpty()) append('\n')
                    append(item.optString("text"))
                }
            }
        }
        is org.json.JSONObject -> parsed.optString("text", message.content)
        is String -> parsed
        else -> message.content
    }
}

/** 本地粗算：中日韩字符按一字一 token，其他字符按约四字符一 token。 */
private fun estimateTokens(text: String): Int {
    var cjk = 0
    var other = 0
    text.forEach { char ->
        if (char.code >= 0x2E80) cjk++ else other++
    }
    return cjk + (other + 3) / 4
}
