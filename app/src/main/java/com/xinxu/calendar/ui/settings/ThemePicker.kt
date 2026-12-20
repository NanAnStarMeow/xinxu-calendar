package com.xinxu.calendar.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.xinxu.calendar.ui.stats.ChevronBack
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import androidx.compose.foundation.isSystemInDarkTheme
import com.xinxu.calendar.ui.motion.XinxuMotion
import com.xinxu.calendar.ui.theme.AccentStore
import com.xinxu.calendar.ui.theme.Accents
import com.xinxu.calendar.data.Oklch
import com.xinxu.calendar.ui.theme.DisplayFontOption
import com.xinxu.calendar.ui.theme.DisplayFontStore
import com.xinxu.calendar.ui.theme.panelContainer
import com.xinxu.calendar.ui.theme.ThemeEngine

/**
 * 主题选择器（2026-11-28 按 dsh-Go 的外观页重做；2026-11-30 扩成「主题」）。
 *
 * 三颗预设色点（紫 / 靛 / 陶）+ 一颗**色轮**。点色轮切到自定义，下面展开
 * 一条色相条和六颗推荐色；拖色相或点推荐色的那一刻，整个界面就跟着变 ——
 * 设置页自己就是预览。
 *
 * ## 2026-12-20：主题页换配色 + 日期字体
 *
 * 配色是下面这套 [AccentPicker]，一个种子染整个软件；再下面「字体」可选日期展示字
 * 用默认的衬线，还是跟随手机系统字体（只动月份大标题和日期数字，正文不动）。
 * （2026-12-20：首页收成「月帖」之后，原来的时尚 / 轻简两套布局选择器已删除。）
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
 * - 首页收成「月帖」这一套之后，这里换配色，另外加了一组「字体」：默认 / 跟随系统。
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
                // 背景已经由外层 Surface 铺到状态栏 / 手势条底下；内容自己让开系统栏。
                .windowInsetsPadding(WindowInsets.systemBars)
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
                        text = "换一套种子色与日期字体；十二色不动",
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

                Spacer(Modifier.height(18.dp))

                SectionLabel("字体")
                DisplayFontPicker()

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/**
 * 字体口径选择：两张并排的预览卡，卡片里的「20 十二月」就用那套字体来画。
 *
 * 只改日期展示字（月份大标题、日历格数字、日帖头大号日期），不动正文和按钮 ——
 * 和 [DisplayFontStore] 里说的一致。选中即生效，没有单独的保存键。
 */
@Composable
private fun DisplayFontPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val current = DisplayFontStore.option
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FontOptionCard(
            option = DisplayFontOption.Default,
            sampleFamily = FontFamily.Serif,
            caption = "衬线日期字",
            selected = current == DisplayFontOption.Default,
            onClick = { DisplayFontStore.setOption(context, DisplayFontOption.Default) },
            modifier = Modifier.weight(1f),
        )
        FontOptionCard(
            option = DisplayFontOption.System,
            sampleFamily = FontFamily.Default,
            caption = "手机自己的字体",
            selected = current == DisplayFontOption.System,
            onClick = { DisplayFontStore.setOption(context, DisplayFontOption.System) },
            modifier = Modifier.weight(1f),
        )
    }
}

/** 字体选择里的一张卡：上面是那套字体的日期样张，下面是选项名和小说明。 */
@Composable
private fun FontOptionCard(
    option: DisplayFontOption,
    sampleFamily: FontFamily,
    caption: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val background = if (selected) scheme.primaryContainer else scheme.panelContainer
    val foreground = if (selected) scheme.onPrimaryContainer else scheme.onSurface
    val secondary = if (selected) {
        scheme.onPrimaryContainer.copy(alpha = 0.72f)
    } else {
        scheme.onSurfaceVariant
    }
    val edge = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.55f)
    Column(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(if (selected) 1.6.dp else 1.dp, edge, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .semantics {
                contentDescription = "日期字体：${option.label}"
                this.selected = selected
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "20",
                fontFamily = sampleFamily,
                fontSize = 25.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
                color = foreground,
                maxLines = 1,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "十二月",
                fontFamily = sampleFamily,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = foreground,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            SelectedMark(selected = selected)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = option.label,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = foreground,
        )
        Text(
            text = caption,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            color = secondary,
        )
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
