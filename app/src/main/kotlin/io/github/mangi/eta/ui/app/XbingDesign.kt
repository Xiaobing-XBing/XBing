package io.github.mangi.eta.ui.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.defaultTextStyles

/** XBing 0.4 的唯一品牌色板，所有页面都从这里取用同一套深海/冰蓝视觉语言。 */
internal object XbingPalette {
    val Ink = Color(0xFF030812)
    val Ocean = Color(0xFF06101F)
    val MidOcean = Color(0xFF0A1A2D)
    val DeepLine = Color(0xFF1D3552)
    val Cyan = Color(0xFF6FE4FF)
    val CyanStrong = Color(0xFF22C7E8)
    val CyanDeep = Color(0xFF0A7C9B)
    val Ice = Color(0xFFEAF7FF)
    val Violet = Color(0xFF8C7DFF)
    val Rose = Color(0xFFFF6B95)
    val Mint = Color(0xFF4FE0B2)
    val LightPage = Color(0xFFEEF5FF)
    val LightCard = Color(0xFFFFFFFF)
    val LightLine = Color(0xFFC8D8EC)
}

/** 页面渐变最顶部的颜色；顶栏遮罩复用它，避免出现色差和硬边。 */
internal fun xbingPageTopColor(isDark: Boolean): Color =
    if (isDark) Color(0xFF0B1F36) else Color(0xFFE7F1FF)

/** 所有页面的共用背景：顶部一抹电光青，向下沉入深海蓝/冰蓝。 */
internal fun xbingPageBackground(isDark: Boolean): Brush = if (isDark) {
    Brush.verticalGradient(
        colorStops = arrayOf(
            0f to xbingPageTopColor(true),
            0.34f to XbingPalette.Ocean,
            0.70f to Color(0xFF040B15),
            1f to XbingPalette.Ink,
        ),
    )
} else {
    Brush.verticalGradient(
        colorStops = arrayOf(
            0f to xbingPageTopColor(false),
            0.34f to Color(0xFFF4F9FF),
            0.70f to Color(0xFFFBFCFF),
            1f to Color(0xFFFFFFFF),
        ),
    )
}

/**
 * 重新设定 Miuix 的字号、字重、行高和字距，让标题更紧凑、正文更易读、按钮更有重量。
 * 使用系统无衬线字体，中文由系统完整回退，不额外膨胀安装包。
 */
internal val XbingTextStyles = defaultTextStyles(
    main = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 17.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.1.sp,
    ),
    paragraph = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.1.sp,
    ),
    body1 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
    ),
    body2 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp,
    ),
    button = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.25.sp,
    ),
    footnote1 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp,
    ),
    footnote2 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
    ),
    headline1 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = -0.1.sp,
    ),
    headline2 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = -0.05.sp,
    ),
    subtitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.2.sp,
    ),
    title1 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = -0.9.sp,
    ),
    title2 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.7).sp,
    ),
    title3 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.35).sp,
    ),
    title4 = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.15).sp,
    ),
)

/**
 * 用深海蓝与电光青覆盖 Miuix 的默认配色，同时保留错误色，保证危险操作的语义不被品牌化吞掉。
 * 浅色仍保持高可读性的冷白冰蓝底色，不再沿用系统默认的灰白。
 */
