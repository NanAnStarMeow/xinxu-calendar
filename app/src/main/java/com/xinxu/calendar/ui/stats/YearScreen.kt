package com.xinxu.calendar.ui.stats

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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xinxu.calendar.data.DayEntry
import com.xinxu.calendar.ui.calendar.MonthGrid
import com.xinxu.calendar.ui.motion.XinxuMotion
import com.xinxu.calendar.ui.theme.recordColor
import com.xinxu.calendar.ui.theme.panelContainer
import java.time.LocalDate
import java.time.YearMonth

/**
 * 年度视图（2026-11-26 按 HTML 预览重写）。
 *
 * ## 为什么整页换掉
 *
 * 原来是"8 列、一格一天"的整年色墙。它很密、很好看，但有一个实际问题：
 * **认不出月份**。一格一天铺到底，除了行尾那点小字，没有任何"这是几月"的抓手；
 * 而人来这里最常做的事恰恰是"跳到某个月再看看"。
 *
 * 现在改成 12 张**月卡**：每张卡里是那个月的真实日历布局（7 列），一眼能对上月份；
 * 当前月的卡片是主题浅底 + 描边；按住会缩一下。点任意一张就跳过去。
 *
 * ## 与别处一致的两条
 *
 * - 格子用**涂色当时的快照色**（`recordColor`），改色板不会让这一年变样；
 * - 一天多色就把格子横向等分 —— 与日历格里的色条、统计页的方阵同一套语义。
 */
@Composable
fun YearScreen(
    year: Int,
    entries: List<DayEntry>,
    onYearChange: (Int) -> Unit,
    onPickMonth: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val byDate = remember(entries) { entries.associateBy { it.date } }
    val today = remember { LocalDate.now() }
    val hasAnyColor = entries.any { it.colorIds.isNotEmpty() }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Surface 的底色已经画到状态栏 / 手势条底下；只有内容避开系统栏。
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 18.dp),
        ) {
            SheetHeader(
                title = "$year 年",
                subtitle = "点一个月跳过去",
                onClose = onClose,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        YearArrow(left = true, onClick = { onYearChange(year - 1) })
                        Spacer(Modifier.width(2.dp))
                        YearArrow(left = false, onClick = { onYearChange(year + 1) })
                    }
                },
            )

            if (!hasAnyColor) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                ) {
                    Text(
                        text = "这一年还没有颜色",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "想记的时候，点开任意一个月涂一笔就好。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(count = 12) { index ->
                    val monthValue = index + 1
                    MonthCard(
                        year = year,
                        month = monthValue,
                        byDate = byDate,
                        isCurrent = year == today.year && monthValue == today.monthValue,
                        onClick = { onPickMonth(monthValue) },
                    )
                }
            }
        }
    }
}

/**
 * 一张月卡：月份 + 涂色天数 + 那个月的迷你日历。
 *
 * 当前月用主题浅底 + 2dp 描边；按住缩到 0.96，松手弹回 —— 这一下是"我按到卡了"的回应，
 * 也是这一页唯一的动效。
 */
@Composable
private fun MonthCard(
    year: Int,
    month: Int,
    byDate: Map<LocalDate, DayEntry>,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val grid = remember(year, month) { MonthGrid.of(YearMonth.of(year, month)) }
    val coloredDays = remember(grid, byDate) {
        grid.cells.count { date ->
            val entry = byDate[date]
            date.monthValue == month && !entry?.colorIds.isNullOrEmpty()
        }
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = XinxuMotion.spatial(),
        label = "monthCardPress",
    )

    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(if (isCurrent) scheme.primaryContainer else scheme.panelContainer)
            .then(
                if (isCurrent) {
                    Modifier.border(2.dp, scheme.primary, shape)
                } else {
                    Modifier
                },
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = "${month}月",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) scheme.onPrimaryContainer else scheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (coloredDays > 0) "${coloredDays}天" else "",
                fontSize = 9.5.sp,
                color = if (isCurrent) {
                    scheme.onPrimaryContainer.copy(alpha = 0.75f)
                } else {
                    scheme.onSurfaceVariant
                },
            )
        }
        Spacer(Modifier.height(6.dp))
        MiniMonth(grid = grid, byDate = byDate, month = month)
    }
}

/** 一个月的迷你日历：7 列，周一起始，与月视图网格同源（[MonthGrid]）。 */
@Composable
private fun MiniMonth(grid: MonthGrid, byDate: Map<LocalDate, DayEntry>, month: Int) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
        grid.weeks.forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(1.5.dp),
            ) {
                week.forEach { date ->
                    val inMonth = date.monthValue == month
                    val entry = byDate[date]
                    val colors = entry?.colorIds.orEmpty().mapNotNull { recordColor(entry, it) }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(2.5.dp))
                            .background(
                                when {
                                    !inMonth -> Color.Transparent
                                    colors.isEmpty() -> scheme.surfaceVariant
                                    else -> Color.Transparent
                                },
                            ),
                    ) {
                        if (inMonth && colors.isNotEmpty()) {
                            Row(Modifier.fillMaxSize()) {
                                colors.forEach { color ->
                                    Box(Modifier.weight(1f).fillMaxHeight().background(color))
                                }
                            }
                        }
                    }
                }
            }
        }
        // 不足 6 行时补空行：12 张卡要等高，否则同一行里 4 行/6 行的月份底边会参差不齐。
        repeat(6 - grid.weeks.size) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(1.5.dp),
            ) {
                repeat(7) {
                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                }
            }
        }
    }
}

/** 年份左右切换：手绘的尖括号，40dp 点击区。 */
@Composable
private fun YearArrow(left: Boolean, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(10.dp)) {
            val w = size.minDimension * 0.18f
            val inset = size.width * 0.18f
            // left = "<"：竖线在右边、尖在左边；right = ">"：反过来。
            val lineX = if (left) size.width - inset else inset
            val tipX = if (left) inset else size.width - inset
            val top = Offset(lineX, 0f)
            val bottom = Offset(lineX, size.height)
            val tip = Offset(tipX, size.height / 2f)
            drawLine(color, top, tip, w, StrokeCap.Round)
            drawLine(color, tip, bottom, w, StrokeCap.Round)
        }
    }
}
