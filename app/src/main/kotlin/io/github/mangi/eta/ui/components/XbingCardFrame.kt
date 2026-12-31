package io.github.mangi.eta.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Adds a fine tinted edge around a translucent card.
 *
 * 0.8 的白色方框来自阴影层和半透明卡片的叠加（内容后面会露出白色矩形）；
 * 这里不再叠加阴影，只保留细边框，卡片和内容在同一层干净绘制。
 */
internal fun Modifier.xbingCardFrame(
    borderColor: Color,
    cornerRadius: Dp = 26.dp,
): Modifier {
    return this
        .drawWithContent {
            drawContent()
            val stroke = 1.dp.toPx()
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius(cornerRadius.toPx() - stroke / 2f),
                style = Stroke(width = stroke),
            )
        }
}
