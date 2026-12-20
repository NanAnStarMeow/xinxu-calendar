package com.xinxu.calendar.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.xinxu.calendar.ui.stats.ChevronBack
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import androidx.compose.foundation.isSystemInDarkTheme
import com.xinxu.calendar.ui.motion.XinxuMotion
import com.xinxu.calendar.ui.theme.AccentStore
import com.xinxu.calendar.ui.theme.Accents
import com.xinxu.calendar.data.Oklch
import com.xinxu.calendar.ui.theme.HomeLayout
import com.xinxu.calendar.ui.theme.LayoutStore
import com.xinxu.calendar.ui.theme.ThemeEngine
import com.xinxu.calendar.ui.theme.panelContainer

/**
 * 主题选择器（2026-11-28 按 dsh-Go 的外观页重做；2026-11-30 扩成「主题」）。
 *
 * 三颗预设色点（紫 / 靛 / 陶）+ 一颗**色轮**。点色轮切到自定义，下面展开
 * 一条色相条和六颗推荐色；拖色相或点推荐色的那一刻，整个界面就跟着变 ——
 * 设置页自己就是预览。
 *
 * ## 2026-11-30：「主题色」→「主题」，下面多一块「首页布局」
 *
 * 用户要求把设置里的「主题色」改叫「主题」，并把**现在的首页布局**作为一个主题
 * 加进来。所以这一页现在分两块：
 *
 * - **配色**：下面这套 [AccentPicker]，一个种子染整个软件；
 * - **首页布局**：[HomeLayoutPicker]，两套：「时尚」（更多 Material 3 expressive）
 *   和「轻简」（最初的一代设计，更简约）。选中即换摆法。
 *
 * 两块共用同一个"选中即生效"的语言：配色点下去整屏变色，布局点下去首页换摆法。
 *
 * ## 为什么不只是"换主色"
 *
 * 选中的种子会由 [ThemeEngine] 推出一整套颜色：强调色的深浅两级、容器，
 * 以及页面 / 面板 / 卡片 / 描边的**中性色**（明度不变，只换色相）。
 * 十二色色板不参与 —— 那是记录数据，见 `Theme.kt` 里那段说明。
 *
 * ## 色轮为什么画成彩虹环 + 中间一颗色点
 *
 * 环表示"可选的范围"，中间那颗表示"你现在这颗"。只画一圈彩虹的话，
 * 用户看不出当前自定义色是什么，还得去下面色相条上找圆点。
 */
@Composable
fun AccentPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // 左右各留一点：选中那颗会放大 1.16 并套一圈，贴边会被裁掉。
                .padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Accents.all.forEach { preset ->
                ThemeDot(
                    label = preset.name,
                    fill = preset.light.primary,
                    selected = !AccentStore.isCustom && AccentStore.presetId == preset.id,
                    description = "配色 ${preset.name}",
                    onClick = { AccentStore.setPreset(context, preset.id) },
                )
            }
            CustomThemeDot(
                selected = AccentStore.isCustom,
                // 切过去时保留当前种子；第一次点就用默认的苔绿。
                onClick = { AccentStore.setCustom(context, AccentStore.customSeed) },
            )
        }

        AnimatedVisibility(
            visible = AccentStore.isCustom,
            enter = expandVertically(animationSpec = XinxuMotion.spatial()) + fadeIn(),
            exit = shrinkVertically(animationSpec = XinxuMotion.spatial()) + fadeOut(),
        ) {
            CustomAccentPanel()
        }
    }
}

/** 一颗预设色点：浅色下的 primary 做样张，选中放大并套两道环。 */
@Composable
private fun ThemeDot(
    label: String,
    fill: Color,
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.16f else 1f,
        animationSpec = XinxuMotion.spatial(),
        label = "accentScale",
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .drawBehind {
                    if (selected) {
                        val r = size.minDimension / 2f
                        drawCircle(scheme.surface, radius = r + 2.dp.toPx(), style = Stroke(2.dp.toPx()))
                        drawCircle(scheme.primary, radius = r + 3.5.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                    }
                }
                .clip(CircleShape)
                .background(fill)
                .clickable(onClick = onClick)
                .semantics { contentDescription = description },
        )
        DotLabel(text = label, selected = selected)
    }
}

/**
 * 自定义那颗：外面一圈彩虹环、中间一个"当前种子"的色点。
 *
 * 色环用 [ThemeEngine.hueStops] 的 13 个采样点，和下面色相条是同一套颜色 ——
 * 环上看到什么、拖到哪，色相条就对得上。
 */
