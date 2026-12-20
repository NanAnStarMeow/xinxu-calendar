package com.xinxu.calendar.ui.calendar

import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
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
import com.xinxu.calendar.data.NOTE_WITHOUT_COLOR
import com.xinxu.calendar.data.Palette
import com.xinxu.calendar.data.almanac.Almanac
import com.xinxu.calendar.data.isColorlessSlot
import com.xinxu.calendar.ui.components.ColorPicker
import com.xinxu.calendar.ui.components.COLOR_PICKER_COLUMN_SPACING
import com.xinxu.calendar.ui.components.DayStrip
import com.xinxu.calendar.ui.components.selectedSwatchLeftInset
import com.xinxu.calendar.ui.theme.currentColor
import com.xinxu.calendar.ui.theme.currentSnapshot
import com.xinxu.calendar.ui.theme.displayName
import com.xinxu.calendar.ui.theme.LocalDisplayFontFamily
import com.xinxu.calendar.ui.theme.panelContainer
import com.xinxu.calendar.ui.theme.recordColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.abs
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

/** 手指走完整个展开 / 收起需要滑过的距离：进度跟着位移线性走，不再等过线才整页切换。 */
private val OVERVIEW_DRAG_TRAVEL = 220.dp
private val NOTES_DRAG_TRAVEL = 200.dp

/** 松手时的吸附：速度按这段时间折算成一段“将要滑到”的进度，再决定展开还是收回。 */
private const val RELEASE_FLING_SECONDS = 0.12f
private const val SETTLE_MS = 240
private val SHEET_EASE = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** 纵览格内：色条先退、备注索引后进，交接区间与 [OVERVIEW_LEAD_IN] 一致。 */
private const val OVERVIEW_STRIP_FADE_END = 0.38f

/** 备注页：月历其他行退净的过程中，折叠备注先淡出；过了 [NOTES_EXPANDED_AT] 再让全文淡入。 */
private const val NOTES_EXPANDED_AT = 0.42f

private enum class VerticalDragMode {
    None,
    OpenOverview,
    CloseOverview,
    OpenNotes,
    CloseNotes,
}

