package com.xinxu.calendar.ui.theme

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/**
 * 首页布局主题（2026-11-30 加，2026-12-01 两套定型）。
 *
 * 「主题」不再只等于配色：设置里那一行改叫「主题」，点进去分成 **配色** 和
 * **首页布局** 两块。首页布局现在有两套：
 *
 * - **时尚**（Classic）：Material 3 expressive 用得更多的那套 —— 54sp 大月份、
 *   大号日期数字、「今」按钮、「写备注」胶囊，就是 `MonthScreen` 现在的样子；
 * - **轻简**（Legacy）：最初的一代设计，更简约 —— 小标题 + ▾、彩色方块统计、
 *   「今天」文字、竖色标 + 日期行 + 铅笔。
 *
 * ## 两套之间差什么
 *
 * 只差**页头**和**底部日面板的头一行**这两处控件；月网格、色盘、备注区、统计页、
 * 设置页全部共用。`MonthScreen` 就在这两处按 [LayoutStore.layout] 分叉 ——
 * 配色与布局互不干扰（配色走 `AccentStore`）。
 *
 * `id` 存盘用，改名字不影响已经保存的选择。
 */
enum class HomeLayout(
    val id: String,
    val label: String,
    val summary: String,
) {
    Classic(
        id = "classic",
        label = "时尚",
        summary = "更多的 material 3 expressive",
    ),

    /**
     * 第二套布局（2026-11-30 加）：**轻简**，最初的一代设计。
     *
     * 整体还是现在这套新布局（月网格、色盘、备注区、统计页都不动），只把页头和
     * 底部日面板的头两处控件换回最早那版：
     *
     * - 页头：`2026年11月` 小标题 + ▾、彩色方块统计入口、齿轮、"今天"文字按钮；
     * - 日面板头：左侧竖色条 + `11月30日 星期一` + `薄荷 · 农历十月廿二` + 铅笔。
     *
     * 用户原话是"把图中红框对应的那部分控件改回去"—— 旧版截图里被框住的正是这两块。
     * 别的都不动，所以叫新瓶装旧酒，而不是"回到旧版"。
     */
    Legacy(
        id = "legacy",
        label = "轻简",
        summary = "最初的一代设计，更加简约",
    ),
}

/**
 * 首页布局选择的持久化。
 *
 * 和 `AccentStore` 共用 prefs 文件（`xinxu_appearance`），但用不同的 key：
 * 一个管"长什么样"（配色），一个管"东西摆在哪儿"（布局），互不覆盖。
 * 和那边同一个写法：Compose 状态 + SharedPreferences，主界面读这些状态就能订阅变化。
 */
object LayoutStore {

    private const val PREFS = "xinxu_appearance"
    private const val KEY_LAYOUT = "home_layout"

    private val _layout = mutableStateOf(HomeLayout.Classic)

    /** 当前布局主题。Compose 状态：改了会触发重组。 */
    val layout: HomeLayout get() = _layout.value

    private var loaded = false

    /** 从磁盘读一次。重复调用无副作用。 */
    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _layout.value = byId(sp.getString(KEY_LAYOUT, null))
    }

    /** 选一套布局主题，并写盘。认不出的 id（删掉的布局）回退到默认的「时尚」，不会崩。 */
    fun select(context: Context, id: String) {
        val safe = byId(id)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAYOUT, safe.id)
            .apply()
        _layout.value = safe
    }

    private fun byId(id: String?): HomeLayout =
        HomeLayout.entries.firstOrNull { it.id == id } ?: HomeLayout.Classic
}
