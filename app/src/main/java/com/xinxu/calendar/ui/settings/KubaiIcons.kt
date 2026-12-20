package com.xinxu.calendar.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

/**
 * 设置页行首图标，取自 [kubai-icons](https://github.com/kubai087/kubai-icons) 的 line 风格
 * （24 网格、2px 线宽、圆头）。
 *
 * - 来源文件：`icons-line/palette.json`、`swatch-book.json`、`export.json`、`import.json`
 * - 许可证：MIT，Copyright (c) 2026 Kubai087 and the Kubai Icons contributors
 *   （见仓库 `LICENSE-ICONS`）
 *
 * 这里只搬运了实际用到的 4 个图标的 path，没有引入 npm 包或运行时依赖；路径仍按 24×24
 * 网格书写，绘制时按目标尺寸缩放。以后要再加图标，照这个形状补一条即可。
 *
 * `Stats` 是统计入口用的三根线形柱（与其余图标同一套 24 网格、圆头 2px 线宽），
 * 不是从 kubai 原包搬来的。
 */
internal enum class KubaiGlyph { Palette, SwatchBook, Export, Import, Stats }

private data class GlyphLayer(val path: String, val filled: Boolean)

private val glyphLayers: Map<KubaiGlyph, List<GlyphLayer>> = mapOf(
    KubaiGlyph.Palette to listOf(
        // 调色板外壳（右下留缺口）+ 三个颜料孔。
        GlyphLayer("M14.177 20.733A9 9 0 1 1 20.733 14.177A4.91 4.91 0 0 0 14.177 20.733Z", false),
        GlyphLayer("M6.058 12.401A1.36 1.36 0 1 1 8.778 12.401A1.36 1.36 0 1 1 6.058 12.401Z", true),
        GlyphLayer("M8.002 8.232A1.36 1.36 0 1 1 10.722 8.232A1.36 1.36 0 1 1 8.002 8.232Z", true),
        GlyphLayer("M12.584 7.831A1.36 1.36 0 1 1 15.304 7.831A1.36 1.36 0 1 1 12.584 7.831Z", true),
    ),
    KubaiGlyph.SwatchBook to listOf(
        // 三张叠起来的色卡 + 最上面那张的圆孔。
        GlyphLayer("M11 9L13.6 6.4A2.4 2.4 0 0 1 17 6.4L18.6 8A2.4 2.4 0 0 1 18.6 11.4L11 19", false),
        GlyphLayer("M17 13H18A2 2 0 0 1 20 15V18A2 2 0 0 1 18 20H11", false),
        GlyphLayer(
            "M4 6.7C4 5.585 4 4.879 4.439 4.439C4.879 4 5.585 4 6.7 4L8.3 4C9.415 4 10.121 4 10.561 4.439C11 4.879 11 5.585 11 6.7L11 16.5C11 18.433 9.433 20 7.5 20L7.5 20C5.567 20 4 18.433 4 16.5Z",
            false,
        ),
        GlyphLayer("M6.6 16.5A0.9 0.9 0 1 1 8.4 16.5A0.9 0.9 0 1 1 6.6 16.5Z", true),
    ),
    KubaiGlyph.Export to listOf(
        // 一张纸 + 指向右外的箭头。
        GlyphLayer("M13 10V7L9 3H6A2 2 0 0 0 4 5V19A2 2 0 0 0 6 21H11A2 2 0 0 0 13 19V18", false),
        GlyphLayer("M8 14L21 14M17 10L21 14L17 18", false),
    ),
    KubaiGlyph.Import to listOf(
        // 一个开口向上的托盘 + 向下的箭头。
        GlyphLayer(
            "M7 8H6.75A2.75 2.75 0 0 0 4 10.75V17.25A2.75 2.75 0 0 0 6.75 20H17.25A2.75 2.75 0 0 0 20 17.25V10.75A2.75 2.75 0 0 0 17.25 8H17",
            false,
        ),
        GlyphLayer("M12 4L12 16.5M16 12.5L12 16.5L8 12.5", false),
    ),
    KubaiGlyph.Stats to listOf(
        GlyphLayer("M5 20V13M12 20V5M19 20V9", false),
    ),
)

/**
 * 画一个 Kubai line 图标。
 *
 * 24 网格按 [size] 等比缩放；线宽在 24 网格上是 2，缩到 18dp 时约 1.5dp，和项目里
 * 其它手绘图标的线宽一致。
 */
@Composable
internal fun KubaiIcon(
    glyph: KubaiGlyph,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val layers = remember(glyph) {
        glyphLayers.getValue(glyph).map { layer ->
            layer.filled to PathParser().parsePathString(layer.path).toPath()
        }
    }
    Canvas(modifier) {
        val scaleFactor = size.minDimension / 24f
        withTransform({ scale(scaleFactor, scaleFactor, Offset.Zero) }) {
            layers.forEach { (filled, path) ->
                if (filled) {
                    drawPath(path, color)
                } else {
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(
                            width = 2f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }
    }
}
