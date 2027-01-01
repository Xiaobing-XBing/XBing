package io.github.mangi.eta.ui.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.defaultTextStyles

/** XBing 的唯一品牌色板，所有页面都从这里取用同一套蓝紫/薰衣草视觉语言。 */
internal object XbingPalette {
    val Ink = Color(0xFF06031A)
    val Ocean = Color(0xFF0C0924)
    val MidOcean = Color(0xFF141033)
    val DeepLine = Color(0xFF2A2252)
    val Cyan = Color(0xFF6FE4FF)
    val CyanStrong = Color(0xFF22C7E8)
    val CyanDeep = Color(0xFF0A7C9B)
    val Ice = Color(0xFFF3EEFF)
    val Violet = Color(0xFF9E8CFF)
    val Rose = Color(0xFFFF6B95)
    val Mint = Color(0xFF4FE0B2)
    val LightPage = Color(0xFFF5F1FF)
    val LightCard = Color(0xFFFFFFFF)
    val LightLine = Color(0xFFDAD2F0)
}

/** 页面渐变最顶部的颜色；顶栏遮罩复用它，避免出现色差和硬边。 */
internal fun xbingPageTopColor(isDark: Boolean): Color =
    if (isDark) Color(0xFF1A1236) else Color(0xFFEFE9FF)

