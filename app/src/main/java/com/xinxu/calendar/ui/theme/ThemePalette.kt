package com.xinxu.calendar.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.xinxu.calendar.data.Oklch
import kotlin.math.max
import kotlin.math.min

/**
 * 当前主题在**某一个明暗模式下**要用的全部颜色。
 *
 * 它比 [AccentPalette] 多了中性色那一组 —— 2026-11-28 的主题引擎不只换
 * `primary`，页面、面板、卡片、描边都跟着种子色的色相走，这样才真的是
 * 「整个软件的色彩」。十二色（色板数据）不受影响。
 */
data class ThemeColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceContainerLowest: Color,
    val outline: Color,
    val outlineVariant: Color,
    val secondary: Color,
    val onSecondary: Color,
)

/**
 * 从一个种子色推出整套配色。
 *
 * ## 规则（OKLCH，所有色相同一把尺子）
 *
 * | 角色 | 明度 L | 彩度（× 种子彩度） |
 * |---|---|---|
 * | primary / container | 0.30–0.60（按种子）/ 0.93 | 1 / 0.26 |
 * | onContainer | 0.33 | 0.70 |
 * | primaryDark / containerDark | 0.764 / 0.361 | 0.76 / 0.51 |
 * | onPrimaryDark / onContainerDark | 0.231 / 0.909 | 0.39 / 0.24 |
 *
 * - 浅色 primary 上白字；深色 primary 上同色相的深墨字。
 * - **中性色**（页面、面板、卡片、文字、描边）的**明度一律沿用项目原来的值**，
 *   只把色相换成种子的色相、彩度按角色注入一点。明度不动，所以各级文字的
 *   对比度、面板层次不会因为换配色而改变。
 * - 种子彩度封顶 [MAX_CHROMA]：再高就不"静"了。近灰的种子（如黑白）得到
 *   近灰的页面，不会突然变花。
 * - [guard] 保证 primary 对底 ≥ 3:1、primary 上的字 ≥ 4.5:1。
 *
 * 这套参数与 dsh-Go 的 `AppAccent.derive` 是同一个思路（其设计文档 `polish-guide.md` §1.1），
 * 但这里是按本项目的中性色明度体系重新落的一版，没有引入 OKLab / 第三方依赖。
 */
object ThemeEngine {

    /** 种子彩度上限。种子再艳，页面上也只留一部分。 */
    private const val MAX_CHROMA = 0.13

    /** 色相条 / 推荐色用的明度：与预设色点看起来同一档。 */
    private const val SWATCH_LIGHTNESS = 0.53

    /** 色相条 / 推荐色的基准彩度。 */
    private const val SWATCH_CHROMA = 0.11

    /** 深色主色比浅色主色亮多少（0.53 → 0.764）。 */
    private const val DARK_LIFT = 0.234

    /**
     * 预设配色：四个强调色角色用手工调好的值，中性色跟着它的色相染一层。
     *
     * 预设的强调色**不做守卫**：那四组值本来就是按对比度挑的，再走一次二分只会
     * 把它们从原色上挪开，等于把手工调过的东西又"修"一遍。
     */
    fun preset(palette: AccentPalette, base: ColorScheme, dark: Boolean): ThemeColors {
        val lightPrimary = Oklch.from(palette.light.primary)
        val tintChroma = tintChromaOf(lightPrimary.c)
        val neutrals = neutrals(base, dark, lightPrimary.h, tintChroma)
        return assemble(if (dark) palette.dark else palette.light, neutrals)
    }

    /** 自定义配色：种子色先过守卫，中性色跟着种子色相染。 */
    fun custom(seed: Color, base: ColorScheme, dark: Boolean): ThemeColors {
        val o = Oklch.from(seed)
        val chroma = min(o.c, MAX_CHROMA)
        val tintChroma = tintChromaOf(chroma)
        val neutrals = neutrals(base, dark, o.h, tintChroma)
        val accent = customAccent(o, chroma, dark, neutrals.surfaceVariant)
        return assemble(accent, neutrals)
    }

