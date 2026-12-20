package com.xinxu.calendar.ui.calendar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.xinxu.calendar.data.DayEntry
import com.xinxu.calendar.data.DayEntryStore
import com.xinxu.calendar.data.Palette
import com.xinxu.calendar.data.almanac.Almanac
import com.xinxu.calendar.data.isColorlessSlot
import com.xinxu.calendar.ui.components.ColorPicker
import com.xinxu.calendar.ui.components.DayStrip
import com.xinxu.calendar.ui.theme.currentColor
import com.xinxu.calendar.ui.theme.currentSnapshot
import com.xinxu.calendar.ui.theme.displayName
import com.xinxu.calendar.ui.theme.panelContainer
import com.xinxu.calendar.ui.theme.recordColor
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** 表头与日帖头都用这一份。周从周一开始，日帖头说完整星期。 */
private val HOME_WEEKDAYS = listOf("一", "二", "三", "四", "五", "六", "日")
private val HOME_WEEKDAY_NAMES = listOf("星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日")
private val HOME_MONTH_NAMES = listOf("一月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "十一月", "十二月")

/** 新写的备注最多这么多字；已有的长备注不受影响，仍可完整读、完整改。 */
private const val NOTE_LIMIT = 240

/** 色点飞行的时长。沿用已经定下来的节奏，改的只是起终点和点的大小。 */
private const val FLIGHT_MS = 520
private const val PULSE_HOLD_MS = 720L
private val FLIGHT_DOT_SIZE = 12.dp
private val FLIGHT_ARC_LIFT = 32.dp

/**
 * 「月帖」首页。
 *
 * 网页蓝本只有一张纸：星期、月历、虚线、日帖头和备注都装在同一个大圆角卡里；
 * 色盘离开纸面，独自住在下面的托盘里。这里照着这个层级落成 Compose，
 * 并把原来分居两处的备注索引 / 展开态 / 一排输入框整套收掉。
 */
@Immutable
private data class MonthSheetColors(
    val paper: Color,
    val sheet: Color,
    val tray: Color,
    val ink: Color,
    val inkSoft: Color,
    val muted: Color,
    val faint: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val line: Color,
    val lineStrong: Color,
    val outline: Color,
    val outlineVariant: Color,
    val stripEmpty: Color,
    val accentWash: Color,
    val weekend: Color,
)

/**
 * 把网页里那几条 `color-mix()` 落成当前 Material 主题上的派生色。
 * 十二色本身仍走 [currentColor] / [recordColor]，不在这里改。
 */
@Composable
private fun monthSheetColors(): MonthSheetColors {
    val scheme = MaterialTheme.colorScheme
    val paper = scheme.background
    val ink = scheme.onSurface
    val inkSoft = scheme.onSurfaceVariant
    val muted = scheme.outline
    val primary = scheme.primary
    val rose = Palette.byId("warm_rose")?.currentColor() ?: scheme.onSurfaceVariant
    return MonthSheetColors(
        paper = paper,
        sheet = scheme.panelContainer,
        // 深色下「低一阶」是最暗的容器，浅色下则比纸面再深一点：都和网页托盘同义。
        tray = if (isSystemInDarkTheme()) scheme.surfaceContainerLowest else scheme.surfaceContainerLow,
        ink = ink,
        inkSoft = inkSoft,
        muted = muted,
        faint = lerp(paper, muted, 0.72f),
        primary = primary,
        onPrimary = scheme.onPrimary,
        primaryContainer = scheme.primaryContainer,
        onPrimaryContainer = scheme.onPrimaryContainer,
        line = scheme.outlineVariant.copy(alpha = 0.58f),
        lineStrong = scheme.outline.copy(alpha = 0.42f),
        outline = scheme.outline,
        outlineVariant = scheme.outlineVariant,
        stripEmpty = lerp(paper, ink, 0.10f),
        accentWash = lerp(paper, scheme.primaryContainer, 0.55f),
        weekend = lerp(inkSoft, rose, 0.60f).copy(alpha = 0.90f),
    )
}

private data class Flight(
    val from: Offset,
    val to: Offset,
    val color: Color,
)

@Composable
internal fun MonthSheetHome(
    store: DayEntryStore,
    pagerState: PagerState,
    anchorMonth: YearMonth,
    visibleMonth: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate,
    noteEditing: Boolean,
    notesExpanded: Boolean,
    noteDraft: String,
    onDraftChange: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onJumpToToday: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenColorLab: () -> Unit,
    onOpenPicker: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleNoteEditing: () -> Unit,
    onExpandNotes: () -> Unit,
    onCollapseNotes: () -> Unit,
    onEditNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = monthSheetColors()
    val density = LocalDensity.current

    // 飞行点从色盘的**那颗小圆点**起飞，落在选中日期的**色条中心**。
    // 两端的坐标都由布局上报，所以色盘搬了家、纸张宽度变了，路径会自己跟上。
    var flight by remember { mutableStateOf<Flight?>(null) }
    val flyProgress = remember { Animatable(0f) }
    val flyProgressState = remember { flyProgress.asState() }
    var pulseDate by remember { mutableStateOf<LocalDate?>(null) }
    var pulseTick by remember { mutableIntStateOf(0) }
    val dotBounds = remember { mutableStateMapOf<String, Rect>() }
    val dropTargets = remember { mutableStateMapOf<LocalDate, Rect>() }
    var layerOrigin by remember { mutableStateOf(Offset.Zero) }

    val snapshots = buildMap { Palette.colors.forEach { put(it.id, it.currentSnapshot()) } }
    val paletteNow = Palette.colors.associate { it.id to it.currentColor() }

    LaunchedEffect(flight) {
        val f = flight ?: return@LaunchedEffect
        flyProgress.snapTo(0f)
        flyProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = FLIGHT_MS,
                easing = CubicBezierEasing(0.3f, 0.9f, 0.35f, 1f),
            ),
        )
        flight = null
    }
    LaunchedEffect(pulseDate, pulseTick) {
        if (pulseDate != null) {
            delay(PULSE_HOLD_MS)
            pulseDate = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { layerOrigin = it.positionInRoot() }
            .drawBehind {
                drawRect(colors.paper)
                // 纸面右上角染一点点主题色；很淡，只负责让纸不是一块死白。
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.accentWash, Color.Transparent),
                        center = Offset(size.width, 0f),
                        radius = 260.dp.toPx(),
                    ),
                    topLeft = Offset(size.width - 380.dp.toPx(), -260.dp.toPx()),
                    size = Size(760.dp.toPx(), 520.dp.toPx()),
                )
            },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().imePadding()) {
            val narrow = maxWidth <= 380.dp
            val short = maxHeight < 760.dp
            val hPad = if (narrow) 12.dp else 16.dp
            val topPad = if (short) 12.dp else 16.dp
            val bottomPad = if (short) 11.dp else 15.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = hPad, end = hPad, top = topPad, bottom = bottomPad),
            ) {
                MonthSheetHeader(
                    month = visibleMonth,
                    colors = colors,
                    short = short,
                    onOpenPicker = onOpenPicker,
                    onJumpToToday = onJumpToToday,
                    onOpenStats = onOpenStats,
                    onOpenColorLab = onOpenColorLab,
                    onOpenSettings = onOpenSettings,
                )
                MonthSheet(
                    pagerState = pagerState,
                    anchorMonth = anchorMonth,
                    today = today,
                    selectedDate = selectedDate,
                    entryOf = store::entryOf,
                    colors = colors,
                    short = short,
                    narrow = narrow,
                    noteEditing = noteEditing,
                    notesExpanded = notesExpanded,
                    noteDraft = noteDraft,
                    onDraftChange = onDraftChange,
                    onSelectDate = onSelectDate,
                    onToggleNoteEditing = onToggleNoteEditing,
                    onExpandNotes = onExpandNotes,
                    onCollapseNotes = onCollapseNotes,
                    onEditNote = onEditNote,
                    dropTargets = dropTargets,
                    pulseDate = pulseDate,
                    pulseTick = pulseTick,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
                if (!noteEditing && !notesExpanded) {
                    Spacer(Modifier.height(12.dp))
                    MoodPaletteCard(
                        entry = store.entryOf(selectedDate),
                        colors = colors,
                        short = short,
                        narrow = narrow,
                        onToggle = { id ->
                            val adding = store.entryOf(selectedDate)?.colorIds?.contains(id) != true
                            store.toggle(selectedDate, id, snapshots[id])
                            if (adding) {
                                val from = dotBounds[id]
                                val to = dropTargets[selectedDate]
                                val dotColor = paletteNow[id]
                                pulseDate = selectedDate
                                pulseTick++
                                if (from != null && to != null && dotColor != null) {
                                    flight = Flight(
                                        from = from.center - layerOrigin,
                                        to = to.center - layerOrigin,
                                        color = dotColor,
                                    )
                                }
                            }
                        },
                        onDotBounds = { id, rect -> dotBounds[id] = rect },
                    )
                }
            }
        }

        // 色点是叠在最上面的独立飞行层，不参与布局，也不读重组状态催每帧重算。
        flight?.let { f ->
            val radius = FLIGHT_DOT_SIZE / 2
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val t = flyProgressState.value
                        val r = radius.toPx()
                        translationX = lerp(f.from.x, f.to.x, t) - r
                        translationY = lerp(f.from.y, f.to.y, t) -
                            sin(t * PI.toFloat()) * FLIGHT_ARC_LIFT.toPx() - r
                        alpha = 1f - t * t
                        val s = 1f - t * 0.55f
                        scaleX = s
                        scaleY = s
                    }
                    .size(FLIGHT_DOT_SIZE)
                    .clip(CircleShape)
                    .background(f.color),
            )
        }
    }
}