/** 所有页面的共用背景：顶部一抹薰衣草紫，向下沉入深蓝紫/淡紫。 */
internal fun xbingPageBackground(isDark: Boolean): Brush = if (isDark) {
    Brush.verticalGradient(
        colorStops = arrayOf(
            0f to xbingPageTopColor(true),
            0.34f to XbingPalette.Ocean,
            0.70f to Color(0xFF080615),
            1f to XbingPalette.Ink,
        ),
    )
} else {
    Brush.verticalGradient(
        colorStops = arrayOf(
            0f to xbingPageTopColor(false),
            0.34f to Color(0xFFF7F3FF),
            0.70f to Color(0xFFFCFAFF),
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
 * 用深蓝紫与薰衣草紫覆盖 Miuix 的默认配色，同时保留错误色，保证危险操作的语义不被品牌化吞掉。
 * 浅色仍保持高可读性的淡紫白底色，不再沿用系统默认的灰白。
 */
internal fun Colors.asXbingColors(isDark: Boolean): Colors {
    val errorColors = this
    val primaryColor = if (isDark) Color(0xFFB9A6FF) else Color(0xFF6D4DF5)
    val onPrimaryColor = if (isDark) Color(0xFF2A1166) else Color.White
    val secondaryColor = if (isDark) Color(0xFF675986) else Color(0xFFC8BDE5)
    val onSecondaryColor = if (isDark) Color(0xFFF4EEFF) else Color.White
    return if (isDark) {
        copy(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryVariant = Color(0xFF8E77F0),
            onPrimaryVariant = Color(0xFFE9E0FF),
            primaryContainer = Color(0xFF2C1C5A),
            onPrimaryContainer = Color(0xFFE7DEFF),
            secondary = secondaryColor,
            onSecondary = onSecondaryColor,
            secondaryVariant = primaryColor,
            onSecondaryVariant = onPrimaryColor,
            disabledSecondary = secondaryColor.copy(alpha = 0.35f),
            disabledOnSecondary = onSecondaryColor.copy(alpha = 0.55f),
            disabledSecondaryVariant = primaryColor.copy(alpha = 0.40f),
            disabledOnSecondaryVariant = onPrimaryColor.copy(alpha = 0.60f),
            secondaryContainer = Color(0xFF1B1430),
            onSecondaryContainer = Color(0xFFE4DCF8),
            secondaryContainerVariant = Color(0xFF241B3D),
            onSecondaryContainerVariant = Color(0xFFCFC2E8),
            disabledPrimary = primaryColor.copy(alpha = 0.35f),
            disabledOnPrimary = onPrimaryColor.copy(alpha = 0.55f),
            disabledPrimaryButton = primaryColor.copy(alpha = 0.40f),
            disabledOnPrimaryButton = onPrimaryColor.copy(alpha = 0.60f),
            disabledPrimarySlider = primaryColor.copy(alpha = 0.35f),
            tertiaryContainer = Color(0xFF3A162B),
            onTertiaryContainer = Color(0xFFFFC1D9),
            tertiaryContainerVariant = Color(0xFF201833),
            background = Color(0xFF0B0820),
            onBackground = Color(0xFFF3EEFF),
            onBackgroundVariant = Color(0xFFB7AAD2),
            surface = Color(0xFF0F0B26),
            onSurface = Color(0xFFF8F4FF),
            surfaceVariant = Color(0xFF18112F),
            onSurfaceSecondary = Color(0xFFE0D8F2),
            onSurfaceVariantSummary = Color(0xFFB7AAD2),
            onSurfaceVariantActions = Color(0xFF9F92BF),
            disabledOnSurface = Color(0xFF6C6288),
            surfaceContainer = Color(0xFF150E2B),
            onSurfaceContainer = Color(0xFFF2ECFF),
            onSurfaceContainerVariant = Color(0xFFADA2C5),
            surfaceContainerHigh = Color(0xFF1F1739),
            onSurfaceContainerHigh = Color(0xFFE4DDF6),
            surfaceContainerHighest = Color(0xFF291F48),
            onSurfaceContainerHighest = Color(0xFFEDE6FB),
            outline = Color(0xFF4D406E),
            dividerLine = Color(0xFF382C56),
            windowDimming = Color.Black.copy(alpha = 0.68f),
            sliderKeyPoint = Color(0x4DB7A6FF),
            sliderKeyPointForeground = Color(0xFFC2B0FF),
            sliderBackground = Color(0x26C7B6FF),
            error = errorColors.error,
            onError = errorColors.onError,
            errorContainer = errorColors.errorContainer,
            onErrorContainer = errorColors.onErrorContainer,
        )
    } else {
        copy(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryVariant = Color(0xFF5636DB),
            onPrimaryVariant = Color(0xFFEFEAFF),
            primaryContainer = Color(0xFFE6DEFF),
            onPrimaryContainer = Color(0xFF301A70),
            secondary = secondaryColor,
            onSecondary = onSecondaryColor,
            secondaryVariant = primaryColor,
            onSecondaryVariant = onPrimaryColor,
            disabledSecondary = secondaryColor.copy(alpha = 0.35f),
            disabledOnSecondary = onSecondaryColor.copy(alpha = 0.55f),
            disabledSecondaryVariant = primaryColor.copy(alpha = 0.40f),
            disabledOnSecondaryVariant = onPrimaryColor.copy(alpha = 0.60f),
            secondaryContainer = Color(0xFFEDE7FB),
            onSecondaryContainer = Color(0xFF332356),
            secondaryContainerVariant = Color(0xFFE0D7F5),
            onSecondaryContainerVariant = Color(0xFF473866),
            disabledPrimary = primaryColor.copy(alpha = 0.35f),
            disabledOnPrimary = onPrimaryColor.copy(alpha = 0.55f),
            disabledPrimaryButton = primaryColor.copy(alpha = 0.40f),
            disabledOnPrimaryButton = onPrimaryColor.copy(alpha = 0.60f),
            disabledPrimarySlider = primaryColor.copy(alpha = 0.35f),
            tertiaryContainer = Color(0xFFFFE4EE),
            onTertiaryContainer = Color(0xFF7D174F),
            tertiaryContainerVariant = Color(0xFFFFF0F6),
            background = Color(0xFFF5F1FF),
            onBackground = Color(0xFF17112B),
            onBackgroundVariant = Color(0xFF665B81),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF17112B),
            surfaceVariant = Color(0xFFEEE8FC),
            onSurfaceSecondary = Color(0xFF3E335B),
            onSurfaceVariantSummary = Color(0xFF6D6189),
            onSurfaceVariantActions = Color(0xFF9589AF),
            disabledOnSurface = Color(0xFFB1A6C9),
            surfaceContainer = Color.White,
            onSurfaceContainer = Color(0xFF17112B),
            onSurfaceContainerVariant = Color(0xFF6F638B),
            surfaceContainerHigh = Color(0xFFEFE9FF),
            onSurfaceContainerHigh = Color(0xFF5C517A),
            surfaceContainerHighest = Color(0xFFE8E0FC),
            onSurfaceContainerHighest = Color(0xFF2C2248),
            outline = Color(0xFFD6CDEE),
            dividerLine = Color(0xFFE6E0F7),
            windowDimming = Color(0xFF120822).copy(alpha = 0.38f),
            sliderKeyPoint = Color(0x4D6A5A9E),
            sliderKeyPointForeground = Color(0xFF6D4DF5),
            sliderBackground = Color(0x1A6D4DF5),
            error = errorColors.error,
            onError = errorColors.onError,
            errorContainer = errorColors.errorContainer,
            onErrorContainer = errorColors.onErrorContainer,
        )
    }
}