@Composable
private fun CustomThemeDot(selected: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val seed = AccentStore.customSeed
    val preview = remember(seed, dark, scheme) {
        ThemeEngine.previewPrimary(seed, dark, scheme)
    }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.16f else 1f,
        animationSpec = XinxuMotion.spatial(),
        label = "customAccentScale",
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .drawBehind {
                    if (selected) {
                        val r = size.minDimension / 2f
                        drawCircle(scheme.surface, radius = r + 2.dp.toPx(), style = Stroke(2.dp.toPx()))
                        drawCircle(scheme.primary, radius = r + 3.5.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                    }
                }
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = "自定义配色" },
        ) {
            Canvas(Modifier.size(34.dp)) {
                val radius = size.minDimension / 2f
                drawCircle(brush = Brush.sweepGradient(ThemeEngine.hueStops()), radius = radius)
                // 中间留一个孔：环是"可选范围"，中心那颗才是"现在这颗"。
                drawCircle(scheme.surface, radius = radius * 0.62f)
                drawCircle(preview, radius = radius * 0.42f)
            }
        }
        DotLabel(text = "自定义", selected = selected)
    }
}

/** 色点下面那行 9sp 的名字。选中加粗。 */
@Composable
private fun DotLabel(text: String, selected: Boolean) {
    Spacer(Modifier.height(6.dp))
    Text(
        text = text,
        fontSize = 9.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (selected) 1f else 0.75f),
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
    )
}

/**
 * 自定义色面板：一条色相条 + 六颗推荐色。
 *
 * 色相条和推荐色画的都是**守卫之后**的颜色（和真正会用上的主色一致）。
 * 拖动时逐帧写 store、逐帧重组，整屏跟着变色 —— 这就是"自由定义整个软件的色彩"
 * 的手感来源。
 */