/**
 * 「月帖」首页。
 *
 * 网页蓝本只有一张纸：星期、月历、虚线、日帖头和备注都装在同一个大圆角卡里；
 * 色盘离开纸面，独自住在下面的托盘里。上滑备注全文、下滑整月索引也不再换一套壳，
 * 都由同一张纸的进度驱动：色盘、月历行高和日帖区一起跟着手指让出 / 接回高度。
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
    overviewOpen: Boolean,
    noteTargetSlot: String,
    noteDraft: String,
    onDraftChange: (String) -> Unit,
    onSelectNoteTarget: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onJumpToToday: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenColorLab: () -> Unit,
    onOpenPicker: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleNoteEditing: () -> Unit,
    onExpandNotes: () -> Unit,
    onCollapseNotes: () -> Unit,
    onOpenOverview: () -> Unit,
    onCollapseOverview: () -> Unit,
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
    // 整月纵览是备注的索引；空月份没有可索引的东西，下滑不展开（旧版一直如此）。
    // 直接读 entriesOf 的快照，本月刚写第一条备注后也能立即响应。
    val hasNotesThisMonth = store.entriesOf(visibleMonth).any { entry ->
        entry.notes.values.any { it.isNotBlank() }
    }

    // 0 = 月帖，1 = 展开态。上下滑时直接改这两个进度；松手或点按钮切换时再由
    // settle 动画收尾。一个手势只归属于其中一个进度，滑到底也不会顺路切到另一页。
    val motionScope = rememberCoroutineScope()
    var overviewAmount by remember { mutableFloatStateOf(0f) }
    var notesAmount by remember { mutableFloatStateOf(0f) }
    var overviewJob by remember { mutableStateOf<Job?>(null) }
    var notesJob by remember { mutableStateOf<Job?>(null) }
    var notesListAtTop by remember { mutableStateOf(true) }
    var paletteBlockHeightPx by remember { mutableIntStateOf(0) }
    val paletteBlockHeight = with(density) { paletteBlockHeightPx.toDp() }
    val overviewTravelPx = with(density) { OVERVIEW_DRAG_TRAVEL.toPx() }
    val notesTravelPx = with(density) { NOTES_DRAG_TRAVEL.toPx() }

    fun settleOverview(target: Float) {
        overviewJob?.cancel()
        overviewJob = motionScope.launch {
            animate(
                initialValue = overviewAmount,
                targetValue = target,
                animationSpec = tween(SETTLE_MS, easing = SHEET_EASE),
            ) { value, _ ->
                overviewAmount = value
            }
            overviewAmount = target
        }
    }

    fun settleNotes(target: Float) {
        notesJob?.cancel()
        notesJob = motionScope.launch {
            animate(
                initialValue = notesAmount,
                targetValue = target,
                animationSpec = tween(SETTLE_MS, easing = SHEET_EASE),
            ) { value, _ ->
                notesAmount = value
            }
            notesAmount = target
        }
    }

    LaunchedEffect(notesExpanded, overviewOpen) {
        settleOverview(if (overviewOpen) 1f else 0f)
        settleNotes(if (notesExpanded) 1f else 0f)
    }

    val overviewOpenNow = rememberUpdatedState(overviewOpen)
    val notesExpandedNow = rememberUpdatedState(notesExpanded)
    val editingNow = rememberUpdatedState(noteEditing)
    val hasNotesNow = rememberUpdatedState(hasNotesThisMonth)
    val selectedHasNoteNow = rememberUpdatedState(
        store.entryOf(selectedDate)?.notes?.values?.any { it.isNotBlank() } == true,
    )
    val notesAtTopNow = rememberUpdatedState(notesListAtTop)
    val openOverviewNow = rememberUpdatedState(onOpenOverview)
    val closeOverviewNow = rememberUpdatedState(onCollapseOverview)
    val expandNotesNow = rememberUpdatedState(onExpandNotes)
    val collapseNotesNow = rememberUpdatedState(onCollapseNotes)

    // 整张月帖共用的跟手手势：横向留给 pager；纵向越过 touchSlop 后先判定这一手要开哪一页，
    // 然后整段消费、只改那个页面的进度。松手按“当前进度 + 速度投影”吸附。
    val sheetGestureModifier = Modifier.pointerInput(overviewTravelPx, notesTravelPx) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial,
            )
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            val slop = viewConfiguration.touchSlop
            var dx = 0f
            var dy = 0f
            var decided = false
            var claimed = false
            var mode = VerticalDragMode.None
            var direction = 0f
            var travelPx = 0f
            var startProgress = 0f
            var overviewDriven = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                tracker.addPosition(change.uptimeMillis, change.position)
                val up = change.changedToUpIgnoreConsumed()
                if (!decided) {
                    val delta = change.position - change.previousPosition
                    dx += delta.x
                    dy += delta.y
                    if (abs(dx) + abs(dy) > slop) {
                        decided = true
                        val vertical = abs(dy) > abs(dx)
                        if (
                            vertical &&
                            !up &&
                            overviewJob?.isActive != true &&
                            notesJob?.isActive != true &&
                            !editingNow.value
                        ) {
                            val downPhase = dy > 0f
                            mode = when {
                                overviewOpenNow.value -> {
                                    if (!downPhase) VerticalDragMode.CloseOverview else VerticalDragMode.None
                                }
                                notesExpandedNow.value -> {
                                    if (downPhase && notesAtTopNow.value) {
                                        VerticalDragMode.CloseNotes
                                    } else {
                                        VerticalDragMode.None
                                    }
                                }
                                downPhase -> {
                                    if (hasNotesNow.value) VerticalDragMode.OpenOverview else VerticalDragMode.None
                                }
                                else -> {
                                    if (selectedHasNoteNow.value) VerticalDragMode.OpenNotes else VerticalDragMode.None
                                }
                            }
                            if (mode != VerticalDragMode.None) {
                                claimed = true
                                when (mode) {
                                    VerticalDragMode.OpenOverview,
                                    VerticalDragMode.CloseOverview,
                                    -> {
                                        direction = 1f
                                        travelPx = overviewTravelPx
                                        overviewDriven = true
                                        startProgress = overviewAmount
                                    }
                                    VerticalDragMode.OpenNotes,
                                    VerticalDragMode.CloseNotes,
                                    -> {
                                        direction = -1f
                                        travelPx = notesTravelPx
                                        overviewDriven = false
                                        startProgress = notesAmount
                                    }
                                }
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
                if (!decided) continue
                if (!claimed) {
                    if (up) break
                    continue
                }

                event.changes.forEach { it.consume() }
                if (!up) {
                    val towardProgress = direction * (change.position.y - down.position.y)
                    val beyondSlop = when {
                        towardProgress > 0f -> (towardProgress - slop).coerceAtLeast(0f)
                        towardProgress < 0f -> (towardProgress + slop).coerceAtMost(0f)
                        else -> 0f
                    }
                    val next = (startProgress + beyondSlop / travelPx).coerceIn(0f, 1f)
                    if (overviewDriven) overviewAmount = next else notesAmount = next
                } else {
                    val velocityY = tracker.calculateVelocity().y
                    val current = if (overviewDriven) overviewAmount else notesAmount
                    val projected = (
                        current + direction * velocityY / travelPx * RELEASE_FLING_SECONDS
                        ).coerceIn(0f, 1f)
                    val targetExpanded = projected >= 0.5f
                    when (mode) {
                        VerticalDragMode.OpenOverview -> if (targetExpanded) openOverviewNow.value()
                        VerticalDragMode.CloseOverview -> if (!targetExpanded) closeOverviewNow.value()
                        VerticalDragMode.OpenNotes -> if (targetExpanded) expandNotesNow.value()
                        VerticalDragMode.CloseNotes -> if (!targetExpanded) collapseNotesNow.value()
                        VerticalDragMode.None -> Unit
                    }
                    if (overviewDriven) {
                        settleOverview(if (targetExpanded) 1f else 0f)
                    } else {
                        settleNotes(if (targetExpanded) 1f else 0f)
                    }
                    break
                }
            }
        }
    }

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
        // 注意：imePadding 放在里面那层 Column 上，不要套在这个 BoxWithConstraints 外面。
        // 这里读到的 maxHeight 决定标题字号、行高这些整页档位；之前输入法一弹，外面被
        // imePadding 压矮，maxHeight 跌破 760dp，short 从 false 翻成 true —— 于是长按备注 /
        // 点写备注唤起键盘的瞬间，大标题字号、页边距、格子高度全跳一档，整页像被拽了一下。
        // 键盘占掉的是内容区，不该改变窗口自身的档位（截图对比里大标题正是从 49sp 缩到 42sp）。
        // 背景（含右上角的主题色晕染）仍然画满整窗、铺到状态栏与手势条底下；
        // 只让实际内容避开系统栏。以前这段缩进是 MainActivity 的 Scaffold 统一给的，
        // 结果二级页只有安全区那么大，系统栏区域只能露出主页的底。
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars),
        ) {
            val narrow = maxWidth <= 380.dp
            val short = maxHeight < 760.dp
            val hPad = if (narrow) 12.dp else 16.dp
            val topPad = if (short) 12.dp else 16.dp
            val bottomPad = if (short) 11.dp else 15.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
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
                    notesAmount = notesAmount,
                    overviewAmount = overviewAmount,
                    paletteBlockHeight = paletteBlockHeight,
                    pagerEnabled = !noteEditing &&
                        !notesExpanded &&
                        !overviewOpen &&
                        overviewAmount <= 0.001f &&
                        notesAmount <= 0.001f,
                    noteTargetSlot = noteTargetSlot,
                    noteDraft = noteDraft,
                    onDraftChange = onDraftChange,
                    onSelectNoteTarget = onSelectNoteTarget,
                    onSelectDate = onSelectDate,
                    onToggleNoteEditing = onToggleNoteEditing,
                    onEditNote = onEditNote,
                    onNotesAtTopChange = { notesListAtTop = it },
                    dropTargets = dropTargets,
                    pulseDate = pulseDate,
                    pulseTick = pulseTick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .then(sheetGestureModifier),
                )
                if (!noteEditing) {
                    // 色盘让位的进度就是展开进度本身：手指往哪走、色盘就跟着收多少。
                    // 用真实测到的高度报告折叠后的高度，纸帖的 weight 才能每一帧都接住这段空间，
                    // 格子随手指长高；不是先算好一个时长，再把整页交给动画。
                    val paletteFold = maxOf(overviewAmount, notesAmount)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = 1f - paletteFold
                                clip = true
                            }
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(constraints)
                                val visibleHeight = (placeable.height * (1f - paletteFold))
                                    .roundToInt()
                                    .coerceIn(0, placeable.height)
                                layout(placeable.width, visibleHeight) {
                                    // 底边留在屏幕底部，露出来的始终是色盘的下半部；
                                    // 纸帖往下长、色盘从上方被它盖住，回来时原路露出。
                                    placeable.placeRelative(0, visibleHeight - placeable.height)
                                }
                            },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { paletteBlockHeightPx = it.height },
                        ) {
                            Spacer(Modifier.height(12.dp))
                            MoodPaletteCard(
                                entry = store.entryOf(selectedDate),
                                colors = colors,
                                short = short,
                                narrow = narrow,
                                onToggle = { id ->
                                    // 跟手过程中、或已完全收起时都不接色盘点击。
                                    if (paletteFold > 0.001f) return@MoodPaletteCard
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
                    fontFamily = LocalDisplayFontFamily.current,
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
    notesAmount: Float,
    overviewAmount: Float,
    paletteBlockHeight: Dp,
    pagerEnabled: Boolean,
    noteTargetSlot: String,
    noteDraft: String,
    onDraftChange: (String) -> Unit,
    onSelectNoteTarget: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onToggleNoteEditing: () -> Unit,
    onEditNote: (String) -> Unit,
    onNotesAtTopChange: (Boolean) -> Unit,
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
            userScrollEnabled = pagerEnabled,
        ) { page ->
            val pageMonth = anchorMonth.plusMonths((page - INITIAL_PAGE).toLong())
            val pageSelected = if (YearMonth.from(selectedDate) == pageMonth) {
                selectedDate
            } else {
                pageMonth.atDay(selectedDate.dayOfMonth.coerceAtMost(pageMonth.lengthOfMonth()))
            }
            val current = page == pagerState.currentPage
            MonthSheetPage(
                month = pageMonth,
                today = today,
                selectedDate = pageSelected,
                entryOf = entryOf,
                colors = colors,
                short = short,
                narrow = narrow,
                noteEditing = noteEditing && current,
                notesAmount = if (current) notesAmount else 0f,
                overviewAmount = if (current) overviewAmount else 0f,
                paletteBlockHeight = paletteBlockHeight,
                noteTargetSlot = noteTargetSlot,
                noteDraft = noteDraft,
                onDraftChange = onDraftChange,
                onSelectNoteTarget = onSelectNoteTarget,
                onSelectDate = onSelectDate,
                onToggleNoteEditing = onToggleNoteEditing,
                onEditNote = onEditNote,
                onNotesAtTopChange = onNotesAtTopChange,
                dropTargets = dropTargets,
                pulseDate = pulseDate,
                pulseTick = pulseTick,
            )
        }
    }
}

/**
 * 月帖本体在三种形态间的连续插值：
 *
 * - 月视图：所有周按原高排列，下方是虚线 + 日帖；
 * - 备注页：除选中周外的行随着 [notesAmount] 变矮退场，日帖区接住让出的高度并换入全文；
 * - 纵览：整月行高从固定 dp 长到“撑满纸帖”，底部日帖区边缩边淡，格内色条换成备注索引。
 *
 * 所有尺寸都是进度的连续函数，所以手指停在哪里、页面就停在哪里；松手后的动画只是把这个
 * 进度滑到 0 或 1，用的还是同一条布局路径，不存在两套版式交接时的闪烁或重影。
 */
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
    notesAmount: Float,
    overviewAmount: Float,
    paletteBlockHeight: Dp,
    noteTargetSlot: String,
    noteDraft: String,
    onDraftChange: (String) -> Unit,
    onSelectNoteTarget: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onToggleNoteEditing: () -> Unit,
    onEditNote: (String) -> Unit,
    onNotesAtTopChange: (Boolean) -> Unit,
    dropTargets: MutableMap<LocalDate, Rect>,
    pulseDate: LocalDate?,
    pulseTick: Int,
) {
    val density = LocalDensity.current
    val grid = remember(month) { MonthGrid.of(month) }
    val selectedRow = remember(month, selectedDate) {
        grid.weeks.indexOfFirst { selectedDate in it }
    }
    val tightSix = short && grid.weeks.size >= 6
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
    val weekdayHeight = with(density) { 15.sp.toDp() } + 5.dp

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // 纵览最终会把色盘让出的高度也吃进月历。动画 / 跟手途中纸帖的当前高度是
        // H0 + p·色盘高度，所以把剩余那一段补回来就是 p=1 时的固定基准；
        // 每一行都从月视图的 dp 高连续长到这个基准 / 行数。
        val finalSheetHeight = maxHeight + paletteBlockHeight * (1f - overviewAmount)
        val overviewRowHeight = (
            (finalSheetHeight - 10.dp - weekdayHeight - 4.dp) / grid.weeks.size
            ).coerceAtLeast(cellHeight)
        val notesExpandedNow = notesAmount >= 0.999f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp, end = 8.dp, top = 10.dp),
        ) {
            WeekdayRow(colors = colors)
            grid.weeks.forEachIndexed { rowIndex, week ->
                val selectedWeek = rowIndex == selectedRow
                if (noteEditing && !selectedWeek) return@forEachIndexed
                val rowHeight = when {
                    overviewAmount > 0f -> cellHeight + (overviewRowHeight - cellHeight) * overviewAmount
                    notesAmount > 0f && !selectedWeek -> cellHeight * (1f - notesAmount)
                    else -> cellHeight
                }
                val rowAlpha = if (notesAmount > 0f && !selectedWeek) {
                    (1f - notesAmount * 1.35f).coerceIn(0f, 1f)
                } else {
                    1f
                }
                if (!selectedWeek && rowAlpha <= 0f) return@forEachIndexed
                key(week.first()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeight)
                            .graphicsLayer { alpha = rowAlpha },
                    ) {
                        week.forEach { date ->
                            val inMonth = YearMonth.from(date) == month
                            key(date) {
                                if (inMonth) {
                                    if (overviewAmount > 0f) {
                                        MorphDayCell(
                                            date = date,
                                            entry = entryOf(date),
                                            today = today,
                                            isSelected = date == selectedDate,
                                            onSelect = onSelectDate,
                                            colors = colors,
                                            short = short,
                                            cellPad = cellPad,
                                            overviewProgress = overviewAmount,
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        MonthDayCell(
                                            date = date,
                                            entry = entryOf(date),
                                            today = today,
                                            isSelected = date == selectedDate,
                                            onSelect = onSelectDate,
                                            colors = colors,
                                            cellHeight = rowHeight,
                                            cellPad = cellPad,
                                            short = short,
                                            dropTargets = dropTargets,
                                            pulseToken = if (pulseDate == date) pulseTick else null,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f).fillMaxHeight())
                                }
                            }
                        }
                    }
                }
            }

            if (overviewAmount >= 0.999f) {
                Spacer(Modifier.fillMaxWidth().height(4.dp))
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clipToBounds()
                        .graphicsLayer {
                            alpha = if (overviewAmount > 0f) {
                                (1f - overviewAmount * 1.6f).coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                        },
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        DottedDivider(colors = colors, top = 6.dp)
                        DayArea(
                            date = selectedDate,
                            today = today,
                            entry = entryOf(selectedDate),
                            colors = colors,
                            short = short,
                            noteEditing = noteEditing,
                            notesProgress = if (overviewAmount > 0f) 0f else notesAmount,
                            noteTargetSlot = noteTargetSlot,
                            noteDraft = noteDraft,
                            onDraftChange = onDraftChange,
                            onSelectNoteTarget = onSelectNoteTarget,
                            onToggleNoteEditing = onToggleNoteEditing,
                            onEditNote = onEditNote,
                            onNotesAtTopChange = onNotesAtTopChange,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 正在从月视图长成整月纵览时的一格。日期、农历和选中的位置始终不动，变的只有高度：
 *
 * - 色条先随进度淡出；
 * - 格子够高后，备注索引再淡入（条数仍按这一格真正分到的高度现算，六行 / 小屏 / 大字号
 *   都只会少露，不裁字）；
 * - 今天 / 选中的底与描边从月视图样式连续过渡到纵览样式，数字不会跳。
 *
 * 到 [overviewProgress] = 1 时就是纵览格；= 0 时与普通月帖格同构。普通静止态仍走
 * [MonthDayCell]，所以这里只服务过渡与展开后的纵览。
 */
@Composable
private fun MorphDayCell(
    date: LocalDate,
    entry: DayEntry?,
    today: LocalDate,
    isSelected: Boolean,
    onSelect: (LocalDate) -> Unit,
    colors: MonthSheetColors,
    short: Boolean,
    cellPad: Dp,
    overviewProgress: Float,
    modifier: Modifier = Modifier,
) {
    val p = overviewProgress.coerceIn(0f, 1f)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(120),
        label = "dayPress",
    )
    val isToday = date == today
    val radius = if (isToday) 20.dp else 18.dp
    val markScale = if (isToday) 1.04f + (1f - 1.04f) * p else 1f
    val borderWidth = if (isToday) 2.dp else 1.6.dp
    val bg = if (isToday) colors.primaryContainer else Color.Transparent
    val border by animateColorAsState(
        targetValue = if (isToday || isSelected) colors.primary else Color.Transparent,
        animationSpec = tween(200),
        label = "dayBorder",
    )
    val almanac = remember(date) { Almanac.of(date) }
    val dayNotes = rememberHomeNotes(entry).filter { it.text.isNotBlank() }
    val previewTexts = remember(dayNotes) {
        dayNotes.take(3).map { note ->
            // 索引只占一行：原文的换行、连续空白压成一个空格，方便扫读；库里的正文不动。
            note.text.trim().replace(Regex("\\s+"), " ")
        }
    }
    val noteCount = dayNotes.size
    val hasNote = entry?.notes?.any { it.value.isNotEmpty() } == true
    val dayColors = entry?.colorIds.orEmpty().mapNotNull { recordColor(entry, it) }
    val normalDotColor = if (isToday) {
        colors.onPrimaryContainer.copy(alpha = 0.45f)
    } else {
        colors.inkSoft
    }
    val fallbackDot = if (isToday) {
        colors.onPrimaryContainer.copy(alpha = 0.50f)
    } else {
        colors.muted
    }
    // 展开后的小点是「当天涂的第一颗颜色」；只有文字、没有涂色的日子退回一颗中性灰点。
    val overviewDotColor = dayColors.firstOrNull() ?: if (noteCount > 0) fallbackDot else null
    val numberColor = when {
        isToday -> colors.onPrimaryContainer
        isSelected -> colors.primary
        else -> colors.ink
    }
    val subtitleColor = when {
        isToday -> colors.onPrimaryContainer.copy(alpha = 0.70f)
        isSelected -> colors.inkSoft
        else -> colors.muted
    }
    val previewInk = if (isToday) {
        colors.onPrimaryContainer.copy(alpha = 0.86f)
    } else {
        colors.inkSoft
    }
    val cueInk = if (isToday) {
        colors.onPrimaryContainer.copy(alpha = 0.62f)
    } else {
        colors.muted
    }
    val previewBg = lerp(
        if (isToday) colors.primaryContainer else colors.sheet,
        if (isToday) colors.onPrimaryContainer else colors.ink,
        0.06f,
    )
    val stripEmptyColor = if (isToday) {
        lerp(colors.primaryContainer, colors.onPrimaryContainer, 0.22f)
    } else {
        colors.stripEmpty
    }
    val density = LocalDensity.current
    val numberLineHeight = 20.sp
    val subtitleLineHeight = if (short) 13.sp else 14.sp
    val previewLineHeight = 12.sp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .drawBehind {
                // 与 MonthDayCell 一样，只让今天的高亮底和描边略微放大；到纵览时收回到 1。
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
                contentDescription = if (p >= 0.5f) {
                    buildString {
                        append("${date.monthValue}月${date.dayOfMonth}日，")
                        append(HOME_WEEKDAY_NAMES[date.dayOfWeek.value - 1])
                        if (noteCount > 0) append("，$noteCount 条备注，点击查看")
                    }
                } else {
                    "${date.monthValue}月${date.dayOfMonth}日，" +
                        HOME_WEEKDAY_NAMES[date.dayOfWeek.value - 1] +
                        (if (hasNote) "，有备注" else "")
                }
            },
    ) {
        val overviewTopPad = if (short) 2.dp else 4.dp
        val overviewBottomPad = if (short) 0.5.dp else 1.dp
        val topPad = cellPad + (overviewTopPad - cellPad) * p
        val bottomPad = cellPad + (overviewBottomPad - cellPad) * p
        // sp 会跟着系统字号缩放；格子高度是 dp，给每行留的额度也要按真实字号算，
        // 这样调大字号只会少露一条，不会把最后半行字裁掉。
        val expandedNumberHeight = maxOf(24.dp, with(density) { numberLineHeight.toDp() })
        val numberHeight = 24.dp + (expandedNumberHeight - 24.dp) * p
        val previewHeight = maxOf(
            if (short) 14.dp else 15.dp,
            with(density) { previewLineHeight.toDp() } + 2.dp,
        )
        val previewGap = if (short) 1.5.dp else 2.dp
        val previewSidePad = if (short) 1.dp else 2.dp
        val previewInnerPad = if (short) 2.dp else 3.dp
        val cueHeight = maxOf(12.dp, with(density) { previewLineHeight.toDp() })
        val normalContentGap = if (short) 2.dp else 3.dp
        val contentGap = normalContentGap + (3.dp - normalContentGap) * p
        val headerHeight = topPad +
            numberHeight +
            1.dp +
            with(density) { subtitleLineHeight.toDp() } +
            contentGap +
            bottomPad
        val availableHeight = (maxHeight - headerHeight).coerceAtLeast(0.dp)
        var shown = 0
        for (candidate in minOf(3, noteCount) downTo 0) {
            val previewsHeight = if (candidate == 0) {
                0.dp
            } else {
                previewHeight * candidate + previewGap * (candidate - 1)
            }
            val cueHeightWithGap = if (noteCount > candidate) {
                if (candidate == 0) cueHeight else previewGap + cueHeight
            } else {
                0.dp
            }
            if (previewsHeight + cueHeightWithGap <= availableHeight) {
                shown = candidate
                break
            }
        }
        val showCue = noteCount > shown && (shown > 0 || availableHeight >= cueHeight)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topPad, bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .height(numberHeight)
                    .widthIn(min = 26.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    fontFamily = LocalDisplayFontFamily.current,
                    fontSize = 20.sp,
                    lineHeight = numberLineHeight,
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = (-0.025).em,
                    color = numberColor,
                    maxLines = 1,
                )
                // 月视图的小点是「有备注」的灰点，纵览的小点是当天第一颗颜色；
                // 两个点都锚在日期数字右上角，随手指在同一个位置交接。
                if (hasNote && p < 1f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-1).dp)
                            .size(4.dp)
                            .background(
                                normalDotColor.copy(alpha = normalDotColor.alpha * (1f - p)),
                                CircleShape,
                            ),
                    )
                }
                if (overviewDotColor != null && p > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-1).dp)
                            .size(4.dp)
                            .background(
                                overviewDotColor.copy(alpha = overviewDotColor.alpha * p),
                                CircleShape,
                            ),
                    )
                }
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = almanac.cellText,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = if (short) 9.5.sp else 10.sp,
                lineHeight = subtitleLineHeight,
                letterSpacing = 0.01.em,
                color = subtitleColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
            Spacer(Modifier.height(contentGap))
            if (p < OVERVIEW_STRIP_FADE_END) {
                val stripAlpha = (1f - p / OVERVIEW_STRIP_FADE_END).coerceIn(0f, 1f)
                DayStrip(
                    colors = dayColors,
                    selected = isSelected,
                    emptyColor = stripEmptyColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = stripAlpha },
                )
            } else if (shown > 0 || showCue) {
                val notesAlpha = (
                    (p - OVERVIEW_STRIP_FADE_END) / (1f - OVERVIEW_STRIP_FADE_END)
                    ).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = previewSidePad)
                        .graphicsLayer { alpha = notesAlpha },
                    verticalArrangement = Arrangement.spacedBy(previewGap),
                ) {
                    previewTexts.take(shown).forEach { line ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(previewHeight)
                                .clip(RoundedCornerShape(4.dp))
                                .background(previewBg)
                                .padding(horizontal = previewInnerPad),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = line,
                                fontSize = 9.5.sp,
                                lineHeight = previewLineHeight,
                                color = previewInk,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (showCue) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(cueHeight),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = "…",
                                modifier = Modifier.padding(start = previewInnerPad),
                                fontSize = 10.sp,
                                lineHeight = previewLineHeight,
                                color = cueInk,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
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
) {
    // 日期格里的数字跟月份大标题、日帖头大号日期用同一套字体口径：默认衬线，或跟随系统。
    val fontFamily = LocalDisplayFontFamily.current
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
    notesProgress: Float,
    noteTargetSlot: String,
    noteDraft: String,
    onDraftChange: (String) -> Unit,
    onSelectNoteTarget: (String) -> Unit,
    onToggleNoteEditing: () -> Unit,
    onEditNote: (String) -> Unit,
    onNotesAtTopChange: (Boolean) -> Unit,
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
    Column(modifier = modifier) {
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
                    fontFamily = LocalDisplayFontFamily.current,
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
                entry = entry,
                targetSlot = noteTargetSlot,
                draft = noteDraft,
                onDraftChange = onDraftChange,
                onSelectTarget = onSelectNoteTarget,
                colors = colors,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        } else if (notesProgress >= NOTES_EXPANDED_AT) {
            val alpha = (
                (notesProgress - NOTES_EXPANDED_AT) / (1f - NOTES_EXPANDED_AT)
                ).coerceIn(0f, 1f)
            ExpandedNotes(
                date = date,
                entry = entry,
                colors = colors,
                onEditNote = onEditNote,
                onAtTopChange = onNotesAtTopChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer { this.alpha = alpha },
            )
        } else if (notesProgress > 0f) {
            val alpha = (1f - notesProgress / NOTES_EXPANDED_AT).coerceIn(0f, 1f)
            CollapsedNotes(
                date = date,
                entry = entry,
                colors = colors,
                onEditNote = onEditNote,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer { this.alpha = alpha },
            )
        } else if (hasNote) {
            CollapsedNotes(
                date = date,
                entry = entry,
                colors = colors,
                onEditNote = onEditNote,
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
 *
 * **挂色备注列不列出来，看的是这个槽里有没有字，不是这天涂没涂那个颜色。**
 * 长按编辑卡里的十二色都能选（备注归属和涂色本来就是两条线），选了没涂的绿色后，
 * 那句话仍要留在列表里、带一颗绿点；以前这里只从 colorIds 里取槽，于是字明明在库里、
 * 界面上却消失，等用户补涂了绿色才"回来"（2026-12-20 修）。落单的挂色槽排在
 * 当天涂过的颜色后面，按色板顺序摆；旧版 noteSlots 也一直把它们列出来。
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
    // 颜色撤了 / 从来没涂过，但备注还挂在它上面：不能丢，也不能等补涂才显示。
    val orphanSlots = notes.keys
        .filter { !isColorlessSlot(it) && it !in entry.colorIds && !notes[it].isNullOrEmpty() }
        .sortedBy { slot ->
            Palette.colors.indexOfFirst { it.id == slot }.let { if (it < 0) Int.MAX_VALUE else it }
        }
    return (freeSlots + coloredSlots + orphanSlots).map { slot ->
        HomeNote(
            slot = slot,
            text = notes.getValue(slot),
            // 留白槽才画空心圈；只要挂在某个颜色上，就画那个颜色的点（落单的挂色槽也一样，
            // 没有涂色快照时 recordColor 会回退到当前色板，比如那颗绿色）。
            dotColor = if (isColorlessSlot(slot)) null else recordColor(entry, slot),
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
    onAtTopChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val notes = rememberHomeNotes(entry)
    val scroll = rememberScrollState()
    LaunchedEffect(date) {
        if (scroll.value > 0) scroll.scrollTo(0)
    }
    // 全文列表滚回顶边后，下一次下滑才归外层的跟手收起用；列表没到顶时不能抢手势。
    // 进度越过阈值前列表还在折叠备注的淡出阶段，此时 onAtTopChange 保持上一次值；
    // 首次进入展开态时这个 effect 会先报一次 true，因为新列表的 scroll 值是 0。
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.value == 0 }.collect { atTop ->
            onAtTopChange(atTop)
        }
    }
    Column(
        modifier = modifier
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

/**
 * 月帖里的备注编辑区：一个输入框，一次编辑一个槽位（同一颜色最多一句）。
 *
 * 上面那排色签就是旧版「一个颜色一行输入框」的替代，也是这次补回来的快捷入口：
 * - 当天涂过的每个颜色，按涂色顺序排；涂完色点「写备注」会默认落在第一个还没写字的颜色上，
 *   不用先想好写什么，也不用再去长按弹窗里挂颜色。
 * - 颜色已经取消 / 从没涂过，但备注还挂在它上面的槽也列出来，不然那句话在编辑态没入口。
 * - 末尾固定一颗「留白」，写不归属任何颜色的话（可以连着写好几句）。
 *
 * 点一颗色签只做一件事：把 `targetSlot` 换过去。输入框始终是同一个节点，焦点留在原处，
 * 键盘不会被收起再弹一次；目标颜色已经有备注时原文载回来接着改（不会被新写的一句覆盖），
 * 空槽则从空白开始。文字先放在外面的 noteDraft 里，换色签 / 收起 / 换天时存回原来的槽，
 * 所以也不会丢字 —— 没有单独的保存键，「收起」就是存好并把编辑区关上。
 */
@Composable
private fun MonthNoteEditor(
    date: LocalDate,
    entry: DayEntry?,
    targetSlot: String,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSelectTarget: (String) -> Unit,
    colors: MonthSheetColors,
    modifier: Modifier = Modifier,
) {
    val requester = remember { FocusRequester() }
    val editorView = LocalView.current
    val editorContext = LocalContext.current
    var focused by remember { mutableStateOf(false) }
    val border by animateColorAsState(
        targetValue = if (focused) colors.primary else colors.line,
        animationSpec = tween(200),
        label = "noteEditorBorder",
    )
    // 换槽（点色签）时另起一份输入状态，光标落在原文末尾；同一个槽内打字时这份状态不重置，
    // 输入法的 composing 区间不会被打断。
    //
    // **不能再拿 draft 去回写 field。** 之前这里跟着每次 noteDraft 变化做一次 LaunchedEffect
    // 同步，一旦把逐字保存接回库，提交—重组—异步 effect 的先后就会抖：effect 里还握着上一帧
    // 的 draft，把已经敲到下一个字的 field 覆盖回去，输入法正在拼的整段也随之被打乱（真机/
    // 模拟器都复现过「rednote 只落成 redn」以及拼音 composing 被拆碎）。现在 field 就是
    // 编辑期间唯一的事实来源，外面只收它报上来的文字；只有换日期 / 换槽位才重新初始化。
    var field by remember(date, targetSlot) {
        mutableStateOf(TextFieldValue(draft, TextRange(draft.length)))
    }
    // 进入编辑态（点「写备注」）就把焦点交给输入框，键盘直接起来。
    LaunchedEffect(date) {
        runCatching { requester.requestFocus() }
    }

    // 换一颗色签只换「这一句归谁」：
    //
    // 1. 如果输入法已经把 composing 文字放进了输入框（field.composition != null，Gboard 等），
    //    先重启一次输入会话（`restartInput` 不清焦点、不收起键盘）。否则直接换掉
    //    TextFieldValue，Gboard 会把旧的 composing 文本重新 commit 回来 —— 模拟器里实测
    //    旧槽的 "redn o" 会被它改成 "redno" 写进刚选中的新颜色（真实拼音输入同样会中招）。
    //    旧文字上一步已随 `commitNoteDraft` 存好，丢掉旧槽的 composing 状态正合适。
    //    **但候选栏里的字还没进输入框时（field.composition == null，讯飞输入法常见）不能
    //    restartInput**：那会把用户还没上屏的候选整段丢掉（OnePlus 上实测）。这时只换槽位，
    //    候选栏和焦点都留着，上屏后自然写进新选中的颜色。
    // 2. 再换槽位（旧槽的草稿存好、新槽的原文载回来）。
    // 3. 色签不是可聚焦控件；这只是兜底：万一某个输入法/焦点实现把焦点抢走，
    //    只要点击前还在写，就把它还给输入框，键盘不会来回收放。
    fun switchNoteTarget(id: String) {
        if (field.composition != null) {
            editorContext.getSystemService(InputMethodManager::class.java)?.restartInput(editorView)
        }
        onSelectTarget(id)
        if (focused) runCatching { requester.requestFocus() }
    }

    val painted = entry?.colorIds.orEmpty()
    val notes = entry?.notes.orEmpty()
    // 落单的挂色备注（颜色没涂 / 已取消但字还在）也要有编辑入口，按色板顺序排在后面。
    val orphanSlots = notes.keys
        .filter { !isColorlessSlot(it) && it !in painted && !notes[it].isNullOrEmpty() }
        .sortedBy { slot ->
            Palette.colors.indexOfFirst { it.id == slot }.let { if (it < 0) Int.MAX_VALUE else it }
        }
    val chipIds = (painted + orphanSlots).distinct()
    // 色签只占一行，横向滑。当天涂了七八个颜色时，FlowRow 会折成两三排、把输入框挤得只剩一条缝
    //（OnePlus 上键盘弹起后整块编辑区只有约 143dp 高，两排色签就吃掉一半）；这里固定 30dp 一行，
    // 选中的那颗若在屏幕外就自动滚进来。
    val chipState = rememberLazyListState()
    val selectedChipIndex = if (isColorlessSlot(targetSlot)) chipIds.size else chipIds.indexOf(targetSlot)
    LaunchedEffect(selectedChipIndex, chipIds) {
        if (selectedChipIndex >= 0) {
            val visible = chipState.layoutInfo.visibleItemsInfo.any { it.index == selectedChipIndex }
            if (!visible && selectedChipIndex > 0) chipState.animateScrollToItem(selectedChipIndex)
        }
    }

    Column(modifier = modifier.padding(top = 7.dp, bottom = 10.dp)) {
        Text(
            text = "选择要写备注的颜色",
            modifier = Modifier.padding(start = 2.dp),
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.04.em,
            color = colors.muted,
            maxLines = 1,
        )
        Spacer(Modifier.height(5.dp))
        LazyRow(
            state = chipState,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(chipIds, key = { it }) { id ->
                val palette = remember(id) { Palette.byId(id) }
                val label = palette?.displayName() ?: "其他颜色"
                val dot = recordColor(entry, id)
                val hasNote = !notes[id].isNullOrEmpty()
                NoteColorChip(
                    label = label,
                    dotColor = dot,
                    selected = targetSlot == id,
                    hasNote = hasNote,
                    colors = colors,
                    onClick = {
                        if (targetSlot != id) switchNoteTarget(id)
                    },
                )
            }
            item(key = "NOTE_COLOR_CHIP_BLANK") {
                NoteColorChip(
                    label = "留白",
                    dotColor = null,
                    selected = isColorlessSlot(targetSlot),
                    hasNote = false,
                    colors = colors,
                    onClick = {
                        // 每次点「留白」都是一句新的留白：已经写下的那句仍留在原来那个槽里。
                        switchNoteTarget(NOTE_WITHOUT_COLOR)
                    },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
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
                        val previous = field.text
                        // 新写的备注封顶 240 字；但已经在库里的长备注（240 以上）不受影响，
                        // 照样能接着改，也能改短 —— 否则从色签载入旧长备注会一个字都敲不进去。
                        val allowed = next.text.length <= NOTE_LIMIT ||
                            next.text.length < previous.length ||
                            previous.length > NOTE_LIMIT
                        if (allowed) {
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
}

/**
 * 编辑区里的一颗色签：小圆点 + 颜色名（「留白」是空心点）。
 *
 * 选中的那颗用主题浅容器底 + 主题色描边，和日期格的「今天」是同一套主次关系；
 * 未选中的是透明底 + 一条淡线，不抢输入框的注意力。
 */
@Composable
private fun NoteColorChip(
    label: String,
    dotColor: Color?,
    selected: Boolean,
    hasNote: Boolean,
    colors: MonthSheetColors,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    val background by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else Color.Transparent,
        animationSpec = tween(180),
        label = "noteColorChipBg",
    )
    val edge by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.lineStrong,
        animationSpec = tween(180),
        label = "noteColorChipEdge",
    )
    val content = if (selected) colors.onPrimaryContainer else colors.inkSoft
    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, edge, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics {
                val what = if (dotColor == null) {
                    "留白，不归属任何颜色"
                } else if (hasNote) {
                    "$label，已有备注"
                } else {
                    label
                }
                contentDescription = if (selected) "$what，已选中" else what
                this.selected = selected
            }
            .padding(start = 8.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .then(
                    if (dotColor != null) {
                        Modifier.background(dotColor, CircleShape)
                    } else {
                        Modifier.border(
                            width = 1.3.dp,
                            color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.65f) else colors.outline,
                            shape = CircleShape,
                        )
                    },
                ),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            letterSpacing = 0.01.em,
            color = content,
            maxLines = 1,
        )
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
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val dotSize = if (short) 28.dp else 31.dp
                // 图例不是贴着托盘内边排的：它的小圆点左边缘要对齐下方第一列色点
                // 「选中态」最外侧墨环的左边缘。这样上面那行名字和下面色盘共用一个
                // 视觉起点；未选中的圆点只会在这条线右边约 4dp（选中态本来就向外
                // 鼓出一圈），不会再出现现在这种"图例贴在托盘边、色盘整体往里缩
                // 了一大截"的错位。按真实宽度现算，窄屏 / 短屏也会自动对齐。
                val legendStart = selectedSwatchLeftInset(maxWidth, dotSize).coerceAtLeast(0.dp)
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (ids.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = legendStart,
                                    end = 2.dp,
                                    bottom = if (short) 4.dp else 6.dp,
                                ),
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
                        dotSize = dotSize,
                        rowSpacing = if (short) 4.dp else 7.dp,
                        columnSpacing = COLOR_PICKER_COLUMN_SPACING,
                        ringGapColor = colors.tray,
                    )
                }
            }
        }
    }
}