@Composable
private fun MonthSheetHeader(
    month: YearMonth,
    colors: MonthSheetColors,
    short: Boolean,
    onOpenPicker: () -> Unit,
    onJumpToToday: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenColorLab: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val lunarYear = remember(month) { Almanac.lunarYearName(month.atDay(15)) }
    val titleSize = if (short) 42.sp else 49.sp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (short) 8.dp else 0.dp, bottom = if (short) 7.dp else 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenPicker,
                    )
                    .semantics { contentDescription = "选择月份，${month.year}年${month.monthValue}月" },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${month.year} · $lunarYear",
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.1.em,
                        color = colors.muted,
                    )
                    Spacer(Modifier.width(1.dp))
                    Canvas(Modifier.padding(start = 3.dp).size(width = 7.dp, height = 5.dp)) {
                        drawPath(
                            Path().apply {
                                moveTo(size.width * 0.15f, size.height * 0.29f)
                                lineTo(size.width * 0.5f, size.height * 0.79f)
                                lineTo(size.width * 0.85f, size.height * 0.29f)
                            },
                            color = colors.muted,
                            style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                }
                Text(
                    text = HOME_MONTH_NAMES[month.monthValue - 1],
                    modifier = Modifier.padding(top = 3.dp),
                    fontFamily = FontFamily.Serif,
                    fontSize = titleSize,
                    lineHeight = (titleSize.value * 1.08f).sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.045f).em,
                    color = colors.ink,
                    maxLines = 1,
                )
            }
            Row(
                modifier = Modifier.padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                // 三颗都是 40dp 的圆；间距只在这一处定义，三颗保持一致。
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TodayButton(onClick = onJumpToToday)
                StatsButton(onClick = onOpenStats)
                SettingsButton(onClick = onOpenSettings, onLongClick = onOpenColorLab)
            }
        }
    }
}