    /**
     * 设置页色点 / 推荐色要画的那个颜色：**守卫之后**的 primary。
     * 界面上看到的就是实际会用上的，不做"先给你看个生色、选完再偷偷改"。
     */
    fun previewPrimary(seed: Color, dark: Boolean, base: ColorScheme): Color {
        val o = Oklch.from(seed)
        val chroma = min(o.c, MAX_CHROMA)
        val neutrals = neutrals(base, dark, o.h, tintChromaOf(chroma))
        return customAccent(o, chroma, dark, neutrals.surfaceVariant).primary
    }

    /** 色相条上的 13 个采样点（每 30° 一个），颜色本身就是刻度。 */
    fun hueStops(): List<Color> =
        List(13) { i -> Oklch.hue(i * 30.0, SWATCH_LIGHTNESS, SWATCH_CHROMA).toColor() }

    /** 色相条拖到某一度时选中的种子色。彩度/明度固定，和色相条画的是同一套。 */
    fun hueSeed(hue: Double): Color =
        Oklch.hue(hue, SWATCH_LIGHTNESS, SWATCH_CHROMA).toColor()

    /** 自定义面板里的推荐色：(色相, 彩度, 名字)。 */
    data class Suggestion(val hue: Double, val chroma: Double, val name: String)

    val suggestions: List<Suggestion> = listOf(
        Suggestion(22.0, 0.10, "珊瑚"),
        Suggestion(355.0, 0.10, "胭脂"),
        Suggestion(52.0, 0.075, "赭石"),
        Suggestion(135.0, 0.075, "苔绿"),
        Suggestion(215.0, 0.09, "湖蓝"),
        Suggestion(282.0, 0.12, "靛紫"),
    )

    fun suggestionColor(suggestion: Suggestion): Color =
        Oklch.hue(suggestion.hue, SWATCH_LIGHTNESS, suggestion.chroma).toColor()

    // ══ 内部 ══════════════════════════════════════════════════════════════

    private data class Neutrals(
        val background: Color,
        val onBackground: Color,
        val surface: Color,
        val onSurface: Color,
        val surfaceVariant: Color,
        val onSurfaceVariant: Color,
        val surfaceContainerLowest: Color,
        val outline: Color,
        val outlineVariant: Color,
        val secondary: Color,
        val onSecondary: Color,
    )

    private fun assemble(accent: AccentColors, n: Neutrals): ThemeColors = ThemeColors(
        primary = accent.primary,
        onPrimary = accent.onPrimary,
        primaryContainer = accent.container,
        onPrimaryContainer = accent.onContainer,
        background = n.background,
        onBackground = n.onBackground,
        surface = n.surface,
        onSurface = n.onSurface,
        surfaceVariant = n.surfaceVariant,
        onSurfaceVariant = n.onSurfaceVariant,
        surfaceContainerLowest = n.surfaceContainerLowest,
        outline = n.outline,
        outlineVariant = n.outlineVariant,
        secondary = n.secondary,
        onSecondary = n.onSecondary,
    )

