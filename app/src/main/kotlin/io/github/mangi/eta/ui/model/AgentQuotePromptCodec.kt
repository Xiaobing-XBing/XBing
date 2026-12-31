package io.github.mangi.eta.ui.model

import androidx.compose.runtime.Immutable

/** 一条被引用的消息快照，随用户输入一起发送和展示。 */
@Immutable
data class UserMessageQuoteUi(
    val messageId: String,
    val role: String,
    val text: String,
    val imageCount: Int = 0,
) {
    val hasImages: Boolean get() = imageCount > 0
}

/**
 * 把引用消息编码进用户消息正文，而不是新增数据库列。
 *
 * 这样引用内容会自然进入会话历史、排队消息、插话消息和编辑后的正文，
 * 重启后也能从消息原文还原，不需要迁移已有的会话数据。
 */
internal object AgentQuotePromptCodec {
    private const val START = "【XBing引用｜"
    private const val END = "【XBing引用结束】"
    private const val MAX_QUOTE_CHARS = 2000

    fun format(text: String, quote: UserMessageQuoteUi?): String {
        if (quote == null) return text
        val header = "$START${quote.role}｜${quote.messageId}｜${quote.imageCount}】"
        val quoted = quote.text.trim().let { value ->
            if (value.length > MAX_QUOTE_CHARS) value.take(MAX_QUOTE_CHARS) + "…" else value
        }
        return buildString {
            append(header).append('\n')
            if (quoted.isNotEmpty()) append(quoted).append('\n')
            append(END).append("\n\n")
            append(text)
        }
    }

    fun parse(text: String): Parsed? {
        if (!text.startsWith(START)) return null
        val headerEnd = text.indexOf('】', START.length)
        if (headerEnd < 0) return null
        val parts = text.substring(START.length, headerEnd).split('｜')
        if (parts.size != 3) return null
        val role = parts[0].trim()
        if (role != "assistant" && role != "user") return null
        val messageId = parts[1].trim()
        if (messageId.isEmpty()) return null
        val imageCount = parts[2].trim().toIntOrNull()?.coerceAtLeast(0) ?: return null
        val bodyStart = headerEnd + 1
        val endIndex = text.indexOf(END, bodyStart)
        if (endIndex < 0) return null
        val quoteText = text.substring(bodyStart, endIndex).trim('\n')
        val request = text.substring(endIndex + END.length).trimStart('\n').trimStart()
        return Parsed(
            quote = UserMessageQuoteUi(
                messageId = messageId,
                role = role,
                text = quoteText,
                imageCount = imageCount,
            ),
            request = request,
        )
    }

    data class Parsed(
        val quote: UserMessageQuoteUi,
        val request: String,
    )
}