/**
 * 常驻的「今」：40dp 圆、`surfaceVariant` 浅底、13sp 粗体单字。
 * 和右侧齿轮同一档，统计用主题色实心突出。
 */
@Composable
private fun TodayButton(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(scheme.surfaceVariant)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "回到今天" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "今",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface,
        )
    }
}

/** 统计入口：主题色实心圆 + 三根高低不同的圆头竖柱。 */
@Composable
private fun StatsButton(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(scheme.primary)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "月度统计" },
        contentAlignment = Alignment.Center,
    ) {
        val iconColor = scheme.onPrimary
        Canvas(Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            val sw = w * 0.14f
            drawLine(iconColor, Offset(w * 0.2f, h * 0.88f), Offset(w * 0.2f, h * 0.52f), sw, StrokeCap.Round)
            drawLine(iconColor, Offset(w * 0.5f, h * 0.88f), Offset(w * 0.5f, h * 0.12f), sw, StrokeCap.Round)
            drawLine(iconColor, Offset(w * 0.8f, h * 0.88f), Offset(w * 0.8f, h * 0.66f), sw, StrokeCap.Round)
        }
    }
}

/** 设置入口：浅色圆底 + 手绘齿轮；长按和以前一样打开调色盘。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsButton(onClick: () -> Unit, onLongClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics { contentDescription = "设置" },
        contentAlignment = Alignment.Center,
    ) {
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Canvas(Modifier.size(18.dp)) { drawGear(color) }
    }
}

/** 齿轮：粗描边的圆环 + 八根圆头短齿。 */
private fun DrawScope.drawGear(color: Color) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f
    val stroke = radius * 0.28f
    val ringRadius = radius * 0.52f
    val teeth = 8

    repeat(teeth) { index ->
        val angle = index * 2f * PI.toFloat() / teeth
        val cosA = cos(angle)
        val sinA = sin(angle)
        drawLine(
            color = color,
            start = Offset(center.x + cosA * ringRadius, center.y + sinA * ringRadius),
            end = Offset(center.x + cosA * (radius - stroke / 2f), center.y + sinA * (radius - stroke / 2f)),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
    drawCircle(
        color = color,
        radius = ringRadius,
        center = center,
        style = Stroke(width = stroke),
    )
}

@Composable
private fun MonthSheet(
    pagerState: PagerState,
    anchorMonth: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate,
    entryOf: (LocalDate) -> DayEntry?,
    colors: MonthSheetColors,
    short: Boolean,
    narrow: Boolean,
    noteEditing: Boolean,
    notesExpanded: Boolean,
    noteDraft: String,
    onDraftChange: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onToggleNoteEditing: () -> Unit,
    onExpandNotes: () -> Unit,
    onCollapseNotes: () -> Unit,
    onEditNote: (String) -> Unit,
    dropTargets: MutableMap<LocalDate, Rect>,
    pulseDate: LocalDate?,
    pulseTick: Int,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier.shadow(
            elevation = if (short) 5.dp else 9.dp,
            shape = shape,
            clip = false,
            ambientColor = Color(colors.ink.red, colors.ink.green, colors.ink.blue, 0.22f),
            spotColor = Color(colors.ink.red, colors.ink.green, colors.ink.blue, 0.22f),
        ),
        shape = shape,
        color = colors.sheet,
        border = BorderStroke(1.dp, colors.line),
    ) {
        // 纸张本身不动，翻的是纸里的月历、虚线、日帖头和备注。这样横滑时仍然是
        // 「同一张纸上的内容在换」，不会把整张圆角卡一起拖走、露出底色。
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.Top,
            userScrollEnabled = !noteEditing && !notesExpanded,
        ) { page ->
            val pageMonth = anchorMonth.plusMonths((page - INITIAL_PAGE).toLong())
            val pageSelected = if (YearMonth.from(selectedDate) == pageMonth) {
                selectedDate
            } else {
                pageMonth.atDay(selectedDate.dayOfMonth.coerceAtMost(pageMonth.lengthOfMonth()))
            }
            MonthSheetPage(
                month = pageMonth,
                today = today,
                selectedDate = pageSelected,
                entryOf = entryOf,
                colors = colors,
                short = short,
                narrow = narrow,
                noteEditing = noteEditing && page == pagerState.currentPage,
                notesExpanded = notesExpanded && page == pagerState.currentPage,
                noteDraft = noteDraft,
                onDraftChange = onDraftChange,
                onSelectDate = onSelectDate,
                onToggleNoteEditing = onToggleNoteEditing,
                onExpandNotes = onExpandNotes,
                onCollapseNotes = onCollapseNotes,
                onEditNote = onEditNote,
                dropTargets = dropTargets,
                pulseDate = pulseDate,
                pulseTick = pulseTick,
            )
        }
    }
}

