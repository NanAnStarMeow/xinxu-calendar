package com.xinxu.calendar.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xinxu.calendar.data.Palette
import com.xinxu.calendar.data.PaletteColor
import com.xinxu.calendar.ui.motion.XinxuMotion
import com.xinxu.calendar.ui.theme.contrastOn
import com.xinxu.calendar.ui.theme.currentColor

/** 一行放几个。6 × 2 = 12，正好一整块色板，不需要滚动 —— 滚动就违背"三步内记完"了。 */
private const val DOTS_PER_ROW = 6

/**
 * 色点的**布局尺寸**。
 *
 * 选中时视觉上会放大到 43dp，但布局尺寸恒定 38dp —— 靠 `graphicsLayer` 缩放，
 * 不改 `size()`。改了的话整行其它色点会被挤走，一次点击让整块面板跳一下，比不做动画更糟。
 *
 * 2026-12-01：改成 [ColorPicker] 的参数默认值 —— 小屏 / 小窗 / 大字号把高度吃紧时，
 * 面板要能把它缩到 30dp 换空间。
 */
private val DOT_SIZE = 38.dp

/**
 * 色点**触摸区**的高度下限。
 *
 * 2026-12-07：视觉点会跟着 [ColorPicker] 的 `dotSize` 一路缩到 26dp，但手指尺寸不会缩。
 * 所以点缩、触摸区不缩：每颗点外面套一个至少 44dp 高的透明容器，点击落在容器上。
 * 44dp 和「轻简」的铅笔按钮（[com.xinxu.calendar.ui.calendar] 里的 `LegacyNoteButton`）同档；
 * 宽度由 6 列均分，常规窗口每列 ≥ 48dp，两项合起来达到可点尺寸。
 */
private val MIN_TOUCH_SIZE = 44.dp

/** 选中时的视觉缩放。38 × 1.08 ≈ 41dp。 */
// 2026-11-29：从 1.12 收到 1.08。外框从圆改成方之后，四个角会实实在在顶到相邻的
// 方框上（圆形的角是空的，不会碰），108% 刚好给上下、左右各留 3~4dp 的缝。
private const val DOT_SELECTED_SCALE = 1.08f

/** 选中态外圈：缝宽 / 环宽按 dotSize 的比例（原来是写死的 2dp / 1.5dp，对应 38dp 的点）。 */
private const val RING_GAP_FRACTION = 2f / 38f
private const val RING_WIDTH_FRACTION = 1.5f / 38f

/** 未选中是圆（半径 = 边长一半），选中变成圆角方块（≈ 边长的 0.34）。 */
private const val CIRCLE_FRACTION = 0.5f
private const val SQUARE_CORNER_FRACTION = 0.34f

/**
 * 十二色常驻取色面板。
 *
 * **它不是弹窗、不是抽屉，就一直摊在这里。** 计划里那条设计红线写的是
 * "打开 App → 点今天 → 点颜色，没有保存按钮，目标 3 秒"。要是每次涂色都得先点开一个面板，
 * 就成了四步，而且每天都要重复一次"打开-选择-关闭"这种纯仪式感的动作。
 *
 * 不做文字标签：颜色是给人**认**的，不是给人读的。选了之后下方卡片会写出颜色的名字，
 * 第一次不认识、第二次就认识了。真写 12 个标签，这块面板会高一倍、也更像一张表单。
 *
 * ## 2026-11-26：形状跟着状态走
 *
 * 选中时圆点会"鼓"出来、并从圆变成圆角方块，外面套两道环（底色 + 主题色），勾淡入。
 * 形状本身在说话：**圆的是「可选」，方的是「已经选上」** —— 比只加一圈描边清楚得多。
 *
 * @param onDotBounds 色点在屏幕上的位置（root 坐标）。涂色时的"飞行点"要从这里起飞，
 *   所以由外面拿走去算起点。传 null 就不测。
 * @param dotSize 色点的**视觉**直径。默认 38dp；小窗下方由调用方按比例缩到 26–30dp。
 * @param rowSpacing 两行色点之间的**视觉**间距（不是布局间距：布局间距会扣掉触摸区
 *   多出来的那截留白，让视觉间距仍然等于传进来的值）。默认 16dp。
 */
