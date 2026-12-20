package com.xinxu.calendar.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xinxu.calendar.data.DayEntry
import com.xinxu.calendar.data.MonthStats
import com.xinxu.calendar.data.Palette
import com.xinxu.calendar.data.StatsMode
import com.xinxu.calendar.data.TemperatureTally
import com.xinxu.calendar.data.Verdict
import com.xinxu.calendar.data.verdict
import com.xinxu.calendar.ui.calendar.MonthGrid
import com.xinxu.calendar.ui.motion.XinxuMotion
import com.xinxu.calendar.ui.theme.currentColor
import com.xinxu.calendar.ui.theme.recordColor
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * 月统计页（2026-11-26 按 HTML 预览重排）。
 *
 * 这不是"看板"，是**回望**。所以整页仍然没有进度、没有对比上个月、没有排名 ——
 * 只有颜色本身、冷暖的大致构成，和一句话结论（设计红线 4）。
 *
 * 版式改了，但不改它讲事情的顺序：
 * 1. **结论卡** —— 一句话，放在最上面当标题用（HTML 的 .concl-card）；
 * 2. **整月的颜色** —— 按真实日历铺成 7 列方阵（不再是"只排涂过的日子"），
 *    留白也是这个月的一部分；
 * 3. **冷暖构成** —— 一条比例条 + 图例；
 * 4. **看看这一年** —— 通往年度视图。
 *
 * 2026-11-29 按用户要求做减法：删掉“心绪总览”副标题、右上角的“N 天有颜色”、
 * “一共 N 次”和底部两张计数卡。统计页只讲“颜色本身长什么样”，数字越少越好。
 */

/** 方阵里小方格之间的缝。 */
private val CELL_GAP = 5.dp

/** 方阵错峰：每格比前一格晚这么多，最多累计到 [MOSAIC_STAGGER_CAP]。 */
private const val MOSAIC_STAGGER = 0.012f
private const val MOSAIC_STAGGER_CAP = 0.30f

@Composable
fun MonthStatsScreen(
    stats: MonthStats,
    onClose: () -> Unit,
    onOpenYear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableStateOf(StatsMode.BY_COLOR_COUNT) }
    val scheme = MaterialTheme.colorScheme
    val daysByDate = remember(stats) { stats.coloredDays.associateBy { it.date } }
    val grid = remember(stats.yearMonth) { MonthGrid.of(stats.yearMonth) }
    val tally = stats.tally(mode)

    Surface(modifier = modifier.fillMaxSize(), color = scheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Surface 的底色已经画到状态栏 / 手势条底下；只有内容避开系统栏。
                .windowInsetsPadding(WindowInsets.systemBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            SheetHeader(
                title = "${stats.yearMonth.year} 年 ${stats.yearMonth.monthValue} 月",
                onClose = onClose,
                titleFontSize = 30.sp,
            )

            ModeSegmented(mode = mode, onChange = { mode = it })

            ConclusionCard(stats = stats, mode = mode)

            SectionLabel(title = "整 月 的 颜 色")
            Spacer(Modifier.height(8.dp))
            ColorMosaic(grid = grid, daysByDate = daysByDate, mode = mode)

            Spacer(Modifier.height(26.dp))
            SectionLabel(title = "冷 暖 构 成")
            Spacer(Modifier.height(10.dp))
            TemperatureBar(tally = tally)
            Spacer(Modifier.height(10.dp))
            TallyLegend(tally = tally)

            Spacer(Modifier.height(26.dp))
            YearEntryButton(onOpenYear = onOpenYear)

            Spacer(Modifier.height(36.dp))
        }
    }
}

// ---------------------------------------------------------------- 头部

/**
 * 两张"页内页"（统计 / 年视图）共用的顶栏样式：圆钮 + 标题 +（可选）副标题。
 *
 * [subtitle] 传 null 时不占位 —— 统计页按用户要求去掉了「心绪总览」，
 * 空出来的视觉重量交给放大后的标题（[titleFontSize]），一行就够。
 */
@Composable
internal fun SheetHeader(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleFontSize: TextUnit = 21.sp,
    trailing: @Composable (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(50))
                .background(scheme.surfaceVariant)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            ChevronBack(color = scheme.onSurface)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = titleFontSize,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = scheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

/** 手绘的返回箭头（"‹"）。不引图标库，也不用会糊成脏点的字符。 */
@Composable
internal fun ChevronBack(color: Color) {
    Canvas(Modifier.size(18.dp)) {
        val w = size.minDimension * 0.16f
        drawLine(color, Offset(size.width * 0.68f, 0f), Offset(size.width * 0.3f, size.height / 2f), w, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.3f, size.height / 2f), Offset(size.width * 0.68f, size.height), w, StrokeCap.Round)
    }
}