@Composable
private fun MonthSheetPage(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate,
    entryOf: (LocalDate) -> DayEntry?,
    colors: MonthSheetColors,
    short: Boolean,
    narrow: Boolean,
    noteEditing: Boolean,
    notesExpanded: Boolean,
    noteDraft: String,
    onDraftChange: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onToggleNoteEditing: () -> Unit,
    onExpandNotes: () -> Unit,
    onCollapseNotes: () -> Unit,
    onEditNote: (String) -> Unit,
    dropTargets: MutableMap<LocalDate, Rect>,
    pulseDate: LocalDate?,
    pulseTick: Int,
) {
        val grid = remember(month) { MonthGrid.of(month) }
        val selectedRow = remember(month, selectedDate) {
            grid.weeks.indexOfFirst { selectedDate in it }
        }
        // 写备注或展开备注时，整月都收成选中那一周：文字和日历同时留在眼前。
        val weeks = if ((noteEditing || notesExpanded) && selectedRow >= 0) {
            listOf(grid.weeks[selectedRow])
        } else {
            grid.weeks
        }
        val tightSix = short && weeks.size >= 6
        val cellHeight = when {
            tightSix -> 46.dp
            short -> 52.dp
            narrow -> 56.dp
            else -> 58.dp
        }
        val cellPad = when {
            tightSix -> 1.dp
            short -> 4.dp
            narrow -> 5.dp
            else -> 6.dp
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, top = 10.dp),
        ) {
            WeekdayRow(colors = colors)
            Column(modifier = Modifier.fillMaxWidth()) {
                weeks.forEach { week ->
                    key(week.first()) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { date ->
                                val inMonth = YearMonth.from(date) == month
                                key(date) {
                                    if (inMonth) {
                                        MonthDayCell(
                                            date = date,
                                            entry = entryOf(date),
                                            today = today,
                                            isSelected = date == selectedDate,
                                            onSelect = onSelectDate,
                                            colors = colors,
                                            cellHeight = cellHeight,
                                            cellPad = cellPad,
                                            short = short,
                                            dropTargets = dropTargets,
                                            pulseToken = if (pulseDate == date) pulseTick else null,
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        Box(Modifier.weight(1f).height(cellHeight))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DottedDivider(colors = colors, top = if (short) 6.dp else 6.dp)
            DayArea(
                date = selectedDate,
                today = today,
                entry = entryOf(selectedDate),
                colors = colors,
                short = short,
                noteEditing = noteEditing,
                notesExpanded = notesExpanded,
                noteDraft = noteDraft,
                onDraftChange = onDraftChange,
                onToggleNoteEditing = onToggleNoteEditing,
                onExpandNotes = onExpandNotes,
                onCollapseNotes = onCollapseNotes,
                onEditNote = onEditNote,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
}

@Composable
private fun WeekdayRow(colors: MonthSheetColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, bottom = 5.dp),
    ) {
        HOME_WEEKDAYS.forEachIndexed { index, label ->
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.06.em,
                color = if (index >= 5) colors.weekend else colors.faint,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DottedDivider(colors: MonthSheetColors, top: Dp) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 11.dp, end = 11.dp, top = top)
            .height(1.dp),
    ) {
        val step = 8.dp.toPx()
        val dash = step * 0.46f
        var x = 0f
        while (x < size.width) {
            drawRect(
                color = colors.lineStrong,
                topLeft = Offset(x, 0f),
                size = Size(minOf(dash, size.width - x), size.height),
            )
            x += step
        }
    }
}

@Composable
private fun MonthDayCell(
    date: LocalDate,
    entry: DayEntry?,
    today: LocalDate,
    isSelected: Boolean,
    onSelect: (LocalDate) -> Unit,
    colors: MonthSheetColors,
    cellHeight: Dp,
    cellPad: Dp,
    short: Boolean,
    dropTargets: MutableMap<LocalDate, Rect>,
    pulseToken: Int?,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(120),
        label = "dayPress",
    )
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(pulseToken) {
        if (pulseToken != null) {
            pulse.snapTo(1f)
            pulse.animateTo(
                targetValue = 1.14f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = 700f),
            )
            pulse.animateTo(1f, tween(220))
        } else if (pulse.value != 1f) {
            pulse.animateTo(1f, tween(160))
        }
    }
    val isToday = date == today
    // 今天与选中的强弱关系恢复成换 UI 之前的样子：今天是一直在那里的锚点，
    // 用浅底 + 粗描边 + 略微放大标出；选中只是临时的一圈 1.6dp 细线，不铺底。
    // 底色只由 isToday 决定，换选日期时不会在新的格子上浮起一块主题浅色填充。
    val radius = if (isToday) 20.dp else 18.dp
    val markScale = if (isToday) 1.04f else 1f
    val borderWidth = if (isToday) 2.dp else 1.6.dp
    val bg = if (isToday) colors.primaryContainer else Color.Transparent
    val border by animateColorAsState(
        targetValue = if (isToday || isSelected) colors.primary else Color.Transparent,
        animationSpec = tween(200),
        label = "dayBorder",
    )
    val almanac = remember(date) { Almanac.of(date) }
    val dayColors = entry?.colorIds.orEmpty().mapNotNull { recordColor(entry, it) }
    val hasNote = entry?.notes?.any { it.value.isNotEmpty() } == true
    val fontFamily = FontFamily.Serif

    Box(
        modifier = modifier
            .height(cellHeight)
            .graphicsLayer {
                val s = press * pulse.value
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                // 只让今天的高亮底和描边略放大，日期数字和色条不动。
                val s = markScale
                val w = size.width * s
                val h = size.height * s
                val left = (size.width - w) / 2f
                val top = (size.height - h) / 2f
                val corner = CornerRadius(radius.toPx() * s)
                if (bg.alpha > 0.001f) {
                    drawRoundRect(
                        color = bg,
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = corner,
                    )
                }
                if (border.alpha > 0.001f) {
                    val sw = borderWidth.toPx()
                    val inset = sw / 2f
                    drawRoundRect(
                        color = border,
                        topLeft = Offset(left + inset, top + inset),
                        size = Size(w - sw, h - sw),
                        cornerRadius = CornerRadius(radius.toPx() * s - inset),
                        style = Stroke(width = sw),
                    )
                }
            }
            .clip(RoundedCornerShape(radius))
            .clickable(interactionSource = interaction, indication = null) { onSelect(date) }
            .semantics {
                contentDescription = "${date.monthValue}月${date.dayOfMonth}日，" +
                    HOME_WEEKDAY_NAMES[date.dayOfWeek.value - 1] +
                    (if (hasNote) "，有备注" else "")
            },
    ) {
        DayCellFace(
            day = date.dayOfMonth,
            subtitle = almanac.cellText,
            colors = dayColors,
            hasNote = hasNote,
            isToday = isToday,
            isSelected = isSelected,
            sheet = colors,
            cellPad = cellPad,
            short = short,
            dropTargets = dropTargets,
            date = date,
            modifier = Modifier.fillMaxSize(),
            fontFamily = fontFamily,
        )
    }
}

/**
 * 日期格的画面本身。单独抽出来，调色盘里的「日历上的样子」预览也用它 ——
 * 预览不该继续画已经删掉的旧日期格。
 */
@Composable
private fun DayCellFace(
    day: Int,
    subtitle: String,
    colors: List<Color>,
    hasNote: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    sheet: MonthSheetColors,
    cellPad: Dp,
    short: Boolean,
    date: LocalDate?,
    dropTargets: MutableMap<LocalDate, Rect>?,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = FontFamily.Serif,
) {
    val numberColor = when {
        isToday -> sheet.onPrimaryContainer
        isSelected -> sheet.primary
        else -> sheet.ink
    }
    val subtitleColor = when {
        isToday -> sheet.onPrimaryContainer.copy(alpha = 0.70f)
        isSelected -> sheet.inkSoft
        else -> sheet.muted
    }
    val noteDotColor = if (isToday) {
        sheet.onPrimaryContainer.copy(alpha = 0.45f)
    } else {
        sheet.inkSoft
    }
    val stripEmptyColor = if (isToday) {
        lerp(sheet.primaryContainer, sheet.onPrimaryContainer, 0.22f)
    } else {
        sheet.stripEmpty
    }
    Column(
        modifier = modifier.padding(vertical = cellPad),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(
            modifier = Modifier
                .height(24.dp)
                .widthIn(min = 26.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.toString(),
                fontFamily = fontFamily,
                fontSize = 20.sp,
                lineHeight = 20.sp,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = (-0.025).em,
                color = numberColor,
                maxLines = 1,
            )
            if (hasNote) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-1).dp)
                        .size(4.dp)
                        .background(noteDotColor, CircleShape),
                )
            }
        }
        Spacer(Modifier.height(1.dp))
        Text(
            text = subtitle,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = if (short) 9.5.sp else 10.sp,
            lineHeight = if (short) 13.sp else 14.sp,
            letterSpacing = 0.01.em,
            color = subtitleColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
        Spacer(Modifier.height(if (short) 2.dp else 3.dp))
        DayStrip(
            colors = colors,
            selected = isSelected,
            emptyColor = stripEmptyColor,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (date != null && dropTargets != null) {
                        Modifier.onGloballyPositioned { dropTargets[date] = it.boundsInRoot() }
                    } else {
                        Modifier
                    },
                ),
        )
    }
}

