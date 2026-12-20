package com.xinxu.calendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.xinxu.calendar.data.DayEntryStore
import com.xinxu.calendar.ui.calendar.MonthScreen
import com.xinxu.calendar.ui.theme.AccentStore
import com.xinxu.calendar.ui.theme.DisplayFontStore
import com.xinxu.calendar.ui.theme.PaletteOverrideStore
import com.xinxu.calendar.ui.theme.XinxuCalendarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // 尽早开始读 Room：与下面的主题读取、首帧组合并行，不等界面搭好才查库。
        // DayEntryStore 是进程内单例，切深浅色等重建 Activity 时不会重新读一遍。
        val store = DayEntryStore.get(applicationContext)
        // 首次读完之前不撤启动画面。没有自绘的加载页，也不会先露一帧「还没涂色」。
        splashScreen.setKeepOnScreenCondition { !store.ready }
        // 用户改过的色板要在第一帧之前就位，否则界面会先用出厂色画一遍再跳。
        PaletteOverrideStore.ensureLoaded(this)
        // 主题色同理：晚一帧加载的话，整屏会先从紫色闪成别的颜色。
        AccentStore.ensureLoaded(this)
        // 日期字体（默认衬线 / 跟随系统）也必须在第一帧前就位，否则月标题会先闪一下默认字体。
        DisplayFontStore.ensureLoaded(this)
        setContent {
            XinxuCalendarTheme {
                // 不再用 Scaffold 把页面统一缩进安全区：那样只有主页的纸色铺到顶，设置 / 主题
                // 这些二级页的状态栏和小白条区域会露出下面一层的颜色，看起来像两套渲染。
                // 现在根容器一直铺满整窗，各页面自己把背景画到系统栏底下，再把内容按
                // WindowInsets.systemBars 让开 —— 状态栏、手势条和页面底色是同一张底。
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    MonthScreen(store = store, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}
