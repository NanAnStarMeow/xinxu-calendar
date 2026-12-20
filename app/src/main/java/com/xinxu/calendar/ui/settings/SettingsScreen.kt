package com.xinxu.calendar.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xinxu.calendar.ui.motion.HorizontalSlidePage
import com.xinxu.calendar.ui.stats.ChevronBack
import com.xinxu.calendar.ui.theme.panelContainer

/**
 * 设置页（2026-11-29 按用户给的 P3 参考图重做）。
 *
 * 从上一版的**行式列表**改回**分组卡片**：
 *
 * - 大标题「设置」+ 返回圆钮（这一页是覆盖层，必须能退回去）；
 * - 灰色分组小标题（个性化 / 备份还原）；
 * - 每组内的每个入口各自一张白色圆角卡片，卡片之间以小间距隔开（首尾大圆角、相邻小圆角），行内是「图标 + 标题 / 副标题 + 箭头」。
 *
 * ## 为什么「主题」变成一行入口
 *
 * 上一版把四颗色点和自定义色相条直接摊在设置页里。用户这次要求按 P3 的层级
 * （主题只是「个性化」下面的一行）收成入口 —— 点开是一个全屏页，里面才是
 * 完整的选择器。色盘仍然是原来的调色盘页。
 *
 * 2026-12-20：首页收成「月帖」这一套之后，主题页不再分「时尚 / 轻简」两套布局，
 * 只留配色。统计的入口从首页页头收进这里（「回顾」组），原来的月度 / 年度视图不变。
 *
 * 深色模式**仍然没有开关**（按需求刻意不加）：它继续跟随系统。
 */
@Composable
fun SettingsScreen(
    busy: Boolean,
    message: String?,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenColorLab: () -> Unit,
    onOpenStats: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val themePickerOpen = remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        // 背景用 surfaceVariant（比页面背景深一档），卡片用项目自己的 panelContainer，
        // 和 P3 一样是「浅灰底 + 白卡片」的层次；两边同色温，不会一冷一暖。
        Surface(modifier = Modifier.fillMaxSize(), color = scheme.surfaceVariant) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            // 页头：返回 + 大标题。副标题（"纯本地，没有账号"）按 P3 去掉，
            // 那句话已经写在导出的提示和页面文案里，不需要在标题下再挂一行。
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(scheme.panelContainer)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    ChevronBack(color = scheme.onSurface)
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    text = "设置",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                    color = scheme.onSurface,
                )
            }

            SettingsGroup(
                title = "个性化",
                items = listOf(
                    SettingsItem(
                        icon = KubaiGlyph.Palette,
                        title = "主题",
                        subtitle = "换一套种子色，整套界面跟着染",
                        onClick = { themePickerOpen.value = true },
                    ),
                    SettingsItem(
                        icon = KubaiGlyph.SwatchBook,
                        title = "色盘",
                        subtitle = "自定义12色块",
                        onClick = onOpenColorLab,
                    ),
                ),
            )

            Spacer(Modifier.height(24.dp))

            SettingsGroup(
                title = "回顾",
                items = listOf(
                    SettingsItem(
                        icon = KubaiGlyph.Stats,
                        title = "统计",
                        subtitle = "回看这个月的颜色与足迹",
                        onClick = onOpenStats,
                    ),
                ),
            )

            Spacer(Modifier.height(24.dp))

            SettingsGroup(
                title = "备份还原",
                items = listOf(
                    SettingsItem(
                        icon = KubaiGlyph.Export,
                        title = "导出",
                        subtitle = "将所有记录导出为一个JSON文件",
                        enabled = !busy,
                        onClick = onExport,
                    ),
                    SettingsItem(
                        icon = KubaiGlyph.Import,
                        title = "导入",
                        subtitle = "导入已有的JSON文件",
                        enabled = !busy,
                        onClick = onImport,
                    ),
                ),
            )

            if (message != null) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = message,
                    fontSize = 11.5.sp,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }

            Spacer(Modifier.height(40.dp))
        }
    }

        HorizontalSlidePage(
            visible = themePickerOpen.value,
            onDismiss = { themePickerOpen.value = false },
        ) {
            ThemePickerScreen(onDismiss = { themePickerOpen.value = false })
        }
    }
}

private val GroupOuterRadius = 20.dp
private val GroupInnerRadius = 6.dp
private val GroupItemGap = 3.dp

private data class SettingsItem(
    val icon: KubaiGlyph,
    val title: String,
    val subtitle: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** 分组内第 [index] 项的圆角：组外侧使用大圆角，项与项相邻处使用小圆角。 */
private fun segmentedCardShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) GroupOuterRadius else GroupInnerRadius
    val bottom = if (index == count - 1) GroupOuterRadius else GroupInnerRadius
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom,
    )
}

/**
 * 一组设置：灰色小标题 + 多张独立分段卡片，彼此以小空白隔开。
 *
 * 卡片用 `panelContainer` —— 浅色取 surfaceContainerLowest，深色取 surfaceContainerLow。
 * 它和底部面板是同一个项目级角色，主题引擎会把它染成和背景同色温；深色时不会
 * 再误用 M3 最暗的 surfaceContainerLowest 当浮起卡片。
 */
@Composable
private fun SettingsGroup(
    title: String,
    items: List<SettingsItem>,
) {
    Column {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(GroupItemGap)) {
            items.forEachIndexed { index, item ->
                SettingsRowCard(
                    item = item,
                    shape = segmentedCardShape(index, items.size),
                )
            }
        }
    }
}

/** 一行设置卡片：图标 + 标题/副标题 + 箭头。整卡可点，按圆角裁剪点击波纹。 */
@Composable
private fun SettingsRowCard(
    item: SettingsItem,
    shape: RoundedCornerShape,
) {
    val scheme = MaterialTheme.colorScheme
    val alpha = if (item.enabled) 1f else 0.45f
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = scheme.panelContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(enabled = item.enabled, onClick = item.onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                KubaiIcon(
                    glyph = item.icon,
                    color = scheme.onSurfaceVariant.copy(alpha = alpha),
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface.copy(alpha = alpha),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    fontSize = 11.5.sp,
                    color = scheme.onSurfaceVariant.copy(alpha = alpha),
                )
            }
            Spacer(Modifier.width(10.dp))
            RowCaret(color = scheme.onSurfaceVariant.copy(alpha = if (item.enabled) 0.6f else 0.25f))
        }
    }
}

/** 行尾的 ">"。手绘：一个尖角不值得为它多几 MB。 */
@Composable
private fun RowCaret(color: Color) {
    Canvas(Modifier.size(width = 8.dp, height = 14.dp)) {
        drawPath(
            path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(0f, size.height)
            },
            color = color,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