/** 调色盘页里的小预览：只画一格，用真实尺寸、真实颜色。 */
@Composable
internal fun MonthCellPreview(
    day: Int,
    color: Color?,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val sheet = monthSheetColors()
    Box(
        modifier = modifier.height(58.dp).background(sheet.sheet, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) {
        DayCellFace(
            day = day,
            subtitle = Almanac.of(LocalDate.of(2026, 12, day.coerceIn(1, 31))).cellText,
            colors = listOfNotNull(color),
            hasNote = false,
            isToday = false,
            isSelected = isSelected,
            sheet = sheet,
            cellPad = 6.dp,
            short = false,
            date = null,
            dropTargets = null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DayArea(
    date: LocalDate,
    today: LocalDate,
    entry: DayEntry?,
    colors: MonthSheetColors,
    short: Boolean,
    noteEditing: Boolean,
    notesExpanded: Boolean,
    noteDraft: String,
    onDraftChange: (String) -> Unit,
    onToggleNoteEditing: () -> Unit,
    onExpandNotes: () -> Unit,
    onCollapseNotes: () -> Unit,
    onEditNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val almanac = remember(date) { Almanac.of(date) }
    val extras = almanac.festivals.ifEmpty { listOfNotNull(almanac.jieQi) }
    val relative = remember(date, today) {
        val d = ChronoUnit.DAYS.between(today, date)
        when {
            d == 0L -> "今天"
            d < 0L -> "${-d}天前"
            else -> "${d}天后"
        }
    }
    val hasNote = entry?.notes?.any { it.value.isNotEmpty() } == true
    val bigSize = if (short) 36.sp else 43.sp
    val expandThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    val requestExpand = rememberUpdatedState(onExpandNotes)
    val canSwipeUp = hasNote && !noteEditing && !notesExpanded
    Column(
        modifier = modifier.then(
            if (canSwipeUp) {
                Modifier.pointerInput(date, noteEditing, notesExpanded) {
                    var upward = 0f
                    detectVerticalDragGestures(
                        onDragStart = { upward = 0f },
                        onDragCancel = { upward = 0f },
                        onDragEnd = {
                            if (upward > expandThresholdPx) requestExpand.value()
                            upward = 0f
                        },
                    ) { change, dragAmount ->
                        // 手指上推时 dragAmount 为负；中途往下回一点就抵消，别把犹豫算成上滑。
                        upward = if (dragAmount < 0f) upward - dragAmount
                        else (upward - dragAmount).coerceAtLeast(0f)
                        change.consume()
                    }
                }
            } else {
                Modifier
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 11.dp,
                    end = 11.dp,
                    top = if (short) 10.dp else 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = date.dayOfMonth.toString().padStart(2, '0'),
                    fontFamily = FontFamily.Serif,
                    fontSize = bigSize,
                    lineHeight = bigSize,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.055).em,
                    color = colors.ink,
                    maxLines = 1,
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = HOME_WEEKDAY_NAMES[date.dayOfWeek.value - 1],
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.03.em,
                            color = colors.ink,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = relative,
                            modifier = Modifier
                                .background(colors.primaryContainer, RoundedCornerShape(50))
                                .padding(start = 6.dp, end = 6.dp, bottom = 1.dp),
                            fontSize = 9.sp,
                            lineHeight = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.02.em,
                            color = colors.primary,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = almanac.lunarText,
                        fontSize = 10.5.sp,
                        lineHeight = 15.75.sp,
                        letterSpacing = 0.035.em,
                        color = colors.muted,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (extras.isNotEmpty()) {
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = extras.joinToString("、"),
                            fontSize = 10.5.sp,
                            lineHeight = 15.75.sp,
                            letterSpacing = 0.02.em,
                            color = colors.inkSoft,
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            NoteToggleButton(
                editing = noteEditing,
                hasNote = hasNote,
                colors = colors,
                onClick = onToggleNoteEditing,
            )
        }

        if (noteEditing) {
            MonthNoteEditor(
                date = date,
                draft = noteDraft,
                onDraftChange = onDraftChange,
                colors = colors,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        } else if (notesExpanded) {
            ExpandedNotes(
                date = date,
                entry = entry,
                colors = colors,
                onEditNote = onEditNote,
                onCollapseNotes = onCollapseNotes,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        } else if (hasNote) {
            CollapsedNotes(
                date = date,
                entry = entry,
                colors = colors,
                onEditNote = onEditNote,
                onExpandNotes = onExpandNotes,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
    }
}

@Composable
private fun NoteToggleButton(
    editing: Boolean,
    hasNote: Boolean,
    colors: MonthSheetColors,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(120),
        label = "noteTogglePress",
    )
    val tint = if (editing) colors.onPrimary else colors.inkSoft
    val bg by animateColorAsState(
        targetValue = if (editing) colors.primary else Color.Transparent,
        animationSpec = tween(200),
        label = "noteToggleBg",
    )
    val border by animateColorAsState(
        targetValue = if (editing) colors.primary else colors.lineStrong,
        animationSpec = tween(200),
        label = "noteToggleBorder",
    )
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(31.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(50))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = if (editing) "收起备注" else if (hasNote) "备注，已填写，写备注" else "写备注" }
            .padding(start = 9.dp, end = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(12.dp)) {
            if (editing) {
                drawPath(
                    Path().apply {
                        moveTo(size.width * 0.12f, size.height * 0.66f)
                        lineTo(size.width * 0.5f, size.height * 0.28f)
                        lineTo(size.width * 0.88f, size.height * 0.66f)
                    },
                    color = tint,
                    style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            } else {
                drawPencilGlyph(tint)
            }
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = if (editing) "收起" else "写备注",
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.02.em,
            color = tint,
            maxLines = 1,
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPencilGlyph(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.45.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(
        Path().apply {
            moveTo(0.18f * w, 0.82f * h)
            lineTo(0.35f * w, 0.78f * h)
            lineTo(0.81f * w, 0.32f * h)
            lineTo(0.68f * w, 0.19f * h)
            lineTo(0.22f * w, 0.65f * h)
            close()
        },
        color = color,
        style = stroke,
    )
    drawLine(
        color = color,
        start = Offset(0.61f * w, 0.26f * h),
        end = Offset(0.74f * w, 0.39f * h),
        strokeWidth = 1.35.dp.toPx(),
        cap = StrokeCap.Round,
    )
}

private data class HomeNote(
    val slot: String,
    val text: String,
    val dotColor: Color?,
)

/**
 * 同一天里，自己写的（没有挂在颜色上的）话排在前面、新的在前；
 * 挂在颜色上的话再按颜色选择顺序跟上。这样写完一条、收起，第一眼仍看得到它。
 *
 * 底层仍是 [DayEntry.notes] 的 `slot -> 文字`；不迁移数据，也不丢旧记录。
 * 挂色备注的圆点给它**涂色那一刻**的快照颜色（[recordColor]），所以这里留在
 * @Composable 里，主题或色板变了也不会漏掉刷新。
 */
@Composable
private fun rememberHomeNotes(entry: DayEntry?): List<HomeNote> {
    if (entry == null) return emptyList()
    val notes = entry.notes
    val freeSlots = notes.keys
        .filter { isColorlessSlot(it) && !notes[it].isNullOrEmpty() }
        .sortedWith(compareByDescending<String> { slot ->
            if (slot.isEmpty()) -1 else slot.removePrefix("_").toIntOrNull() ?: Int.MIN_VALUE
        }.thenByDescending { it })
    val coloredSlots = entry.colorIds.filter { !notes[it].isNullOrEmpty() }
    return (freeSlots + coloredSlots).map { slot ->
        HomeNote(
            slot = slot,
            text = notes.getValue(slot),
            dotColor = if (slot in entry.colorIds) recordColor(entry, slot) else null,
        )
    }
}

private val NOTES_HORIZONTAL_PADDING = 15.dp
private val NOTES_TOP_PADDING = 8.dp
private val NOTES_GAP = 7.dp
private val NOTES_DOT_SIZE = 6.dp
private val NOTES_DOT_GAP = 8.dp

/** 折叠态最后一条的「隐没」高度：上部还看得清，越往下越淡、最后融进纸面。 */
private val NOTES_FADE_ZONE = 20.dp

/**
 * 要露出下一条，至少得给它留这么多高度 —— 比隐没带再高一点，
 * 保证能看清一行字的开头，而不是只露出一小截。不够就退一步，把上一条做成隐没。
 */
private val NOTES_PARTIAL_MIN = 28.dp

private fun homeNoteTextStyle(colors: MonthSheetColors): TextStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 19.92.sp,
    letterSpacing = 0.01.em,
    color = colors.inkSoft,
)

/** 备注正文视觉本体：只负责色点 + 文字，点击与无障碍放到外层的整行上。 */
@Composable
private fun NoteRowContent(
    note: HomeNote,
    colors: MonthSheetColors,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(NOTES_DOT_SIZE)
                .then(
                    if (note.dotColor != null) {
                        Modifier.background(note.dotColor, CircleShape)
                    } else {
                        Modifier.border(1.3.dp, colors.faint, CircleShape)
                    },
                ),
        )
        Spacer(Modifier.width(NOTES_DOT_GAP))
        Text(
            text = note.text,
            modifier = Modifier.weight(1f),
            style = homeNoteTextStyle(colors),
            // 折叠态每条仍是最多两行；展开页放开行数，读完这一条的全部内容。
            maxLines = if (expanded) Int.MAX_VALUE else 2,
            overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis,
        )
    }
}

/**
 * 单条备注的一整行：长按改字 / 换归属的入口挂在这里。
 * 折叠态最后一条的「隐没」不在这里改字重或做模糊，只由外层往下渐淡的纸色遮罩完成。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteRow(
    note: HomeNote,
    colors: MonthSheetColors,
    expanded: Boolean,
    onEditNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val host = modifier
        .fillMaxWidth()
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            onClick = {},
            onLongClick = { onEditNote(note.slot) },
        )
        .semantics { contentDescription = "备注：${note.text}，长按编辑" }
    NoteRowContent(note = note, colors = colors, expanded = expanded, modifier = host)
}

/**
 * 折叠态备注区：数量不写死。按照当前机型真正剩下的高度、每条的真实行高，
 * 能完整放几条就放几条；还有下文时，最后一条渐隐入纸面，上滑可以去展开页看全。
 */
@Composable
private fun CollapsedNotes(
    date: LocalDate,
    entry: DayEntry?,
    colors: MonthSheetColors,
    onEditNote: (String) -> Unit,
    onExpandNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val notes = rememberHomeNotes(entry)
    if (notes.isEmpty()) return
    val style = homeNoteTextStyle(colors)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val maxHeightPx = constraints.maxHeight
        val topPadPx = with(density) { NOTES_TOP_PADDING.roundToPx() }
        if (maxHeightPx <= topPadPx) return@BoxWithConstraints

        val gapPx = with(density) { NOTES_GAP.roundToPx() }
        val fadePx = with(density) { NOTES_FADE_ZONE.roundToPx() }
        val partialMinPx = with(density) { NOTES_PARTIAL_MIN.roundToPx() }
        val minRowPx = with(density) { 13.dp.roundToPx() }
        val horizontalPx = with(density) {
            (NOTES_HORIZONTAL_PADDING * 2 + NOTES_DOT_SIZE + NOTES_DOT_GAP).roundToPx()
        }
        val textWidthPx = (constraints.maxWidth - horizontalPx).coerceAtLeast(1)

        // 直接用绘制时同一份 TextStyle 去量：换字号、换屏幕宽度，行数也会跟着重算。
        val heights = notes.map { note ->
            val measured = measurer.measure(
                text = note.text,
                style = style,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                constraints = Constraints(maxWidth = textWidthPx),
            )
            maxOf(measured.size.height, minRowPx)
        }

        // 能完整放下的条数。used 是最后一条完整备注的底边（px，相对备注区顶）。
        var used = topPadPx
        var fullCount = 0
        while (fullCount < notes.size) {
            val needed = heights[fullCount] + if (fullCount == 0) 0 else gapPx
            if (used + needed <= maxHeightPx) {
                used += needed
                fullCount++
            } else {
                break
            }
        }

        val total = notes.size
        var shownCount = total
        var fadedIndex: Int? = null
        var fadeTopPx = 0
        var fadeHeightPx = 0
        if (fullCount < total) {
            // 还有完整放不下的备注。优先把紧接着的下一条露出来；若只剩一条缝，
            // 就把上一条改成「半隐」的最后一条 —— 绝不让第三条像凭空消失了一样。
            val remainingForNext = maxHeightPx - used - if (fullCount > 0) gapPx else 0
            when {
                remainingForNext >= partialMinPx -> {
                    shownCount = fullCount + 1
                    fadedIndex = fullCount
                    fadeHeightPx = fadePx
                    fadeTopPx = maxHeightPx - fadePx
                }
                fullCount > 0 -> {
                    shownCount = fullCount
                    fadedIndex = fullCount - 1
                    // 只有一行高的备注也能露一点清楚的上沿：按这一条的实际高度收窄遮盖带，
                    // 不要用固定 20dp 把它整条涂没。
                    val lastHeight = heights[fullCount - 1]
                    fadeHeightPx = minOf(fadePx, (lastHeight * 0.70f).roundToInt()).coerceAtLeast(1)
                    fadeTopPx = used - fadeHeightPx
                }
                else -> {
                    shownCount = 1
                    fadedIndex = 0
                    fadeHeightPx = minOf(fadePx, maxHeightPx - topPadPx)
                    fadeTopPx = maxHeightPx - fadeHeightPx
                }
            }
        }
        if (shownCount <= 0) return@BoxWithConstraints

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = NOTES_HORIZONTAL_PADDING, end = NOTES_HORIZONTAL_PADDING, top = NOTES_TOP_PADDING),
            verticalArrangement = Arrangement.spacedBy(NOTES_GAP),
        ) {
            notes.take(shownCount).forEach { note ->
                key(note.slot) {
                    NoteRow(
                        note = note,
                        colors = colors,
                        expanded = false,
                        onEditNote = onEditNote,
                    )
                }
            }
        }

        if (fadedIndex != null && fadeHeightPx > 0) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, fadeTopPx) }
                    .fillMaxWidth()
                    .height(with(density) { fadeHeightPx.toDp() })
                    .background(
                        // 只让字变淡：用纸色透明 → 纸色的纵向渐变盖住下沿，不做整行模糊，
                        // 也不改字重。上沿仍然是原本的正文颜色，越往下越轻，最后融进纸面。
                        Brush.verticalGradient(
                            0f to colors.sheet.copy(alpha = 0f),
                            0.42f to colors.sheet.copy(alpha = 0.18f),
                            0.78f to colors.sheet.copy(alpha = 0.72f),
                            1f to colors.sheet,
                            startY = 0f,
                            endY = fadeHeightPx.toFloat(),
                        ),
                    ),
            )
        }
    }
}

