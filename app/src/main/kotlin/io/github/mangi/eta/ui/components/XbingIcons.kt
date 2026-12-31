package io.github.mangi.eta.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.VariableSymbolPainter
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter as MiuixRememberSymbolPainter

/** 全局图标统一使用最粗字重，接近实心填充的观感。 */
internal const val XBING_ICON_WEIGHT_SCALE = 1f

@Composable
internal fun rememberSymbolPainter(
    symbol: VariableSymbol,
    weight: Float = symbol.maxWeight,
    defaultSize: Dp = 24.dp,
): VariableSymbolPainter = MiuixRememberSymbolPainter(
    symbol = symbol,
    weight = weight,
    defaultSize = defaultSize,
)

@Composable
internal fun rememberSymbolPainter(
    symbol: VariableSymbol,
    weight: () -> Float,
    defaultSize: Dp = 24.dp,
): VariableSymbolPainter = MiuixRememberSymbolPainter(
    symbol = symbol,
    weight = { weight() * XBING_ICON_WEIGHT_SCALE },
    defaultSize = defaultSize,
)
