package com.xinxu.calendar.ui.theme

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily

/**
 * 月帖里「展示性」日期字的两种字体口径。
 *
 * 只影响月份大标题、日历格里的日期数字和日帖头的大号日期 —— 正文、按钮、设置这些
 * 本来就跟着系统字体的地方不动。用户 2026-12-20 说的是「更改一部分字体，比如月份
 * 大标题、日期字体」。
 */
enum class DisplayFontOption(val id: String, val label: String) {
    /** 现在的样子：大标题 / 日期数字用衬线体。 */
    Default("default", "默认"),

    /** 手机自己的默认字体（OEM 字体、用户在系统里换过的字体会跟着变）。 */
    System("system", "跟随系统"),
}

/**
 * 日期字体口径的持久化 + Compose 状态。
 *
 * 和 [AccentStore] 同一个写法、同一份 `xinxu_appearance` prefs（键互不影响）：
 * 选了立刻通过 [LocalDisplayFontFamily] 重组到用这些字体的地方，重启也还在。
 */
object DisplayFontStore {

    private const val PREFS = "xinxu_appearance"
    private const val KEY_FONT = "display_font_option"

    private val _option = mutableStateOf(DisplayFontOption.Default)

    /** 当前口径。Compose 状态：改它会让主题和用日期字的地方重组。 */
    val option: DisplayFontOption get() = _option.value

    /**
     * 日期字实际用的 FontFamily。
     *
     * - 默认：`FontFamily.Serif`（月帖现在这套宋体感的大字）；
     * - 跟随系统：`FontFamily.Default` —— 和系统界面、其他正文同一套手机默认字体，
     *   设备厂商换字体、用户在系统设置里改字体时跟着走。
     */
    val displayFontFamily: FontFamily
        get() = when (_option.value) {
            DisplayFontOption.Default -> FontFamily.Serif
            DisplayFontOption.System -> FontFamily.Default
        }

    private var loaded = false

    /** 从磁盘读一次。重复调用无副作用。 */
    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FONT, null)
        _option.value = DisplayFontOption.entries.firstOrNull { it.id == saved }
            ?: DisplayFontOption.Default
    }

    /** 选一种口径，并写盘。 */
    fun setOption(context: Context, option: DisplayFontOption) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FONT, option.id)
            .apply()
        _option.value = option
    }
}

/** 日期展示字（月份大标题、日期数字）的字体。由 [XinxuCalendarTheme] 提供。 */
val LocalDisplayFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }
