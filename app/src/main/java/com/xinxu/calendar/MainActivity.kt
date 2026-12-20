package com.xinxu.calendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.xinxu.calendar.data.DayEntryStore
import com.xinxu.calendar.ui.calendar.MonthScreen
import com.xinxu.calendar.ui.theme.AccentStore
import com.xinxu.calendar.ui.theme.LayoutStore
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
        // 首页布局主题也在这时候读盘：目前只有「经典」一套，读出来只为"选过什么就是什么"，
        // 不等第一帧之后再补 —— 以后加第二套布局时不会闪一下旧布局。
        LayoutStore.ensureLoaded(this)
        setContent {
            XinxuCalendarTheme {
                // 故意不要 TopAppBar：月视图的标题（"2026年10月"）本身就是页头，
                // 再压一条 AppBar 上去，屏幕上就只剩表格了。
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MonthScreen(store = store, modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}