@Composable
private fun CustomAccentPanel() {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val seed = AccentStore.customSeed
    val hue = remember(seed) { Oklch.from(seed).h.toFloat() }

    val previews = remember(dark) {
        ThemeEngine.suggestions.map { suggestion ->
            suggestion to ThemeEngine.previewPrimary(
                seed = ThemeEngine.suggestionColor(suggestion),
                dark = dark,
                base = scheme,
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, bottom = 14.dp),
    ) {
        HueBar(
            hue = hue,
            onHueChange = { value ->
                AccentStore.setCustom(context, ThemeEngine.hueSeed(value.toDouble()))
            },
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            previews.forEach { (suggestion, color) ->
                val selected = seed == ThemeEngine.suggestionColor(suggestion)
                SuggestionDot(
                    color = color,
                    selected = selected,
                    description = "推荐色 ${suggestion.name}",
                    onClick = {
                        AccentStore.setCustom(context, ThemeEngine.suggestionColor(suggestion))
                    },
                )
            }
        }
    }
}

/**
 * 一条色相渐变条。
 *
 * 手势用 `awaitEachGesture` 自己写（和调色盘里的 `ColorBar` 同一个理由）：
 * `detectDragGestures` 要等手指移过 touch slop 才生效，"点一下落点"就没反应；
 * 这里按下即定位，符合"点哪跳哪"。
 */
@Composable
private fun HueBar(hue: Float, onHueChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val stops = remember { ThemeEngine.hueStops() }

    // 色相 0° 和 360° 是同一个颜色（红），但**位置**不是一个位置。
    // 拖到最右端时种子色会被归一成 0°，如果圆点直接读 `hue / 360`，它就会从最右
    // 一跳回到最左 —— 用户说的「触底反弹」就是这个。所以显示位置单独存一份
    // 0..360 的连续值：拖动时它跟着手指走，只有外部真的换了色相（点推荐色、
    // 切主题）才同步回来。0 和 360 的差值按 0 处理，不触发同步。
    val shownHue = remember { mutableFloatStateOf(hue) }
    LaunchedEffect(hue) {
        val delta = abs(hue - shownHue.value % 360f)
        if (delta > 0.5f && delta < 359.5f) shownHue.value = hue
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val value = hueAt(down.position.x, size.width)
                    shownHue.value = value
                    onHueChange(value)
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (change.pressed) {
                                val next = hueAt(change.position.x, size.width)
                                shownHue.value = next
                                onHueChange(next)
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        drawRoundRect(
            brush = Brush.horizontalGradient(stops),
            cornerRadius = CornerRadius(size.height / 2f),
        )
        // 圆点：白心 + 一圈淡墨边。轨道是渐变的，Material Slider 没法单色轨道，只能自己画。
        val dotRadius = size.height * 0.34f
        val inset = dotRadius + 2.dp.toPx()
        val x = inset + (shownHue.value / 360f).coerceIn(0f, 1f) * (size.width - inset * 2)
        val center = Offset(x, size.height / 2f)
        drawCircle(Color.White, dotRadius, center)
        drawCircle(
            Color.Black.copy(alpha = 0.18f),
            dotRadius,
            center,
            style = Stroke(1.dp.toPx()),
        )
    }
}

/** 手指横坐标 → 0..360 的色相。右端取 360 而不是 359.9：360° 就是 0°（红），位置却该在最右。 */
private fun hueAt(x: Float, width: Int): Float =
    (x / width).coerceIn(0f, 1f) * 360f

/** 推荐色：一颗实心圆点，选中时外面一圈同色环。 */
@Composable
private fun SuggestionDot(
    color: Color,
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    Canvas(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        val radius = 11.dp.toPx()
        if (selected) {
            drawCircle(color, radius = radius + 4.dp.toPx(), style = Stroke(2.dp.toPx()))
        }
        drawCircle(color, radius = radius)
        drawCircle(
            color = Color.Black.copy(alpha = 0.08f),
            radius = radius,
            style = Stroke(0.5.dp.toPx()),
        )
    }
}

/**
 * 主题页（2026-11-29 从设置页内嵌改成入口全屏页；2026-11-30 扩成「主题」）。
 *
 * 设置页只有一行「主题」，点它才打开这一层。里面分两块：
 *
 * - **配色**：[AccentPicker]，预设三颗 + 自定义色轮，选了立刻整屏生效；
 * - **首页布局**：[HomeLayoutPicker]：「时尚」/「轻简」两套，选中即换摆法。
 *
 * 两块共用「选中即生效」的语言，也都直接长在预览里：整页底色就是 `background`，
 * 拖动色相条、点任意一颗色点，这一页自己先变。
 */
@Composable
fun ThemePickerScreen(onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // 整页底色就是 `background` —— 拖动色相条时它会跟着变，设置项本身就长在预览里，
    // 不需要另做一小块"预览卡"。
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        color = scheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceVariant)
                        .clickable(onClick = onDismiss)
                        .semantics { contentDescription = "返回" },
                    contentAlignment = Alignment.Center,
                ) {
                    ChevronBack(color = scheme.onSurface)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "主题",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "配色与首页布局分开换；十二色不动",
                        fontSize = 11.5.sp,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // 两块内容加起来会超过一屏（自定义面板展开时更明显），交给这一列滚。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                SectionLabel("配色")
                AccentPicker()

                Spacer(Modifier.height(26.dp))

                SectionLabel("首页布局")
                HomeLayoutPicker()

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** 主题页里的小节标题，和设置页的分组标题同一档字号与颜色。 */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 2.dp, bottom = 4.dp),
    )
}

/**
 * 首页布局主题列表：时尚 / 轻简，一张卡一套。
 *
 * 每张卡左边是这套布局的缩略图，右边是名字和一句介绍，选中即有描边和勾。
 */
@Composable
private fun HomeLayoutPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val current = LayoutStore.layout

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HomeLayout.entries.forEach { layout ->
            HomeLayoutCard(
                layout = layout,
                selected = layout.id == current.id,
                onClick = { LayoutStore.select(context, layout.id) },
            )
        }
    }
}

/** 一张布局主题卡：左边一张缩略图（现在的月视图长什么样），右边名字 + 一句描述。 */
@Composable
private fun HomeLayoutCard(
    layout: HomeLayout,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = scheme.panelContainer,
        border = if (selected) BorderStroke(1.5.dp, scheme.primary) else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = "首页布局 ${layout.label}" }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LayoutThumb(layout = layout, selected = selected)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = layout.label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = layout.summary,
                    fontSize = 11.5.sp,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(10.dp))
            SelectedMark(selected = selected)
        }
    }
}

/**
 * 布局缩略图（2026-12-01 按两套布局重绘）。
 *
 * 之前两张卡共用同一个"月历"缩略图，换布局时看不出差别。现在只画**两套布局真正
 * 不一样的三块**：
 *
 * - **页头**：时尚是「大号月份数字 + 今 / 统计 / 齿轮三颗圆钮」；轻简是
 *   「一行小标题 + ▾ + 彩色方块统计 + 齿轮 + 今天」；
 * - **中间月网格**两套一样，画 7×3 格，其中几格涂色；
 * - **底部日面板**：时尚是「大号日期数字 + 两行日期信息 + 写备注胶囊」；
 *   轻简是「竖色标 + 两行字 + 铅笔」。
 *
 * 缩略图里的强调色都取当前主题色（`primary`），不引用十二色 —— 它表达的是**布局**，
 * 不该暗示这个布局和某几种颜色绑在一起。
 */
