package com.xinxu.calendar.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * 一套主题色的四个角色。
 *
 * 刻意只有四个：`primary` / `onPrimary` / `primaryContainer` / `onPrimaryContainer`。
 * 这个应用真正用到主题色的地方就这几类 —— 今天格的底与描边、选中格的描边、统计页的强调、
 * 写备注按钮、开关、年视图的当前月。多给角色只会让「用哪个」变成一次选择。
 *
 * 2026-11-28 起，页面/面板/描边这些**中性色**由 `ThemeEngine` 按同一色相现染，
 * 不再写死；这个类仍然只描述"强调色"那一组。
 */
data class AccentColors(
    val primary: Color,
    val onPrimary: Color,
    val container: Color,
    val onContainer: Color,
)

/** 一套可选主题色。`id` 存盘用，改名字不影响已保存的选择。 */
data class AccentPalette(
    val id: String,
    val name: String,
    val light: AccentColors,
    val dark: AccentColors,
)

/**
 * 三套预设主题色（2026-11-28 从六套精简到三套，用户挑的）。
 *
 * **它们只染外壳** —— 选中框、今天、统计页强调、按钮、开关，以及由
 * [ThemeEngine] 按它们的色相染出的页面/面板。十二色色板和格子里的色条
 * 一个字都不动（那是数据，见 `Palette.kt`）。
 *
 * 色值统一压得比较深（浅色模式）/ 比较淡（深色模式），因为它们会和十二色同屏出现：
 * 外壳一旦抢眼，用户就分不清「这天被选中」和「这天涂了某个颜色」。
 *
 * 删掉的海/松/玫三套：用户 2026-11-28 说"保留紫、靛和陶，再加上自定义"。
 * 已经选过那三套的设备，`byId` 会回退到默认的紫，不会崩。
 */
object Accents {

    val all: List<AccentPalette> = listOf(
        AccentPalette(
            id = "violet",
            name = "紫",
            light = AccentColors(
                primary = Color(0xFF6750A4),
                onPrimary = Color(0xFFFFFFFF),
                container = Color(0xFFE9DDFF),
                onContainer = Color(0xFF22005D),
            ),
            dark = AccentColors(
                primary = Color(0xFFCFBCFF),
                onPrimary = Color(0xFF381E72),
                container = Color(0xFF4F378A),
                onContainer = Color(0xFFE9DDFF),
            ),
        ),
        AccentPalette(
            id = "indigo",
            name = "靛",
            light = AccentColors(
                primary = Color(0xFF4355A5),
                onPrimary = Color(0xFFFFFFFF),
                container = Color(0xFFDEE0FF),
                onContainer = Color(0xFF00105C),
            ),
            dark = AccentColors(
                primary = Color(0xFFBAC3FF),
                onPrimary = Color(0xFF1A2A6B),
                container = Color(0xFF2B3B8C),
                onContainer = Color(0xFFDEE0FF),
            ),
        ),
        AccentPalette(
            id = "clay",
            name = "陶",
            light = AccentColors(
                primary = Color(0xFF8A4B36),
                onPrimary = Color(0xFFFFFFFF),
                container = Color(0xFFFFDBCC),
                onContainer = Color(0xFF380D00),
            ),
            dark = AccentColors(
                primary = Color(0xFFFFB59B),
                onPrimary = Color(0xFF4E1F0E),
                container = Color(0xFF6E3522),
                onContainer = Color(0xFFFFDBCC),
            ),
        ),
    )

    /** 默认主题色。和 HTML 预览打开时看到的一致。 */
    val default: AccentPalette get() = all.first()

    /** 按 id 取；id 不认识（老版本、被删过）时退回默认，不抛异常。 */
    fun byId(id: String?): AccentPalette = all.firstOrNull { it.id == id } ?: default
}

/** 自定义配色的初始种子：一抹灰调的苔绿，和三套预设都不撞。 */
val DEFAULT_CUSTOM_SEED: Color = Color(0xFF5F7A55)

