package com.xinxu.calendar.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xinxu.calendar.data.Palette
import com.xinxu.calendar.data.PaletteColor
import com.xinxu.calendar.ui.theme.contrastOn
import com.xinxu.calendar.ui.theme.currentColor
import com.xinxu.calendar.ui.theme.displayName

/** 一行六颗，两行正好十二色。 */
private const val DOTS_PER_ROW = 6

/** 选中时由圆鼓成圆角方块；这是蓝本里 31dp 色点的 11dp 圆角。 */
private val SELECTED_CORNER = 11.dp
private const val SELECTED_SCALE = 1.035f

/**
 * 十二色取色盘（月帖版）。
 *
 * 色盘从纸外托盘里直接摊开：没涂色时只有十二颗圆点，涂了色以后托盘自己多出一行
 * 「色点 + 名字」。选中一颗时它会鼓一点、圆变方，外面套一圈底色缝和一圈墨环，
 * 里面浮出一个勾 —— 不靠文字标签也能一眼看出选了哪些。颜色本身来自
 * [currentColor]（含用户改过的色板），十二色之外的一切都不在这里改。
 *
 * @param onDotBounds 色点自身的 root 坐标，色点飞行动画从这里起飞。
 * @param ringGapColor 选中态墨环和色点之间那条「缝」的颜色。蓝本里它等于托盘底色。
 */
@Composable
fun ColorPicker(
    selectedIds: List<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    onDotBounds: ((String, Rect) -> Unit)? = null,
    dotSize: Dp = 31.dp,
    rowSpacing: Dp = 7.dp,
    columnSpacing: Dp = 2.dp,
    ringGapColor: Color = MaterialTheme.colorScheme.surface,
) {
    val rows = Palette.colors.chunked(DOTS_PER_ROW)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(rowSpacing),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(columnSpacing),
            ) {
                row.forEach { color ->
                    ColorSwatch(
                        color = color,
                        selected = color.id in selectedIds,
                        dotSize = dotSize,
                        ringGapColor = ringGapColor,
                        onClick = { onToggle(color.id) },
                        onBounds = onDotBounds,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: PaletteColor,
    selected: Boolean,
    dotSize: Dp,
    ringGapColor: Color,
    onClick: () -> Unit,
    onBounds: ((String, Rect) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val fill = color.currentColor()
    val name = color.displayName()
    val ink = MaterialTheme.colorScheme.onSurface
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val corner by animateDpAsState(
        targetValue = if (selected) SELECTED_CORNER else dotSize / 2,
        animationSpec = tween(240),
        label = "swatchCorner",
    )
    val selectedScale by animateFloatAsState(
        targetValue = if (selected) SELECTED_SCALE else 1f,
        animationSpec = tween(200),
        label = "swatchScale",
    )
    val lift by animateDpAsState(
        targetValue = if (selected) (-1).dp else 0.dp,
        animationSpec = tween(200),
        label = "swatchLift",
    )
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = tween(120),
        label = "swatchPress",
    )
    val check by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(190),
        label = "swatchCheck",
    )

    // 触碰区就是一整列；视觉点仍只有 dotSize，不随选中放大尺寸，避免相邻点被挤走。
    Box(
        modifier = modifier
            .height(dotSize + 2.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .semantics {
                contentDescription = "$name，${color.meaning}${if (selected) "，已选" else ""}"
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .onGloballyPositioned { coords -> onBounds?.invoke(color.id, coords.boundsInRoot()) }
                .graphicsLayer {
                    val s = selectedScale * press
                    scaleX = s
                    scaleY = s
                    translationY = lift.toPx()
                }
                // 墨环和底色缝先画，再裁剪上色。画在 clip 之外，才不会被自己的圆角裁掉。
                .drawBehind {
                    if (selected) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val baseHalf = size.minDimension / 2f
                        val gap = 2.dp.toPx()
                        val ring = 1.6.dp.toPx()
                        val outer = baseHalf + gap + ring
                        drawRoundRect(
                            color = ink,
                            topLeft = Offset(center.x - outer, center.y - outer),
                            size = Size(outer * 2f, outer * 2f),
                            cornerRadius = CornerRadius(corner.toPx() + gap + ring),
                        )
                        val inner = baseHalf + gap
                        drawRoundRect(
                            color = ringGapColor,
                            topLeft = Offset(center.x - inner, center.y - inner),
                            size = Size(inner * 2f, inner * 2f),
                            cornerRadius = CornerRadius(corner.toPx() + gap),
                        )
                    }
                }
                .clip(RoundedCornerShape(corner))
                .background(fill),
            contentAlignment = Alignment.Center,
        ) {
            CheckMark(
                color = contrastOn(fill),
                markSize = dotSize * 0.48f,
                modifier = Modifier.graphicsLayer {
                    alpha = check
                    val s = 0.55f + 0.45f * check
                    scaleX = s
                    scaleY = s
                },
            )
        }
    }
}

@Composable
private fun CheckMark(
    color: Color,
    modifier: Modifier = Modifier,
    markSize: Dp = 15.dp,
) {
    Canvas(modifier = modifier.size(markSize)) {
        val w = size.width
        val h = size.height
        drawPath(
            path = Path().apply {
                moveTo(w * 0.21f, h * 0.53f)
                lineTo(w * 0.39f, h * 0.70f)
                lineTo(w * 0.79f, h * 0.28f)
            },
            color = color,
            style = Stroke(
                width = w * 0.13f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}