/** 统计页的段标题：一行字距拉开的说明。右侧的计数在 2026-11-29 按用户要求全部去掉。 */
@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
    )
}

// ---------------------------------------------------------------- 口径切换

/** 两种统计口径。文案用 HTML 预览里的说法，比原来的「按颜色 / 按天」更好懂。 */
private val StatsMode.uiLabel: String
    get() = when (this) {
        StatsMode.BY_COLOR_COUNT -> "按全部颜色"
        StatsMode.BY_DAY_LEAD -> "按当天第一个颜色"
    }

@Composable
private fun ModeSegmented(mode: StatsMode, onChange: (StatsMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 16.dp)
            .clip(RoundedCornerShape(50))
            .background(scheme.surfaceVariant)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        StatsMode.entries.forEach { candidate ->
            val selected = candidate == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) scheme.primary else Color.Transparent)
                    .clickable { onChange(candidate) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = candidate.uiLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 结论卡

/**
 * 结论卡：整块主题浅容器底 + 大字结论 + 一句解释来源的副句。
 *
 * 它取代了原来页面最下面那行小字结论。放上去是因为 —— 这一页最该被记住的就是这一句，
 * 让它在最上面当标题，比让它沉在滚动区底部强。
 */
@Composable
private fun ConclusionCard(stats: MonthStats, mode: StatsMode) {
    val scheme = MaterialTheme.colorScheme
    val verdict = stats.verdict(mode)
    val tally = stats.tally(mode)

    val sub = when {
        stats.isEmpty -> "空着也没关系，想起来再涂"
        tally.warm > tally.cool -> "${mode.uiLabel}统计，暖色更多"
        tally.cool > tally.warm -> "${mode.uiLabel}统计，冷色更多"
        else -> "两边差不多，说不清是哪一种"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(scheme.primaryContainer)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Text(
            text = verdict.label,
            fontSize = 26.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
            color = scheme.onPrimaryContainer,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = sub,
            fontSize = 11.5.sp,
            color = scheme.onPrimaryContainer.copy(alpha = 0.78f),
        )
    }
    Spacer(Modifier.height(18.dp))
}

// ---------------------------------------------------------------- 颜色方阵

/**
 * 整月的颜色，按**真实日历**铺成 7 列（2026-11-26 改）。
 *
 * 原来只排"涂过色的日子"，好处是不出现空框；但代价是看不出"这个月哪几天是空的"——
 * 而这张图讲的本来就该是"我走过的这一个月"，留白和颜色一样是它的一部分。
 * 上下个月补进来的格子保持透明，不画框，免得被误读成"这天没记录"。
 */
@Composable
private fun ColorMosaic(
    grid: MonthGrid,
    daysByDate: Map<LocalDate, DayEntry>,
    mode: StatsMode,
) {
    // 整页共享一个 0→1 的进度，每格按序号取自己那一段 —— 与翻月网格错峰同一套做法。
    val enter = remember { Animatable(0f) }
    LaunchedEffect(grid.yearMonth) {
        enter.snapTo(0f)
        enter.animateTo(1f, androidx.compose.animation.core.tween(360))
    }
    val enterState = remember { enter.asState() }

    var index = 0
    Column(verticalArrangement = Arrangement.spacedBy(CELL_GAP)) {
        grid.weeks.forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CELL_GAP),
            ) {
                week.forEach { date ->
                    val inMonth = date.month == grid.yearMonth.month && date.year == grid.yearMonth.year
                    val myIndex = if (inMonth) index++ else 0
                    val stagger = (myIndex * MOSAIC_STAGGER).coerceAtMost(MOSAIC_STAGGER_CAP)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .graphicsLayer {
                                val t = enterState.value
                                val p = ((t - stagger) / 0.55f).coerceIn(0f, 1f)
                                alpha = p
                                val s = 0.72f + 0.28f * p
                                scaleX = s
                                scaleY = s
                            },
                    ) {
                        if (inMonth) {
                            MosaicCell(
                                entry = daysByDate[date],
                                mode = mode,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MosaicCell(entry: DayEntry?, mode: StatsMode, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val allColors = entry?.colorIds.orEmpty().mapNotNull { recordColor(entry, it) }
    // 「按当天第一个颜色」时，一格只画一块；「按全部颜色」时一格内竖着等分。
    val colors = if (mode == StatsMode.BY_DAY_LEAD) allColors.take(1) else allColors

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (colors.isEmpty()) scheme.surfaceVariant else Color.Transparent),
    ) {
        colors.forEach { color ->
            Box(Modifier.weight(1f).fillMaxHeight().background(color))
        }
    }
}

// ---------------------------------------------------------------- 冷暖构成

/**
 * 冷暖构成条。颜色取自十二色本身（朱红 / 深海 / 云灰），不另配"图表色" ——
 * 屏幕上所有的色相都应该来自那套色板，否则这一条会显得跟整个应用不是一套东西。
 *
 * 三段宽度各自 `animateFloatAsState` 过渡：切口径时不是"啪"地重排，而是"长出来 / 缩回去"。
 */
@Composable
private fun TemperatureBar(tally: TemperatureTally) {
    val scheme = MaterialTheme.colorScheme
    val warmColor = Palette.byId("warm_flame")?.currentColor() ?: scheme.primary
    val coolColor = Palette.byId("cool_deep")?.currentColor() ?: scheme.secondary
    val neutralColor = Palette.byId("neutral_cloud")?.currentColor() ?: scheme.outline

    val total = tally.total
    val warmTarget = if (total == 0) 0f else tally.warm.toFloat() / total
    val coolTarget = if (total == 0) 0f else tally.cool.toFloat() / total
    val neutralTarget = if (total == 0) 0f else tally.neutral.toFloat() / total

    val warm by animateFloatAsState(warmTarget, XinxuMotion.spatialSoft(), label = "warmShare")
    val cool by animateFloatAsState(coolTarget, XinxuMotion.spatialSoft(), label = "coolShare")
    val neutral by animateFloatAsState(neutralTarget, XinxuMotion.spatialSoft(), label = "neutralShare")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .clip(RoundedCornerShape(50))
            .background(scheme.surfaceVariant),
    ) {
        Row(Modifier.fillMaxSize()) {
            if (warm > 0.001f) Box(Modifier.weight(warm).fillMaxHeight().background(warmColor))
            if (cool > 0.001f) Box(Modifier.weight(cool).fillMaxHeight().background(coolColor))
            // 中性段刻意压淡：它不表达冷暖，只是把 100% 补齐。
            if (neutral > 0.001f) {
                Box(Modifier.weight(neutral).fillMaxHeight().background(neutralColor.copy(alpha = 0.35f)))
            }
        }
    }
}

/** 图例：三段各一个色点 + 百分比。百分比只是"构成"，不是"完成度"。 */
@Composable
private fun TallyLegend(tally: TemperatureTally) {
    val scheme = MaterialTheme.colorScheme
    val warmColor = Palette.byId("warm_flame")?.currentColor() ?: scheme.primary
    val coolColor = Palette.byId("cool_deep")?.currentColor() ?: scheme.secondary
    val neutralColor = Palette.byId("neutral_cloud")?.currentColor() ?: scheme.outline

    val total = tally.total
    if (total == 0) {
        Text(
            text = "这个月还没有可以统计的颜色",
            fontSize = 11.sp,
            color = scheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
        return
    }

    val warmPct = (tally.warm * 100f / total).roundToInt()
    val coolPct = (tally.cool * 100f / total).roundToInt()
    val neutralPct = (100 - warmPct - coolPct).coerceAtLeast(0)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        LegendItem(color = warmColor, label = "暖", percent = warmPct)
        LegendItem(color = coolColor, label = "冷", percent = coolPct)
        LegendItem(color = neutralColor.copy(alpha = 0.35f), label = "中性", percent = neutralPct)
    }
}

@Composable
private fun LegendItem(color: Color, label: String, percent: Int) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text = label, fontSize = 11.sp, color = scheme.onSurfaceVariant)
        Spacer(Modifier.width(5.dp))
        Text(
            text = "$percent%",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface,
        )
    }
}

