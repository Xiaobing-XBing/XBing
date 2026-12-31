package io.github.mangi.eta.ui.app

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.fastRoundToInt
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition

/**
 * Apple-like page motion: a short, critically damped spring instead of a fixed half-second tween.
 * The spring carries the edge-swipe release velocity while still settling without bounce.
 */
private val XbingNavMotion = NavMotion(
    commit = NavSettleSpec.Spring(
        dampingRatio = 1f,
        stiffness = 300f,
        clampOvershoot = true,
    ),
    cancel = NavSettleSpec.Spring(
        dampingRatio = 1f,
        stiffness = 300f,
        clampOvershoot = true,
    ),
    programmatic = NavSettleSpec.Spring(
        dampingRatio = 1f,
        stiffness = 280f,
        clampOvershoot = true,
    ),
)

// 保持根路由被覆盖页 alpha 恒为 1f（由 NavDisplayEffects.dimAmount 统一叠加黑幕压暗）：
// 若对含 LayerBackdrop + AGSL 渐进模糊的首页施加 0.9~1.0 alpha，转场结束拆除离屏层会导致深色侧栏颜色/亮度轻微闪跳。
internal val XbingRootSlideTransition: NavTransition = navGraphicsTransition(
    opaqueDepth = 1f,
    motion = XbingNavMotion,
) { scope ->
    val width = scope.layoutSize.width.toFloat()
    val d = scope.relativeDepth
    val rtl = scope.layoutDirection == LayoutDirection.Rtl
    if (d <= 0f) {
        translationX = ((if (rtl) -1f else 1f) * (-d).coerceIn(0f, 1f) * width).fastRoundToInt().toFloat()
    } else {
        translationX = (if (rtl) 1f else -1f) * d.coerceIn(0f, 1f) * width * 0.25f
    }
}

/** Same geometry as MiuixDefault, but with the app's faster spring settle for nested settings pages. */
internal val XbingDetailSlideTransition: NavTransition = navGraphicsTransition(
    opaqueDepth = 1f,
    motion = XbingNavMotion,
) { scope ->
    val width = scope.layoutSize.width.toFloat()
    val d = scope.relativeDepth
    val rtl = scope.layoutDirection == LayoutDirection.Rtl
    if (d <= 0f) {
        translationX = ((if (rtl) -1f else 1f) * (-d).coerceIn(0f, 1f) * width).fastRoundToInt().toFloat()
    } else {
        val covered = d.coerceIn(0f, 1f)
        translationX = (if (rtl) 1f else -1f) * covered * width * 0.25f
        alpha = 1f - 0.1f * covered
    }
}
