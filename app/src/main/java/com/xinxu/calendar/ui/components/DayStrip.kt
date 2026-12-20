package com.xinxu.calendar.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 蓝本的三档宽度：没涂色一小节 / 涂了色 / 涂了色且这一天被选中。 */
private val EMPTY_WIDTH = 8.dp
private val COLORED_WIDTH = 24.dp
private val COLORED_WIDTH_SELECTED = 36.dp

/**
 * 日期底下那条小横条（月帖版）。
 *
 * 没涂色：一条短短的淡色小节；涂了色：按选择顺序等分切段；选中这一天时，
 * 有色的横条变宽到 36dp。宽度动画沿用蓝本的 220ms ease，颜色与分段本身不动。
 * 空色条的颜色由页面按「纸 + 墨」算出来，不从十二色里借。
 */
@Composable
fun DayStrip(
    colors: List<Color>,
    selected: Boolean,
    modifier: Modifier = Modifier,
    emptyColor: Color = androidx.compose.ui.graphics.lerp(
        MaterialTheme.colorScheme.background,
        MaterialTheme.colorScheme.onSurface,
        0.10f,
    ),
    height: Dp = 4.dp,
) {
    val width by animateDpAsState(
        targetValue = when {
            colors.isEmpty() -> EMPTY_WIDTH
            selected -> COLORED_WIDTH_SELECTED
            else -> COLORED_WIDTH
        },
        animationSpec = tween(
            durationMillis = 220,
            easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f),
        ),
        label = "stripWidth",
    )
    Box(
        modifier = modifier.fillMaxWidth().height(height),
        contentAlignment = Alignment.Center,
    ) {
        val palette = colors
        Box(
            modifier = Modifier
                .size(width = width, height = height)
                .drawBehind {
                    val radius = size.height / 2f
                    val corner = CornerRadius(radius)
                    if (palette.isEmpty()) {
                        drawRoundRect(color = emptyColor, cornerRadius = corner)
                    } else {
                        val round = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    Rect(Offset.Zero, Size(size.width, size.height)),
                                    corner,
                                ),
                            )
                        }
                        clipPath(round) {
                            val segment = size.width / palette.size
                            palette.forEachIndexed { index, color ->
                                drawRect(
                                    color = color,
                                    topLeft = Offset(index * segment, 0f),
                                    size = Size(segment, size.height),
                                )
                            }
                        }
                    }
                },
        )
    }
}
