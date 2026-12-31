package io.github.mangi.eta.ui.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.mangi.eta.R
import kotlin.math.roundToInt

private const val SPLASH_CANVAS_WIDTH = 1080f
private const val SPLASH_CANVAS_HEIGHT = 2400f
private const val SPLASH_LOGO_CENTER_X = 540f
private const val SPLASH_LOGO_CENTER_Y = 1006f
private const val SPLASH_ANIMATION_MS = 1_000

/**
 * 启动页分层动画：背景、XB 标、主标题、副标题和底部字标依次进入。
 * 使用与旧启动图一致的 1080×2400 坐标，按 ContentScale.Crop 的方式铺满屏幕。
 */
@Composable
internal fun XbingStartupSplash(modifier: Modifier = Modifier) {
    val logo = ImageBitmap.imageResource(R.drawable.splash_xbing_logo)
    val wordmark = ImageBitmap.imageResource(R.drawable.splash_xbing_wordmark)
    val subtitle = ImageBitmap.imageResource(R.drawable.splash_xbing_subtitle)
    val bottom = ImageBitmap.imageResource(R.drawable.splash_xbing_bottom)
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = SPLASH_ANIMATION_MS,
                easing = LinearEasing,
            ),
        )
    }

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val p = progress.value
        val scale = maxOf(size.width / SPLASH_CANVAS_WIDTH, size.height / SPLASH_CANVAS_HEIGHT)
        val offsetX = (size.width - SPLASH_CANVAS_WIDTH * scale) / 2f
        val offsetY = (size.height - SPLASH_CANVAS_HEIGHT * scale) / 2f

        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFFFCFDFF),
                0.29f to Color(0xFFF8FCFF),
                0.54f to Color(0xFFF5FAFE),
                0.75f to Color(0xFFF4F9FF),
                1f to Color(0xFFEFF8FF),
            ),
        )

        fun drawCanvasImage(
            image: ImageBitmap,
            canvasX: Float,
            canvasY: Float,
            alpha: Float = 1f,
            translateY: Float = 0f,
        ) {
            if (alpha <= 0f) return
            drawImage(
                image = image,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(image.width, image.height),
                dstOffset = IntOffset(
                    (offsetX + canvasX * scale).roundToInt(),
                    (offsetY + (canvasY + translateY) * scale).roundToInt(),
                ),
                dstSize = IntSize(
                    (image.width * scale).roundToInt(),
                    (image.height * scale).roundToInt(),
                ),
                alpha = alpha.coerceIn(0f, 1f),
                filterQuality = FilterQuality.High,
            )
        }

        val logoAlpha = easeOut((p / 0.45f).coerceIn(0f, 1f))
        val logoScale = 0.94f + 0.06f * logoAlpha
        withTransform({
            scale(
                logoScale,
                logoScale,
                Offset(
                    offsetX + SPLASH_LOGO_CENTER_X * scale,
                    offsetY + SPLASH_LOGO_CENTER_Y * scale,
                ),
            )
        }) {
            drawCanvasImage(
                image = logo,
                canvasX = 0f,
                canvasY = 700f,
                alpha = logoAlpha,
            )
        }

        val wordmarkProgress = easeOut(((p - 0.22f) / 0.55f).coerceIn(0f, 1f))
        drawCanvasImage(
            image = wordmark,
            canvasX = 300f,
            canvasY = 1315f,
            alpha = wordmarkProgress,
            translateY = (1f - wordmarkProgress) * 22f,
        )
        val subtitleProgress = easeOut(((p - 0.35f) / 0.55f).coerceIn(0f, 1f))
        drawCanvasImage(
            image = subtitle,
            canvasX = 300f,
            canvasY = 1488f,
            alpha = subtitleProgress,
            translateY = (1f - subtitleProgress) * 16f,
        )
        val bottomProgress = easeOut(((p - 0.55f) / 0.45f).coerceIn(0f, 1f))
        drawCanvasImage(
            image = bottom,
            canvasX = 360f,
            canvasY = 2170f,
            alpha = bottomProgress,
        )
    }
}

private fun easeOut(value: Float): Float = 1f - (1f - value) * (1f - value) * (1f - value)