    /**
     * 把项目原来的中性色整条转到 [hue] 上。
     *
     * 每个角色注入多少彩度是**按角色**定的：背景几乎无色（0.02 级），描边和
     * 二级文字可以多一点（0.03 级）。这个基准再乘 [tintChroma]（由种子彩度算），
     * 所以近灰的种子得到近灰的页面。
     *
     * 明度取 [from] 的 OKLCH L —— 也就是项目原色值的明度，一点不改。
     */
    private fun neutrals(base: ColorScheme, dark: Boolean, hue: Double, tintChroma: Double): Neutrals {
        fun tint(from: Color, roleChroma: Double): Color {
            val l = Oklch.from(from).l
            return Oklch(l, roleChroma * tintChroma, hue).toColor()
        }
        return if (!dark) {
            Neutrals(
                background = tint(base.background, 0.020),
                onBackground = tint(base.onBackground, 0.010),
                surface = tint(base.surface, 0.020),
                onSurface = tint(base.onSurface, 0.010),
                surfaceVariant = tint(base.surfaceVariant, 0.028),
                onSurfaceVariant = tint(base.onSurfaceVariant, 0.014),
                // 卡片色（底部面板 / 色盘那层白底）不能继续用纯白当基准。
                //
                // 2026-11-29 用户反馈「色盘永远是白色，和染过的背景一对比就割裂」。
                // 第一次只把染色系数从 0.006 调到 0.018，结果还是白 —— 因为
                // **OKLCH 在 L=1.0 处没有色域**：任何彩度都会被 gamut clamp 直接归零，
                // 调多大系数都没用。所以这里把 L 降到 0.985（仍比背景 0.977 亮一档），
                // 彩度才落得下来。调整系数时**必须连 L 一起看**，只改数字是白改。
                surfaceContainerLowest = Oklch(0.985, 0.025 * tintChroma, hue).toColor(),
                outline = tint(base.outline, 0.040),
                outlineVariant = tint(base.outlineVariant, 0.020),
                secondary = tint(base.secondary, 0.024),
                onSecondary = tint(base.onSecondary, 0.006),
            )
        } else {
            Neutrals(
                background = tint(base.background, 0.024),
                onBackground = tint(base.onBackground, 0.010),
                surface = tint(base.surface, 0.024),
                onSurface = tint(base.onSurface, 0.010),
                surfaceVariant = tint(base.surfaceVariant, 0.030),
                onSurfaceVariant = tint(base.onSurfaceVariant, 0.014),
                surfaceContainerLowest = tint(base.surfaceContainerLowest, 0.026),
                outline = tint(base.outline, 0.040),
                outlineVariant = tint(base.outlineVariant, 0.024),
                secondary = tint(base.secondary, 0.022),
                onSecondary = tint(base.onSecondary, 0.008),
            )
        }
    }

    private fun customAccent(o: Oklch, chroma: Double, dark: Boolean, surfaceVariant: Color): AccentColors {
        val hue = o.h
        return if (!dark) {
            val lightL = o.l.coerceIn(0.30, 0.60)
            AccentColors(
                primary = guard(Oklch(lightL, chroma, hue), surfaceVariant, Color.White, dark = false),
                onPrimary = Color.White,
                container = Oklch(0.93, chroma * 0.26, hue).toColor(),
                onContainer = Oklch(0.33, chroma * 0.70, hue).toColor(),
            )
        } else {
            val onSeedDark = Oklch(0.231, chroma * 0.39, hue)
            val seedL = min(0.93, o.l.coerceIn(0.30, 0.60) + DARK_LIFT)
            AccentColors(
                primary = guard(
                    Oklch(seedL, chroma * 0.76, hue),
                    surfaceVariant,
                    onSeedDark.toColor(),
                    dark = true,
                ),
                onPrimary = onSeedDark.toColor(),
                container = Oklch(0.361, chroma * 0.51, hue).toColor(),
                onContainer = Oklch(0.909, chroma * 0.24, hue).toColor(),
            )
        }
    }

    /** 种子彩度 → 中性色彩度倍数。与 dsh-Go 的 `0.8 * min(1, c / 0.1255)` 同口径。 */
    private fun tintChromaOf(chroma: Double): Double = 0.8 * min(1.0, chroma / 0.1255)

    /**
     * 对比度守卫：色相、彩度不动，只沿明度二分，直到
     * primary 对 [surface] ≥ 3:1 且 [onAccent] 对 primary ≥ 4.5:1。
     *
     * 浅色往暗处走、深色往亮处走；已经达标就原样返回。找不到达标值就退回
     * 纯黑 / 纯白 —— 宁可丢掉色相，也不能让文字读不出来。
     */
    private fun guard(start: Oklch, surface: Color, onAccent: Color, dark: Boolean): Color {
        fun ok(lightness: Double): Boolean {
            val color = start.withLightness(lightness).toColor()
            return contrastRatio(color, surface) >= 3f && contrastRatio(onAccent, color) >= 4.5f
        }
        if (ok(start.l)) return start.toColor()
        if (dark && !ok(1.0)) return Color.White
        if (!dark && !ok(0.0)) return Color.Black

        var pass = if (dark) 1.0 else 0.0
        var fail = start.l
        repeat(24) {
            val mid = (pass + fail) / 2
            if (ok(mid)) pass = mid else fail = mid
        }
        return start.withLightness(pass).toColor()
    }

    /** WCAG 2.x 相对亮度对比度。 */
    private fun contrastRatio(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        val hi = max(la, lb)
        val lo = min(la, lb)
        return (hi + 0.05f) / (lo + 0.05f)
    }
}