@Composable
private fun LayoutThumb(layout: HomeLayout, selected: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val panelColor = scheme.panelContainer
    // 固定几格当作"这个月涂过色"，只读，不需要每帧重建。
    val painted = remember { setOf(0 to 2, 1 to 4, 2 to 0, 2 to 5) }
    val strong = if (selected) 0.9f else 0.72f

    Canvas(Modifier.size(width = 54.dp, height = 60.dp)) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            color = scheme.surfaceVariant,
            cornerRadius = CornerRadius(10.dp.toPx()),
        )

        // ---- 页头：两套布局区别最大的地方 ----
        val headerY = h * 0.10f
        when (layout) {
            HomeLayout.Classic -> {
                // 大号月份数字：一块厚实的字身
                drawRoundRect(
                    color = scheme.onSurface.copy(alpha = strong),
                    topLeft = Offset(w * 0.12f, headerY - 2.2.dp.toPx()),
                    size = Size(3.6.dp.toPx(), 4.6.dp.toPx()),
                    cornerRadius = CornerRadius(0.8.dp.toPx()),
                )
                // 「2026 · 丙午马年」副行
                drawRoundRect(
                    color = scheme.onSurfaceVariant.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.12f, headerY + 3.2.dp.toPx()),
                    size = Size(w * 0.24f, 1.1.dp.toPx()),
                    cornerRadius = CornerRadius(0.55.dp.toPx()),
                )
                // 今 / 统计 / 齿轮
                val cy = headerY
                drawCircle(
                    scheme.onSurfaceVariant.copy(alpha = 0.35f),
                    1.7.dp.toPx(),
                    Offset(w * 0.64f, cy),
                )
                drawCircle(
                    scheme.primary.copy(alpha = strong),
                    2.0.dp.toPx(),
                    Offset(w * 0.77f, cy),
                )
                drawCircle(
                    scheme.onSurfaceVariant.copy(alpha = 0.35f),
                    1.7.dp.toPx(),
                    Offset(w * 0.90f, cy),
                )
            }

            HomeLayout.Legacy -> {
                // 一行小标题 + ▾
                drawRoundRect(
                    color = scheme.onSurface.copy(alpha = strong),
                    topLeft = Offset(w * 0.10f, headerY - 1.dp.toPx()),
                    size = Size(w * 0.30f, 1.9.dp.toPx()),
                    cornerRadius = CornerRadius(0.9.dp.toPx()),
                )
                drawPath(
                    path = Path().apply {
                        moveTo(w * 0.44f, headerY - 1.dp.toPx())
                        lineTo(w * 0.50f, headerY - 1.dp.toPx())
                        lineTo(w * 0.47f, headerY + 2.4.dp.toPx())
                        close()
                    },
                    color = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                )
                // 彩色方块统计 + 齿轮 + 今天
                val cy = headerY
                drawRoundRect(
                    color = scheme.primary.copy(alpha = strong),
                    topLeft = Offset(w * 0.64f - 1.6.dp.toPx(), cy - 1.6.dp.toPx()),
                    size = Size(3.2.dp.toPx(), 3.2.dp.toPx()),
                    cornerRadius = CornerRadius(0.9.dp.toPx()),
                )
                drawCircle(
                    scheme.onSurfaceVariant.copy(alpha = 0.35f),
                    1.7.dp.toPx(),
                    Offset(w * 0.76f, cy),
                )
                drawRoundRect(
                    color = scheme.onSurfaceVariant.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.86f, cy - 0.7.dp.toPx()),
                    size = Size(w * 0.10f, 1.4.dp.toPx()),
                    cornerRadius = CornerRadius(0.7.dp.toPx()),
                )
            }
        }

        // ---- 月网格（两套一样）----
        val cols = 7
        val rows = 3
        val left = w * 0.12f
        val right = w * 0.88f
        val top = h * 0.30f
        val bottom = h * 0.64f
        val gap = 1.0.dp.toPx()
        val cell = (right - left) / cols - gap
        val rowStep = (bottom - top) / (rows - 1)
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                drawRoundRect(
                    color = if ((row to col) in painted) {
                        scheme.primary.copy(alpha = if (selected) 0.8f else 0.5f)
                    } else {
                        scheme.onSurfaceVariant.copy(alpha = 0.18f)
                    },
                    topLeft = Offset(left + col * (cell + gap), top + row * rowStep - cell / 2f),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(0.7.dp.toPx()),
                )
            }
        }

        // ---- 底部日面板：两套布局的第二个差别 ----
        val panelTop = h * 0.72f
        val panelHeight = h * 0.22f
        drawRoundRect(
            color = panelColor,
            topLeft = Offset(w * 0.07f, panelTop),
            size = Size(w * 0.86f, panelHeight),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )
        when (layout) {
            HomeLayout.Classic -> {
                // 大号日期数字
                drawRoundRect(
                    color = scheme.onSurface.copy(alpha = strong),
                    topLeft = Offset(w * 0.14f, panelTop + panelHeight * 0.22f),
                    size = Size(4.2.dp.toPx(), 6.2.dp.toPx()),
                    cornerRadius = CornerRadius(0.8.dp.toPx()),
                )
                // 星期 / 农历两行
                drawRoundRect(
                    color = scheme.onSurfaceVariant.copy(alpha = 0.42f),
                    topLeft = Offset(w * 0.33f, panelTop + panelHeight * 0.26f),
                    size = Size(w * 0.28f, 1.0.dp.toPx()),
                    cornerRadius = CornerRadius(0.5.dp.toPx()),
                )
                drawRoundRect(
                    color = scheme.onSurfaceVariant.copy(alpha = 0.42f),
                    topLeft = Offset(w * 0.33f, panelTop + panelHeight * 0.50f),
                    size = Size(w * 0.22f, 1.0.dp.toPx()),
                    cornerRadius = CornerRadius(0.5.dp.toPx()),
                )
                // 写备注胶囊
                drawRoundRect(
                    color = scheme.primary.copy(alpha = 0.22f),
                    topLeft = Offset(w * 0.66f, panelTop + panelHeight * 0.22f),
                    size = Size(w * 0.18f, panelHeight * 0.34f),
                    cornerRadius = CornerRadius(panelHeight * 0.17f),
                )
            }

            HomeLayout.Legacy -> {
                // 竖色标
                drawRoundRect(
                    color = scheme.primary.copy(alpha = strong),
                    topLeft = Offset(w * 0.13f, panelTop + panelHeight * 0.20f),
                    size = Size(2.2.dp.toPx(), panelHeight * 0.58f),
                    cornerRadius = CornerRadius(1.1.dp.toPx()),
                )
                // 日期行 / 色名·农历行
                drawRoundRect(
                    color = scheme.onSurface.copy(alpha = 0.5f),
                    topLeft = Offset(w * 0.23f, panelTop + panelHeight * 0.26f),
                    size = Size(w * 0.30f, 1.1.dp.toPx()),
                    cornerRadius = CornerRadius(0.55.dp.toPx()),
                )
                drawRoundRect(
                    color = scheme.onSurfaceVariant.copy(alpha = 0.42f),
                    topLeft = Offset(w * 0.23f, panelTop + panelHeight * 0.52f),
                    size = Size(w * 0.24f, 1.0.dp.toPx()),
                    cornerRadius = CornerRadius(0.5.dp.toPx()),
                )
                // 铅笔
                drawCircle(
                    scheme.onSurfaceVariant.copy(alpha = 0.45f),
                    1.6.dp.toPx(),
                    Offset(w * 0.85f, panelTop + panelHeight * 0.35f),
                )
            }
        }
    }
}

/** 卡片右端的选择标记：选中 = 主题色实心圆 + 白勾，未选中 = 一圈淡描边。 */
@Composable
private fun SelectedMark(selected: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Canvas(Modifier.size(20.dp)) {
        val radius = size.minDimension / 2f
        if (!selected) {
            drawCircle(
                color = scheme.onSurfaceVariant.copy(alpha = 0.3f),
                radius = radius - 0.75.dp.toPx(),
                style = Stroke(1.5.dp.toPx()),
            )
            return@Canvas
        }
        drawCircle(color = scheme.primary, radius = radius)
        val side = size.minDimension
        drawPath(
            path = Path().apply {
                moveTo(side * 0.28f, side * 0.52f)
                lineTo(side * 0.45f, side * 0.69f)
                lineTo(side * 0.73f, side * 0.34f)
            },
            color = scheme.onPrimary,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