@Composable
fun ColorPicker(
    selectedIds: List<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    onDotBounds: ((String, Rect) -> Unit)? = null,
    dotSize: Dp = DOT_SIZE,
    rowSpacing: Dp = 16.dp,
) {
    val rows = Palette.colors.chunked(DOTS_PER_ROW)

    // 触摸区比视觉点大出来的那截留白，要从行距里扣回去 —— 否则点一缩、间距反而更松，
    // 色盘看着"更空"而不是"更小"。扣到 0 为止。
    val touchSize = maxOf(dotSize, MIN_TOUCH_SIZE)
    val touchBleed = touchSize - dotSize
    val layoutGap = (rowSpacing - touchBleed).coerceAtLeast(0.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        // 2026-11-29：两行间距 8 → 16dp。选中态的外框是方形，上下相邻两个都选中时
        // 方框会沿直边相撞；圆形时角是空的，8dp 才够。
        // 2026-12-07：布局间距换成 `layoutGap`，保证**视觉**间距仍是 `rowSpacing`。
        verticalArrangement = Arrangement.spacedBy(layoutGap),
    ) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { color ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        ColorDot(
                            color = color,
                            selected = color.id in selectedIds,
                            dotSize = dotSize,
                            touchSize = touchSize,
                            onClick = { onToggle(color.id) },
                            onBounds = onDotBounds,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorDot(
    color: PaletteColor,
    selected: Boolean,
    dotSize: Dp,
    touchSize: Dp,
    onClick: () -> Unit,
    onBounds: ((String, Rect) -> Unit)? = null,
) {
    val fill = color.currentColor()
    val scheme = MaterialTheme.colorScheme

    val scale by animateFloatAsState(
        targetValue = if (selected) DOT_SELECTED_SCALE else 1f,
        animationSpec = XinxuMotion.spatial(),
        label = "dotScale",
    )
    val cornerTarget = if (selected) dotSize * SQUARE_CORNER_FRACTION else dotSize * CIRCLE_FRACTION
    val corner: Dp by animateDpAsState(
        targetValue = cornerTarget,
        animationSpec = XinxuMotion.spatial(),
        label = "dotCorner",
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = XinxuMotion.effects(),
        label = "dotCheck",
    )

    // 按下去的那一下要**立刻**有反应，这一层比选中动画快、幅度也小。
    // 关掉默认 indication 自己管 —— 默认涟漪是矩形边界的，和这里的圆角形状对不齐。
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = XinxuMotion.spatial(),
        label = "dotPress",
    )

    // 外层是**透明触摸区**（至少 44dp），内层才是视觉点。点缩到 30dp 时手指仍然点得到；
    // 绘制、选中动画、飞行点起点全在内层，跟着 dotSize 一起缩，不受触摸区影响。
    Box(
        modifier = Modifier
            .size(touchSize)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .onGloballyPositioned { coords -> onBounds?.invoke(color.id, coords.boundsInRoot()) }
                .graphicsLayer {
                    val s = scale * pressScale
                    scaleX = s
                    scaleY = s
                }
                // 两道环必须画在 clip **之前**：它在裁剪层外面，才不会被自己的圆角裁掉。
                //
                // 2026-11-29：外框从圆改成**圆角方形**，和里面那块"已经选上"的方形对齐
                // （用户拿 P1/P2 指出的：里面方、外面圆，两种形状在说话）。圆角跟着
                // `corner` 一起动画，所以从圆变方的过程里内外始终是同一个形状。
                //
                // 2026-12-07：缝宽 / 环宽从写死的 2dp / 1.5dp 改成按 dotSize 的比例
                // （2/38、1.5/38）—— 点缩到 30dp 时，写死的 2dp 缝会显得又粗又笨。
                .drawBehind {
                    if (selected) {
                        val r = size.minDimension / 2f
                        val gap = dotSize * RING_GAP_FRACTION
                        val ringWidth = dotSize * RING_WIDTH_FRACTION
                        val gapPx = gap.toPx()
                        val ringWidthPx = ringWidth.toPx()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        // 内圈是"缝"（底色），外圈是主题色；两个 rect 各自往外挪，和原来的双圆环同构。
                        fun ring(half: Float, cornerRadius: Float, color: Color, width: Float) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(center.x - half, center.y - half),
                                size = Size(half * 2, half * 2),
                                cornerRadius = CornerRadius(cornerRadius),
                                style = Stroke(width = width),
                            )
                        }
                        ring(
                            half = r + gapPx,
                            cornerRadius = corner.toPx() + gapPx,
                            color = scheme.surface,
                            width = gapPx,
                        )
                        ring(
                            half = r + gapPx + ringWidthPx,
                            cornerRadius = corner.toPx() + gapPx + ringWidthPx,
                            color = scheme.primary,
                            width = ringWidthPx,
                        )
                    }
                }
                .clip(RoundedCornerShape(corner))
                .background(fill),
            contentAlignment = Alignment.Center,
        ) {
            // 勾跟着形状一起淡入 + 从 0.5 倍放大到原大，落定时间和圆变方一致。
            CheckMark(
                color = contrastOn(fill),
                markSize = dotSize * 0.47f,
                modifier = Modifier.graphicsLayer {
                    alpha = checkAlpha
                    val s = 0.5f + 0.5f * checkAlpha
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
    markSize: Dp = 18.dp,
) {
    Canvas(modifier = modifier.size(markSize)) {
        val w = size.width
        val h = size.height
        drawPath(
            path = Path().apply {
                moveTo(w * 0.20f, h * 0.52f)
                lineTo(w * 0.42f, h * 0.74f)
                lineTo(w * 0.80f, h * 0.26f)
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