/**
 * 上滑后的备注页：月历收成选中那一周，剩下的高度全给完整的备注。
 * 这一页没有折叠、没有截断，所有备注按自然高度排下来；内容长了就自己滚。
 * 列表滚到顶再继续往下滑（或按返回）就收回折叠态。
 */
@Composable
private fun ExpandedNotes(
    date: LocalDate,
    entry: DayEntry?,
    colors: MonthSheetColors,
    onEditNote: (String) -> Unit,
    onCollapseNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val notes = rememberHomeNotes(entry)
    val scroll = rememberScrollState()
    LaunchedEffect(date) {
        if (scroll.value > 0) scroll.scrollTo(0)
    }
    val thresholdPx = with(LocalDensity.current) { 64.dp.toPx() }
    val requestCollapse = rememberUpdatedState(onCollapseNotes)
    val connection = remember(thresholdPx) {
        object : NestedScrollConnection {
            private var downward = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y > 0f) {
                    downward += available.y
                    if (downward > thresholdPx) {
                        downward = 0f
                        requestCollapse.value()
                    }
                } else if (available.y < 0f) {
                    downward = 0f
                }
                return Offset.Zero
            }
        }
    }
    Column(
        modifier = modifier
            .nestedScroll(connection)
            .verticalScroll(scroll)
            .padding(
                start = NOTES_HORIZONTAL_PADDING,
                end = NOTES_HORIZONTAL_PADDING,
                top = NOTES_TOP_PADDING,
                bottom = 16.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(NOTES_GAP),
    ) {
        notes.forEach { note ->
            key(note.slot) {
                NoteRow(
                    note = note,
                    colors = colors,
                    expanded = true,
                    onEditNote = onEditNote,
                )
            }
        }
    }
}