internal fun Colors.asXbingColors(isDark: Boolean): Colors {
    val errorColors = this
    val primaryColor = if (isDark) Color(0xFF6FE4FF) else Color(0xFF1677FF)
    val onPrimaryColor = if (isDark) Color(0xFF003442) else Color.White
    val secondaryColor = if (isDark) Color(0xFF4A5E78) else Color(0xFFC3D2E5)
    val onSecondaryColor = if (isDark) Color(0xFFF2F8FF) else Color.White
    return if (isDark) {
        copy(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryVariant = Color(0xFF2FAFC9),
            onPrimaryVariant = Color(0xFFBFF8FF),
            primaryContainer = Color(0xFF0B4A5D),
            onPrimaryContainer = Color(0xFFC2F7FF),
            secondary = secondaryColor,
            onSecondary = onSecondaryColor,
            secondaryVariant = primaryColor,
            onSecondaryVariant = onPrimaryColor,
            disabledSecondary = secondaryColor.copy(alpha = 0.35f),
            disabledOnSecondary = onSecondaryColor.copy(alpha = 0.55f),
            disabledSecondaryVariant = primaryColor.copy(alpha = 0.40f),
            disabledOnSecondaryVariant = onPrimaryColor.copy(alpha = 0.60f),
            secondaryContainer = Color(0xFF152334),
            onSecondaryContainer = Color(0xFFD8E5F4),
            secondaryContainerVariant = Color(0xFF1E3046),
            onSecondaryContainerVariant = Color(0xFFBED1E4),
            disabledPrimary = primaryColor.copy(alpha = 0.35f),
            disabledOnPrimary = onPrimaryColor.copy(alpha = 0.55f),
            disabledPrimaryButton = primaryColor.copy(alpha = 0.40f),
            disabledOnPrimaryButton = onPrimaryColor.copy(alpha = 0.60f),
            disabledPrimarySlider = primaryColor.copy(alpha = 0.35f),
            tertiaryContainer = Color(0xFF3A162B),
            onTertiaryContainer = Color(0xFFFFC1D9),
            tertiaryContainerVariant = Color(0xFF241C32),
            background = Color(0xFF06101F),
            onBackground = Color(0xFFEAF6FF),
            onBackgroundVariant = Color(0xFFA3C0DC),
            surface = Color(0xFF081A2B),
            onSurface = Color(0xFFF0FAFF),
            surfaceVariant = Color(0xFF102338),
            onSurfaceSecondary = Color(0xFFD8E9F8),
            onSurfaceVariantSummary = Color(0xFFA9C1DA),
            onSurfaceVariantActions = Color(0xFF8FACC8),
            disabledOnSurface = Color(0xFF607F9F),
            surfaceContainer = Color(0xFF0E2035),
            onSurfaceContainer = Color(0xFFEEF8FF),
            onSurfaceContainerVariant = Color(0xFFA0B9D4),
            surfaceContainerHigh = Color(0xFF162D4A),
            onSurfaceContainerHigh = Color(0xFFD9E8F6),
            surfaceContainerHighest = Color(0xFF1E3C5F),
            onSurfaceContainerHighest = Color(0xFFE8F2FB),
            outline = Color(0xFF3E5F84),
            dividerLine = Color(0xFF2B4867),
            windowDimming = Color.Black.copy(alpha = 0.68f),
            sliderKeyPoint = Color(0x4D8AB6D6),
            sliderKeyPointForeground = Color(0xFF6FE4FF),
            sliderBackground = Color(0x26BFE9FF),
            error = errorColors.error,
            onError = errorColors.onError,
            errorContainer = errorColors.errorContainer,
            onErrorContainer = errorColors.onErrorContainer,
        )
    } else {
        copy(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryVariant = Color(0xFF0E5FD8),
            onPrimaryVariant = Color(0xFFE8F2FF),
            primaryContainer = Color(0xFFDCEAFF),
            onPrimaryContainer = Color(0xFF12365F),
            secondary = secondaryColor,
            onSecondary = onSecondaryColor,
            secondaryVariant = primaryColor,
            onSecondaryVariant = onPrimaryColor,
            disabledSecondary = secondaryColor.copy(alpha = 0.35f),
            disabledOnSecondary = onSecondaryColor.copy(alpha = 0.55f),
            disabledSecondaryVariant = primaryColor.copy(alpha = 0.40f),
            disabledOnSecondaryVariant = onPrimaryColor.copy(alpha = 0.60f),
            secondaryContainer = Color(0xFFE6EEF9),
            onSecondaryContainer = Color(0xFF24364D),
            secondaryContainerVariant = Color(0xFFD7E3F2),
            onSecondaryContainerVariant = Color(0xFF40536B),
            disabledPrimary = primaryColor.copy(alpha = 0.35f),
            disabledOnPrimary = onPrimaryColor.copy(alpha = 0.55f),
            disabledPrimaryButton = primaryColor.copy(alpha = 0.40f),
            disabledOnPrimaryButton = onPrimaryColor.copy(alpha = 0.60f),
            disabledPrimarySlider = primaryColor.copy(alpha = 0.35f),
            tertiaryContainer = Color(0xFFFFE4EE),
            onTertiaryContainer = Color(0xFF7D174F),
            tertiaryContainerVariant = Color(0xFFFFF0F6),
            background = Color(0xFFF1F7FF),
            onBackground = Color(0xFF0B1B2B),
            onBackgroundVariant = Color(0xFF56708D),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0B1B2B),
            surfaceVariant = Color(0xFFE9F1FE),
            onSurfaceSecondary = Color(0xFF30475F),
            onSurfaceVariantSummary = Color(0xFF5A718B),
            onSurfaceVariantActions = Color(0xFF788FA8),
            disabledOnSurface = Color(0xFFA7BCD3),
            surfaceContainer = Color.White,
            onSurfaceContainer = Color(0xFF0B1B2B),
            onSurfaceContainerVariant = Color(0xFF667E96),
            surfaceContainerHigh = Color(0xFFEAF2FF),
            onSurfaceContainerHigh = Color(0xFF57708A),
            surfaceContainerHighest = Color(0xFFDFEAFB),
            onSurfaceContainerHighest = Color(0xFF1E344A),
            outline = Color(0xFFC7D8EE),
            dividerLine = Color(0xFFDCE7F5),
            windowDimming = Color(0xFF00111F).copy(alpha = 0.38f),
            sliderKeyPoint = Color(0x4D668CAA),
            sliderKeyPointForeground = Color(0xFF1677FF),
            sliderBackground = Color(0x1A1677FF),
            error = errorColors.error,
            onError = errorColors.onError,
            errorContainer = errorColors.errorContainer,
            onErrorContainer = errorColors.onErrorContainer,
        )
    }
}
