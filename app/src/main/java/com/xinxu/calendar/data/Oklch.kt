package com.xinxu.calendar.data

import androidx.compose.ui.graphics.Color
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 一个 OKLCH 颜色：明度 [l]（0..1）、彩度 [c]、色相 [h]（度）。
 *
 * ## 为什么主题色要在 OKLCH 里推，而不是在 RGB / HSL 里
 *
 * HSL 的「明度」不是感知明度：黄色 50% 亮度和蓝色 50% 亮度的观感差得很远。
 * 同一张色相表上换色相，HSL 的对比度会跟着色相漂，有的颜色配白字看得清、
 * 有的看不清。OKLCH 的 L 是**感知明度**，同一个 L 在任何色相上看起来一样亮，
 * 所以「固定明度表、只换色相和彩度」能保证整套配色的对比度落在同一档 ——
 * 这正是 2026-11-28 做「一个种子色染整个软件」时的前提（参照 dsh-Go 的做法，
 * 但这里只用了 OKLab 的公开标准公式，没有引入任何依赖）。
 *
 * ## 色域
 *
 * [toColor] 超出 sRGB 时**只降彩度**（明度和色相不动）。降彩度不会改变感知明度，
 * 所以守卫算出来的对比度不会被色域裁剪推翻。
 *
 * 转换公式来自 Björn Ottosson 的 OKLab（2020，公开标准），这里只做 sRGB 双向映射。
 */
data class Oklch(
    val l: Double,
    val c: Double,
    val h: Double,
) {
    /** 换一个明度，色相和彩度不动。对比度守卫就是靠它一步步试的。 */
    fun withLightness(lightness: Double): Oklch = copy(l = lightness)

    /**
     * 转回 sRGB。超出色域时把彩度二分降到达标为止（24 步就够，视觉上分辨不出）。
     *
     * @param alpha 0..1。主题色基本都不透明；留这个参数是为了以后和十二色共用。
     */
    fun toColor(alpha: Float = 1f): Color {
        val lightness = l.coerceIn(0.0, 1.0)
        var chroma = max(0.0, c)
        var rgb = toLinearRgb(lightness, chroma, h)
        if (!inGamut(rgb)) {
            var lo = 0.0
            var hi = chroma
            repeat(24) {
                val mid = (lo + hi) / 2
                if (inGamut(toLinearRgb(lightness, mid, h))) lo = mid else hi = mid
            }
            chroma = lo
            rgb = toLinearRgb(lightness, chroma, h)
        }
        return Color(
            red = toGamma(rgb.r).coerceIn(0.0, 1.0).toFloat(),
            green = toGamma(rgb.g).coerceIn(0.0, 1.0).toFloat(),
            blue = toGamma(rgb.b).coerceIn(0.0, 1.0).toFloat(),
            alpha = alpha,
        )
    }

    companion object {

        /** 从 sRGB 反解。**不做色域判断**：任何 sRGB 色都落在 OKLab 里。 */
        fun from(color: Color): Oklch {
            val r = toLinearChannel(color.red.toDouble())
            val g = toLinearChannel(color.green.toDouble())
            val b = toLinearChannel(color.blue.toDouble())

            val lp = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
            val mp = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
            val sp = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)

            val lightness = 0.2104542553 * lp + 0.7936177850 * mp - 0.0040720468 * sp
            val a = 1.9779984951 * lp - 2.4285922050 * mp + 0.4505937099 * sp
            val bb = 0.0259040371 * lp + 0.7827717662 * mp - 0.8086757660 * sp

            val chroma = sqrt(a * a + bb * bb)
            var hue = Math.toDegrees(atan2(bb, a))
            if (hue < 0) hue += 360.0
            return Oklch(lightness, chroma, hue)
        }

        /** 一个固定明度、固定彩度的色相。色相条和推荐色都从这里取。 */
        fun hue(hue: Double, lightness: Double, chroma: Double): Oklch =
            Oklch(lightness, chroma, (hue % 360.0 + 360.0) % 360.0)

        private data class LinearRgb(val r: Double, val g: Double, val b: Double)

        private fun toLinearRgb(l: Double, c: Double, h: Double): LinearRgb {
            val rad = Math.toRadians(h)
            val a = c * cos(rad)
            val b = c * sin(rad)
            val lp = l + 0.3963377774 * a + 0.2158037573 * b
            val mp = l - 0.1055613458 * a - 0.0638541728 * b
            val sp = l - 0.0894841775 * a - 1.2914855480 * b
            val l3 = lp * lp * lp
            val m3 = mp * mp * mp
            val s3 = sp * sp * sp
            return LinearRgb(
                r = 4.0767416621 * l3 - 3.3077115913 * m3 + 0.2309699292 * s3,
                g = -1.2684380046 * l3 + 2.6097574011 * m3 - 0.3413193965 * s3,
                b = -0.0041960863 * l3 - 0.7034186147 * m3 + 1.7076147010 * s3,
            )
        }

        private fun inGamut(rgb: LinearRgb): Boolean {
            // 1e-4 的容差：浮点误差会让纯白算成 1.0000001，不放过它的话每个色都要降彩度。
            val eps = 1e-4
            return rgb.r >= -eps && rgb.r <= 1 + eps &&
                rgb.g >= -eps && rgb.g <= 1 + eps &&
                rgb.b >= -eps && rgb.b <= 1 + eps
        }

        private fun toLinearChannel(v: Double): Double =
            if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)

        private fun toGamma(v: Double): Double =
            if (v <= 0.0031308) 12.92 * v else 1.055 * v.pow(1 / 2.4) - 0.055
    }
}
