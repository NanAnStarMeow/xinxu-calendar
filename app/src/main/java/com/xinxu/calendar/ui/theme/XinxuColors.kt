package com.xinxu.calendar.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 项目自己的语义色 token，不占用 M3 ColorScheme 的标准角色名。
 *
 * 目前只有面板/卡片用的抬升表面：M3 的 surfaceContainerLowest 在浅色里是最浅一档，
 * 但在深色里是最深一档，不能跨明暗直接拿来当卡片色。所以按明暗分别取容器：
 * 浅色 surfaceContainerLowest，深色 surfaceContainerLow。
 */
@Immutable
data class XinxuExtraColors(
    val panelContainer: Color,
)

val LocalXinxuColors = staticCompositionLocalOf { XinxuExtraColors(Color.Unspecified) }

val ColorScheme.panelContainer: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalXinxuColors.current.panelContainer