// ---------------------------------------------------------------- 全年入口

@Composable
private fun YearEntryButton(onOpenYear: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.primaryContainer)
            .clickable(onClick = onOpenYear),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CalendarGlyph(color = scheme.onPrimaryContainer)
            Spacer(Modifier.width(8.dp))
            Text(
                text = "看看这一年",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onPrimaryContainer,
            )
        }
    }
}

/** 手绘的小日历（外框 + 顶部两个挂钩 + 一条横线）。 */
@Composable
private fun CalendarGlyph(color: Color) {
    Canvas(Modifier.size(17.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.72f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.16f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
        )
        drawLine(color, Offset(w * 0.2f, h * 0.08f), Offset(w * 0.2f, h * 0.24f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.8f, h * 0.08f), Offset(w * 0.8f, h * 0.24f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.14f, h * 0.44f), Offset(w * 0.86f, h * 0.44f), stroke, StrokeCap.Round)
    }
}

/**
 * 一个月一天都没涂时的提示（保留原文案）。
 *
 * 设计红线 2 的直接体现：**留白不是失败**。不写"本月未记录"，也不写"快去记录吧"。
 * 现在这句话活在结论卡里（"这个月还空着" + "空着也没关系，想起来再涂"），
 * 这个函数保留给将来别处复用。
 */
@Composable
@Suppress("unused")
private fun EmptyMonthHint() {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 60.dp)) {
        Text(
            text = "这个月还是空的",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "时光正在等待被涂上第一抹色彩",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
    }
}
