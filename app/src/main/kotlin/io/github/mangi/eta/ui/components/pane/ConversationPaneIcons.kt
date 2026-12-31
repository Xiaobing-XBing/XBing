package io.github.mangi.eta.ui.components.pane

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 侧边栏专用品牌矢量标识；功能与操作图标统一复用 `MiuixIcons.Symbol`。
 */
internal object ConversationPaneIcons {
    /**
     * XBing 品牌几何标识：将 X（小）与 B（丙）以连线字体组合在 24dp 视口内。
     */
    val BrandXbing: ImageVector by lazy {
        ImageVector.Builder(
            name = "PaneBrandXbing",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // X 的两笔
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.5f, 5.4f)
                lineTo(10.1f, 18.6f)
                moveTo(10.1f, 5.4f)
                lineTo(3.5f, 18.6f)
            }
            // B 的竖笔与上下两碗
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(13.0f, 5.4f)
                lineTo(13.0f, 18.6f)
                moveTo(13.0f, 5.4f)
                lineTo(17.0f, 5.4f)
                curveTo(20.1f, 5.4f, 20.1f, 11.3f, 17.0f, 11.3f)
                lineTo(13.0f, 11.3f)
                moveTo(17.0f, 11.3f)
                curveTo(20.7f, 11.3f, 20.7f, 18.6f, 17.0f, 18.6f)
                lineTo(13.0f, 18.6f)
            }
        }.build()
    }
}