@Composable
private fun MonthNoteEditor(
    date: LocalDate,
    draft: String,
    onDraftChange: (String) -> Unit,
    colors: MonthSheetColors,
    modifier: Modifier = Modifier,
) {
    val requester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val border by animateColorAsState(
        targetValue = if (focused) colors.primary else colors.line,
        animationSpec = tween(200),
        label = "noteEditorBorder",
    )
    var field by remember(date) { mutableStateOf(TextFieldValue(draft, TextRange(draft.length))) }
    LaunchedEffect(draft) {
        if (field.text != draft) field = TextFieldValue(draft, TextRange(draft.length))
    }
    LaunchedEffect(date) {
        runCatching { requester.requestFocus() }
    }
    Box(modifier = modifier.padding(top = 9.dp, bottom = 13.dp)) {
        val shape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    if (focused) {
                        val glow = 3.dp.toPx()
                        drawRoundRect(
                            color = colors.primaryContainer,
                            topLeft = Offset(-glow, -glow),
                            size = Size(size.width + glow * 2, size.height + glow * 2),
                            cornerRadius = CornerRadius(14.dp.toPx() + glow),
                            style = Stroke(width = glow),
                        )
                    }
                }
                .clip(shape)
                .background(colors.paper)
                .border(1.dp, border, shape)
                .padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
            BasicTextField(
                value = field,
                onValueChange = { next ->
                    if (next.text.length <= NOTE_LIMIT) {
                        field = next
                        onDraftChange(next.text)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(requester)
                    .onFocusChanged { focused = it.isFocused },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.5.sp,
                    lineHeight = 21.875.sp,
                    letterSpacing = 0.01.em,
                    color = colors.ink,
                ),
                cursorBrush = SolidColor(colors.primary),
                decorationBox = { innerTextField ->
                    Box(Modifier.fillMaxSize()) {
                        if (field.text.isEmpty()) {
                            Text(
                                text = "写点什么…",
                                fontSize = 12.5.sp,
                                lineHeight = 21.875.sp,
                                letterSpacing = 0.01.em,
                                color = colors.faint,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoodPaletteCard(
    entry: DayEntry?,
    colors: MonthSheetColors,
    short: Boolean,
    narrow: Boolean,
    onToggle: (String) -> Unit,
    onDotBounds: (String, Rect) -> Unit,
) {
    val ids = entry?.colorIds.orEmpty()
    val shape = RoundedCornerShape(26.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (short) 3.dp else 6.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(colors.ink.red, colors.ink.green, colors.ink.blue, 0.18f),
                spotColor = Color(colors.ink.red, colors.ink.green, colors.ink.blue, 0.18f),
            ),
        shape = shape,
        color = colors.tray,
        border = BorderStroke(1.dp, colors.line),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (narrow) 12.dp else 15.dp,
                vertical = if (short) 9.dp else 12.dp,
            ),
        ) {
            if (ids.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 2.dp, end = 2.dp, bottom = if (short) 4.dp else 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    ids.forEach { id ->
                        val c = remember(id) { Palette.byId(id) } ?: return@forEach
                        val name = c.displayName()
                        val dot = recordColor(entry, id)
                        Row(
                            modifier = Modifier.height(if (short) 15.dp else 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(dot ?: colors.faint, CircleShape),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = name,
                                fontSize = if (short) 9.5.sp else 10.sp,
                                lineHeight = if (short) 15.sp else 16.sp,
                                color = colors.muted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            ColorPicker(
                selectedIds = ids,
                onToggle = onToggle,
                onDotBounds = onDotBounds,
                dotSize = if (short) 28.dp else 31.dp,
                rowSpacing = if (short) 4.dp else 7.dp,
                ringGapColor = colors.tray,
            )
        }
    }
}