/**
 * 主题色的持久化。
 *
 * 2026-11-28 起有两种来源：
 * - **预设**（紫 / 靛 / 陶）：只存 id；
 * - **自定义**：存用户挑的种子色 ARGB，`ThemeEngine` 从它现推整套配色。
 *
 * 和 `PaletteOverrideStore` 同一个写法：Compose 状态 + SharedPreferences，
 * 主界面读这些状态就能订阅到变化（换主题色会立刻整屏重绘）。
 *
 * 存在独立的 prefs 文件里，十二色的覆盖在另一个文件，两者互不影响。
 */
object AccentStore {

    /** 主题色从哪来。 */
    enum class Source { Preset, Custom }

    private const val PREFS = "xinxu_appearance"
    private const val KEY_SOURCE = "accent_source"
    private const val KEY_PRESET = "accent_id"
    private const val KEY_CUSTOM_SEED = "custom_seed"

    private val _source = mutableStateOf(Source.Preset)
    private val _presetId = mutableStateOf(Accents.default.id)
    private val _customSeed = mutableStateOf(DEFAULT_CUSTOM_SEED)

    /** 当前来源。Compose 状态：改了会触发重组。 */
    val source: Source get() = _source.value

    /** 当前预设 id（自定义时也保留最后一次选的那套，方便切回去）。 */
    val presetId: String get() = _presetId.value

    /** 自定义种子色（守卫之前的原色）。 */
    val customSeed: Color get() = _customSeed.value

    /** 当前预设展开成完整一套；自定义时它只代表"上次的预设"。 */
    val preset: AccentPalette get() = Accents.byId(_presetId.value)

    /** 当前是不是自定义配色。 */
    val isCustom: Boolean get() = _source.value == Source.Custom

    private var loaded = false

    /** 从磁盘读一次。重复调用无副作用。 */
    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _source.value = when (sp.getString(KEY_SOURCE, null)) {
            "custom" -> Source.Custom
            else -> Source.Preset
        }
        _presetId.value = Accents.byId(sp.getString(KEY_PRESET, null)).id
        _customSeed.value = sp.getLong(KEY_CUSTOM_SEED, DEFAULT_CUSTOM_SEED.toArgb().toLong())
            .let { Color(it.toInt()) }
    }

    /** 选一套预设，并写盘。 */
    fun setPreset(context: Context, id: String) {
        val safe = Accents.byId(id).id
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SOURCE, "preset")
            .putString(KEY_PRESET, safe)
            .apply()
        _source.value = Source.Preset
        _presetId.value = safe
    }

    /**
     * 选自定义，并写盘。
     *
     * 色相条每拖动一帧都会调到这里 —— 这正是"选到什么就立刻看到什么"的来源。
     * SharedPreferences 的 apply 是异步的，拖动过程中不会卡主线程。
     */
    fun setCustom(context: Context, seed: Color) {
        val argb = seed.toArgb().toLong() and 0xFFFFFFFFL
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SOURCE, "custom")
            .putLong(KEY_CUSTOM_SEED, argb)
            .apply()
        _source.value = Source.Custom
        _customSeed.value = seed
    }

    /**
     * 当前主题在某个明暗模式下的完整颜色（含中性色）。
     *
     * 每次重组都会调到这里 —— 所以按「来源 + 预设 + 种子 + 明暗」缓存，
     * 换天、翻月、点格子这些重组不会反复跑 OKLCH 推导。
     */
    fun themeFor(lightBase: ColorScheme, darkBase: ColorScheme, dark: Boolean): ThemeColors {
        val key = CacheKey(
            source = _source.value,
            presetId = _presetId.value,
            seedArgb = _customSeed.value.toArgb(),
            dark = dark,
        )
        themeCache[key]?.let { return it }

        val result = if (key.source == Source.Preset) {
            ThemeEngine.preset(Accents.byId(key.presetId), lightBase, darkBase, dark)
        } else {
            ThemeEngine.custom(Color(key.seedArgb), lightBase, darkBase, dark)
        }
        // 只有"浅/深 × 少数几个种子"的组合，8 个足够；清掉也不会算错。
        if (themeCache.size > 8) themeCache.clear()
        themeCache[key] = result
        return result
    }

    private data class CacheKey(
        val source: Source,
        val presetId: String,
        val seedArgb: Int,
        val dark: Boolean,
    )

    private val themeCache = LinkedHashMap<CacheKey, ThemeColors>()
}
