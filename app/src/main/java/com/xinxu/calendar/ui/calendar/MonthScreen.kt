package com.xinxu.calendar.ui.calendar

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.xinxu.calendar.data.Backup
import com.xinxu.calendar.data.DayEntry
import com.xinxu.calendar.data.DayEntryStore
import com.xinxu.calendar.data.NOTE_WITHOUT_COLOR
import com.xinxu.calendar.data.Palette
import com.xinxu.calendar.data.colorlessSlotsInUse
import com.xinxu.calendar.data.computeMonthStats
import com.xinxu.calendar.data.isColorlessSlot
import com.xinxu.calendar.data.nextFreeColorlessSlot
import com.xinxu.calendar.ui.debug.ColorLabScreen
import com.xinxu.calendar.ui.motion.HorizontalSlidePage
import com.xinxu.calendar.ui.motion.XinxuMotion
import com.xinxu.calendar.ui.settings.SettingsScreen
import com.xinxu.calendar.ui.stats.MonthStatsScreen
import com.xinxu.calendar.ui.stats.YearScreen
import com.xinxu.calendar.ui.theme.PaletteOverrideStore
import com.xinxu.calendar.ui.theme.displayName
import com.xinxu.calendar.ui.theme.recordColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/** 左右各留 100 年的翻页余地，让「今天」始终在正中间。 */
internal const val PAGE_COUNT = 2400
internal const val INITIAL_PAGE = PAGE_COUNT / 2

/** 退场动画收尾的兜底等待，不是动画规格本身。 */
private const val STATS_EXIT_SETTLE_MS = 200L

/**
 * 首页「月帖」。
 *
 * 月历、日帖头、备注统一在一张纸卡里；色盘搬到纸外的独立托盘。页面状态都在这里，
 * 画法在 [MonthSheetHome]：这样翻月、今天、跳月、统计、设置这些入口还走同一份数据与导航。
 *
 * 备注只有一处内容源：纸内、日帖头下方。折叠态按屏幕高度展示能完整放下的备注，
 * 再往下渐隐一条提示；上滑后月历收成一周，下面摊开全部备注的完整内容；下滑则把
 * 整月格子拉高，摊开每一格的备注索引（纵览页），点某天回来读全文。
 * 点「写备注」后，输入框上方是一排色签：当天涂过的颜色 + 留白，默认落在第一个还没写字的
 * 颜色上；点色签只换归属，不抢输入框的焦点、不重新唤起输入法。挂色备注列不列出来只看
 * 那个槽里有没有字，颜色有没有涂在这天是另一回事。
 */
@Composable
fun MonthScreen(store: DayEntryStore, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    val anchorMonth = remember { YearMonth.from(today) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = INITIAL_PAGE) { PAGE_COUNT }

    // 调色盘（十二色的自定义页）：入口仍在设置里。
    var colorLabOpen by remember { mutableStateOf(false) }

    // 数据读完之前不画可交互首页，启动画面会盖到这里。
    if (!store.ready) return

    var selectedDate by remember { mutableStateOf(today) }
    var anchorDay by remember { mutableStateOf(today.dayOfMonth) }

    // 月帖里的「写备注」只有一个输入框，但一次只编辑一个槽位：某个颜色的那句，或一句
    // 不归属任何颜色的「留白」。写的时候先留在 noteDraft 里（输入框的 composing / 光标
    // 状态不被数据库回写打断）；收起、换颜色、换天时会把它存回原来的槽。
    var noteEditing by remember { mutableStateOf(false) }
    // 当前编辑的是哪个槽：某个颜色 id，或以 "" / "_n" 表示的留白槽。
    // 编辑区的色签切换它；同一句话不会因为换个颜色就被复制一份。
    var noteTargetSlot by remember { mutableStateOf(NOTE_WITHOUT_COLOR) }
    var noteDraft by remember { mutableStateOf("") }
    // 上滑后的完整备注页：月历只留选中那一周，色盘让位给全部备注。换天保持展开，
    // 方便在同一周里读其它日子的字；点今天 / 按返回 / 在备注列表顶继续下滑会收回。
    var notesExpanded by remember { mutableStateOf(false) }
    // 下滑后的整月纵览：整月格子拉高、色盘和日帖区让位，每格列最多三条备注开头。
    // 与上滑备注页互斥；点日期、上滑、返回或回到今天都会收回。
    var overviewOpen by remember { mutableStateOf(false) }

    // 长按备注的改字 / 改归属弹窗，和从弹窗进入的全屏编辑。
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var fullScreenNoteId by remember { mutableStateOf<String?>(null) }

    // 统计、年度、月份选择都还是原来的入口与页面。
    var statsMonth by remember { mutableStateOf<YearMonth?>(null) }
    var statsVisible by remember { mutableStateOf(false) }
    var yearShown by remember { mutableStateOf(today.year) }
    var yearOpen by remember { mutableStateOf(false) }
    var yearVisible by remember { mutableStateOf(false) }
    var pickerOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }

    // 备份导出 / 导入。
    var backupBusy by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var pendingExport by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val text = pendingExport
        pendingExport = null
        if (uri == null || text == null) {
            backupBusy = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(text.toByteArray())
                    } ?: error("打不开这个位置")
                }.isSuccess
            }
            backupBusy = false
            backupMessage = if (ok) "导出完成" else "没能写到那个位置，换一个再试"
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            backupBusy = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes().decodeToString()
                    } ?: error("打不开这个文件")
                    Backup.decode(text)
                }
            }
            backupBusy = false
            result.fold(
                onSuccess = { days ->
                    val changed = store.merge(days)
                    backupMessage = "读回 ${days.size} 天，其中 $changed 天有更新"
                },
                onFailure = { backupMessage = it.message ?: "导入失败" },
            )
        }
    }

    val visibleMonth = anchorMonth.plusMonths((pagerState.currentPage - INITIAL_PAGE).toLong())

    // 把手里这一句存回它现在归属的槽。空串等于删掉这条（和逐字落库时的语义一样）。
    // 只有真的变了才写库：点开编辑区又原样收起，不该平白刷新一次 updatedAt。
    fun commitNoteDraft() {
        if (!noteEditing) return
        if (store.notesOf(selectedDate)[noteTargetSlot].orEmpty() != noteDraft) {
            store.setNote(selectedDate, noteTargetSlot, noteDraft)
        }
    }
    fun finishEditing() {
        if (!noteEditing) return
        commitNoteDraft()
        noteDraft = ""
        noteEditing = false
    }

    // 点「写备注」进编辑态时默认落在哪：
    // 先看当天涂过、还没写字的那些颜色（按涂色顺序），于是「涂完色顺手写一句」不用再挑颜色；
    // 都写过了（或这天没涂色），就给一句全新的留白。
    fun beginEditing() {
        val entry = store.entryOf(selectedDate)
        val notes = entry?.notes.orEmpty()
        noteTargetSlot = entry?.colorIds?.firstOrNull { notes[it].isNullOrEmpty() }
            ?: nextSheetNoteSlot(notes)
        noteDraft = notes[noteTargetSlot].orEmpty()
        noteEditing = true
    }

    // 翻月之后，选中日跟到这个月的同一天。正在写的话先把这一句存回原来的日期。
    LaunchedEffect(visibleMonth) {
        if (noteEditing) {
            finishEditing()
        }
        overviewOpen = false
        if (visibleMonth != YearMonth.from(selectedDate)) {
            selectedDate = visibleMonth.atDay(anchorDay.coerceAtMost(visibleMonth.lengthOfMonth()))
        }
    }

    // 同月换天：先把这一句存回原来的日期，再合上编辑区走过去。
    val selectDate: (LocalDate) -> Unit = { target ->
        // 从纵览里点日期，先合上纵览；用户要的是那一天在月帖里的完整备注。
        overviewOpen = false
        if (target != selectedDate) {
            if (noteEditing) {
                finishEditing()
            }
            selectedDate = target
            anchorDay = target.dayOfMonth
        }
    }
    val jumpToToday: () -> Unit = {
        finishEditing()
        editingNoteId = null
        notesExpanded = false
        overviewOpen = false
        selectedDate = today
        anchorDay = today.dayOfMonth
        scope.launch { pagerState.animateScrollToPage(INITIAL_PAGE) }
    }

    BackHandler(enabled = notesExpanded && !noteEditing) { notesExpanded = false }
    BackHandler(enabled = overviewOpen && !noteEditing) { overviewOpen = false }
    BackHandler(enabled = noteEditing) { finishEditing() }

    LaunchedEffect(statsMonth) {
        if (statsMonth != null) statsVisible = true
    }
    LaunchedEffect(statsVisible) {
        if (!statsVisible && statsMonth != null) {
            delay(STATS_EXIT_SETTLE_MS)
            statsMonth = null
        }
    }
    LaunchedEffect(yearOpen) {
        if (yearOpen) yearVisible = true
    }
    LaunchedEffect(yearVisible) {
        if (!yearVisible && yearOpen) {
            delay(STATS_EXIT_SETTLE_MS)
            yearOpen = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        MonthSheetHome(
            store = store,
            pagerState = pagerState,
            anchorMonth = anchorMonth,
            visibleMonth = visibleMonth,
            today = today,
            selectedDate = selectedDate,
            noteEditing = noteEditing,
            notesExpanded = notesExpanded,
            overviewOpen = overviewOpen,
            noteTargetSlot = noteTargetSlot,
            noteDraft = noteDraft,
            onDraftChange = { noteDraft = it },
            onSelectNoteTarget = { id ->
                // 换色签前先把正在写的这一句存回旧槽（写空了就删除旧槽的备注）。
                commitNoteDraft()
                // 「留白」色签给一句新的、还没归属的话；每次点它都取下一个空槽，
                // 已经写在留白槽里的句子不会被下一句盖掉（上一步已存好）。
                val target = if (id == NOTE_WITHOUT_COLOR) {
                    nextSheetNoteSlot(store.notesOf(selectedDate))
                } else {
                    id
                }
                noteTargetSlot = target
                // 目标颜色已经有备注时，把那句话载回来接着改；空槽则从空白开始。
                noteDraft = store.notesOf(selectedDate)[target].orEmpty()
            },
            onSelectDate = selectDate,
            onJumpToToday = jumpToToday,
            onOpenStats = {
                finishEditing()
                overviewOpen = false
                statsMonth = visibleMonth
            },
            onOpenColorLab = {
                finishEditing()
                overviewOpen = false
                colorLabOpen = true
            },
            onOpenPicker = {
                finishEditing()
                overviewOpen = false
                pickerOpen = true
            },
            onOpenSettings = {
                finishEditing()
                overviewOpen = false
                settingsOpen = true
            },
            onToggleNoteEditing = {
                if (noteEditing) {
                    finishEditing()
                } else {
                    overviewOpen = false
                    beginEditing()
                }
            },
            onExpandNotes = {
                overviewOpen = false
                notesExpanded = true
            },
            onCollapseNotes = { notesExpanded = false },
            onOpenOverview = {
                if (!notesExpanded && !noteEditing) overviewOpen = true
            },
            onCollapseOverview = { overviewOpen = false },
            onEditNote = { editingNoteId = it },
            modifier = Modifier.fillMaxSize(),
        )

        statsMonth?.let { month ->
            MonthPageOverlay(visible = statsVisible, onDismiss = { statsVisible = false }) {
                MonthStatsScreen(
                    stats = remember(month, store.ready, PaletteOverrideStore.overrides) {
                        computeMonthStats(
                            entries = store.entriesOf(month),
                            yearMonth = month,
                            overrides = PaletteOverrideStore.overrides,
                        )
                    },
                    onClose = { statsVisible = false },
                    onOpenYear = {
                        yearShown = month.year
                        yearOpen = true
                    },
                )
            }
        }

        if (yearOpen) {
            MonthPageOverlay(visible = yearVisible, onDismiss = { yearVisible = false }) {
                YearScreen(
                    year = yearShown,
                    entries = remember(yearShown, store.ready) {
                        store.allEntries().filter { it.date.year == yearShown }
                    },
                    onYearChange = { yearShown = it },
                    onPickMonth = { monthValue ->
                        val target = YearMonth.of(yearShown, monthValue)
                        yearVisible = false
                        statsVisible = false
                        val delta = ChronoUnit.MONTHS.between(anchorMonth, target).toInt()
                        val page = (INITIAL_PAGE + delta).coerceIn(0, PAGE_COUNT - 1)
                        scope.launch {
                            if (abs(delta) <= 2) pagerState.animateScrollToPage(page)
                            else pagerState.scrollToPage(page)
                        }
                    },
                    onClose = { yearVisible = false },
                )
            }
        }

        HorizontalSlidePage(visible = settingsOpen, onDismiss = { settingsOpen = false }) {
            SettingsScreen(
                busy = backupBusy,
                message = backupMessage,
                onExport = {
                    backupBusy = true
                    backupMessage = null
                    pendingExport = Backup.encode(store.allEntries())
                    exportLauncher.launch(Backup.suggestedFileName())
                },
                onImport = {
                    backupBusy = true
                    backupMessage = null
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                onOpenColorLab = { colorLabOpen = true },
                onClose = { settingsOpen = false },
            )
        }

        if (pickerOpen) {
            MonthPickerDialog(
                visible = visibleMonth,
                onPick = { target ->
                    pickerOpen = false
                    val delta = ChronoUnit.MONTHS.between(anchorMonth, target).toInt()
                    val page = (INITIAL_PAGE + delta).coerceIn(0, PAGE_COUNT - 1)
                    scope.launch {
                        if (abs(delta) <= 2) pagerState.animateScrollToPage(page)
                        else pagerState.scrollToPage(page)
                    }
                },
                onDismiss = { pickerOpen = false },
            )
        }

        editingNoteId?.let { slot ->
            if (fullScreenNoteId == null) {
                NoteEditDialog(
                    date = selectedDate,
                    entry = store.entryOf(selectedDate),
                    initialColorId = slot,
                    onNoteChange = { noteSlot, text -> store.setNote(selectedDate, noteSlot, text) },
                    onMoveNote = { from, to ->
                        store.moveNote(selectedDate, from, to)
                        editingNoteId = to
                    },
                    onExpandNote = { expanded ->
                        editingNoteId = expanded
                        fullScreenNoteId = expanded
                    },
                    onDismiss = { editingNoteId = null },
                )
            }
        }

        fullScreenNoteId?.let { slot ->
            NoteFullScreenEditor(
                date = selectedDate,
                colorId = slot,
                dotColor = recordColor(store.entryOf(selectedDate), slot),
                value = store.notesOf(selectedDate)[slot].orEmpty(),
                onValueChange = { store.setNote(selectedDate, slot, it) },
                onDismiss = { fullScreenNoteId = null },
            )
        }

        HorizontalSlidePage(visible = colorLabOpen, onDismiss = { colorLabOpen = false }) {
            ColorLabScreen(onClose = { colorLabOpen = false })
        }
    }
}

/**
 * 新写一条无归属备注时用的槽。
 *
 * 无归属槽本来不唯一（见 `DayEntry.kt`）。这里不回收中间的洞，而是**总取最大的编号 + 1**：
 * 首页按编号从大到小展示无归属备注，于是刚收起的这一条一定排在最前，不会被折叠态挤掉。
 */
private fun nextSheetNoteSlot(notes: Map<String, String>): String {
    if (colorlessSlotsInUse(notes).isEmpty()) return NOTE_WITHOUT_COLOR
    val max = notes.keys.mapNotNull { key ->
        if (key.startsWith("_")) key.drop(1).toIntOrNull() else null
    }.maxOrNull()
    return "_${(max ?: 0) + 1}"
}

/**
 * 统计页与年度页共用的、盖在月视图上面的一层。没有压暗遮罩，也不用系统 Dialog。
 */
@Composable
private fun MonthPageOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    BackHandler(enabled = visible) { onDismiss() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(XinxuMotion.pageRise()) { it } +
                fadeIn(XinxuMotion.effects()),
            exit = slideOutVertically(XinxuMotion.pageRise()) { it / 6 } +
                fadeOut(XinxuMotion.effects()),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) { content() }
        }
    }
}

@Composable
private fun NoteExpandButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "全屏写这条备注" },
        contentAlignment = Alignment.Center,
    ) {
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Canvas(Modifier.size(16.dp)) { drawExpandGlyph(color) }
    }
}

/**
 * 四个角（⛶）—— "铺满屏幕"最通用的画法。
 *
 * 一开始画的是两个对角折线（↖ ↘），真机上根本看不出是什么：图标只有 16dp，
 * 两个孤立的角容易被读成排版错位。四个角合起来才是一个明确的"全屏"符号。
 */
private fun DrawScope.drawExpandGlyph(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val arm = 0.32f // 每个角的两条边各画多长（占整个图标的比例）

    /** 一个角：从竖边的一点折到顶点、再折到横边的一点。(dx, dy) 决定它朝向哪个角。 */
    fun corner(x: Float, y: Float, dx: Float, dy: Float) = Path().apply {
        moveTo(x + dx * arm * w, y)
        lineTo(x, y)
        lineTo(x, y + dy * arm * h)
    }

    drawPath(corner(0.06f * w, 0.06f * h, 1f, 1f), color, style = stroke)
    drawPath(corner(0.94f * w, 0.06f * h, -1f, 1f), color, style = stroke)
    drawPath(corner(0.06f * w, 0.94f * h, 1f, -1f), color, style = stroke)
    drawPath(corner(0.94f * w, 0.94f * h, -1f, -1f), color, style = stroke)
}

/**
 * 铺满屏幕写一条备注。
 *
 * ## 为什么要它
 *
 * 面板里的输入框最高 120dp（大约四行）。写引文、写长日记时四行不够用 —— 用户 2026-10-17 说得很直白：
 * "我们的输入框可以放下四行文字，如果这还不够用，那么我觉得应该能够打开一个更纯粹的文本编辑界面"。
 *
 * ## 为什么是"抬手点图标进"，不是"写满了自动跳"
 *
 * 自动跳会把正在打字的人从当前排版里拽走（光标位置、周围上下文全变），而短备注根本不需要它。
 * 所以入口做成输入框右下角一个 30dp 的图标 —— 进不进由写字的人自己定。
 * 图标会遮字这一点是用户特意提的，所以输入框右侧**永久留出 34dp**，文字不会跑到它底下。
 *
 * ## 为什么底部只有一个「完成」
 *
 * 这个页面只负责**写字**。换颜色归属、删掉这条这类动作仍然留在长按进来的那张小卡片里。
 * `完成` 也不是"提交"—— 字早就逐字落库了（`DayEntryStore.setNote`），它只是"把屏幕还给我"。
 */
@Composable
private fun NoteFullScreenEditor(
    date: LocalDate,
    colorId: String,
    dotColor: Color?,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val paletteColor = remember(colorId) { Palette.byId(colorId) }
    val focusRequester = remember { FocusRequester() }

    // 编辑区自己的滚动状态（2026-10-30 晚加）。
    val editorScroll = rememberScrollState()

    // 同 NoteField：光标落在文字末尾，不是开头（程序聚焦时 selection 初值是 0）。
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    LaunchedEffect(value) {
        if (field.text != value) field = TextFieldValue(value, TextRange(value.length))
    }

    // 进来就是要写字的：直接把焦点给到文本框、键盘跟着弹起来，不用再点一下。
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // 键盘弹起时，把**光标**带进视口 —— 不是无脑滚到底（2026-10-30 第三次修）。
    //
    // 前两版无脑 `scrollTo(maxValue)`：光标在末尾时没问题，但用户把光标放到开头
    //（「自|定义」）再唤出键盘，整段会被推到底、开头那几行直接顶出屏幕。
    // 现在按光标的实际位置算：让它落在视口靠上三分之一处，上下都留余量。
    // 光标在哪儿就滚到哪儿，不再假设"总在末尾"。
    //
    // `maxValue` 仍然作为 key：键盘动画期间容器连续变矮、视口高度在变，要跟着重算。
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    // 编辑区滚动视口的高度。`ScrollState.viewportSize` 在这个 Compose 版本上取不到，
    // 就在容器上自己记一个 —— 反正我们只需要知道"能看见多高"。
    var viewportHeight by remember { mutableStateOf(0) }
    val imeHeight = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(imeHeight, viewportHeight, editorScroll.maxValue) {
        if (imeHeight <= 0) return@LaunchedEffect
        val layout = textLayout ?: return@LaunchedEffect
        if (viewportHeight <= 0) return@LaunchedEffect
        delay(50)
        val cursorTop = layout.getCursorRect(field.selection.end).top
        val target = (cursorTop - viewportHeight / 3f).roundToInt()
            .coerceIn(0, editorScroll.maxValue)
        editorScroll.scrollTo(target)
    }

    BackHandler(onBack = onDismiss)
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // 页面背景由外面的 Surface 画满整窗（含状态栏 / 手势条）；内容自己让开系统栏。
                .windowInsetsPadding(WindowInsets.systemBars)
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
                // 顶栏：收起 + 这条挂在谁身上（**只读**）。写字的人得知道自己在写哪一条，
                // 但改归属是另一件事，留在长按那张卡片里 —— 一个页面只做一件事。
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .semantics { contentDescription = "收起" },
                        contentAlignment = Alignment.Center,
                    ) {
                        val iconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        Canvas(Modifier.size(18.dp)) { drawChevronDown(iconColor) }
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .then(
                                if (dotColor != null) {
                                    Modifier.background(dotColor, CircleShape)
                                } else {
                                    Modifier.border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = CircleShape,
                                    )
                                },
                            ),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${date.monthValue}月${date.dayOfMonth}日 · " +
                            (paletteColor?.displayName() ?: "不归属任何颜色"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(12.dp))

                // 输入框按内容长高，滚动交给外面这一层（见函数开头 editorScroll 的说明）。
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .onSizeChanged { viewportHeight = it.height }
                        .verticalScroll(editorScroll),
                ) {
                    BasicTextField(
                        value = field,
                        onValueChange = {
                            field = it
                            onValueChange(it.text)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            // 行距松一点：全屏写长文时，行挤在一起读着累。
                            lineHeight = 26.sp,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        // 记住排版结果，键盘弹起时按光标在文本里的实际 y 算滚动目标。
                        onTextLayout = { textLayout = it },
                        decorationBox = { innerTextField ->
                            Box(Modifier.fillMaxWidth()) {
                                if (field.text.isEmpty()) {
                                    Text(
                                        text = "写点什么…",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text("完成") }
                }
            }
        }
}

/** 顶栏那个"收起来"的折角（∨）。 */
private fun DrawScope.drawChevronDown(color: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(0.16f * w, 0.34f * h)
        lineTo(0.50f * w, 0.68f * h)
        lineTo(0.84f * w, 0.34f * h)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/**
 * 长按月帖备注区里的一条备注之后弹出来的「改这一句」卡片。
 *
 * 一次做完两件事：改文字、改这句话挂在哪一个颜色上。
 *
 * 月帖底下的「写备注」只负责**新写一句**。长按已有备注进来的用户心里想的是
 * "改**这一句**"，所以这里只摆这一条，顺手把候选颜色一并摊开。
 *
 * 候选颜色**给全部十二色 + 一个「不归属」**（十三个位置，6 + 7 分两排摆）。
 *
 * **备注挂在哪个颜色上，和"这天涂了什么色"是两件事**，所以十二色全部可挑。
 * 挂到一个没涂的颜色上不会让日历色条多出一段，那句话照样在月帖备注区里 ——
 * 展示认的是"这个槽里有字"，不认"这天涂过"。
 *
 * 文字照旧**逐字落库**（见 `DayEntryStore.setNote`），所以这里同样没有"保存"。
 */
@Composable
private fun NoteEditDialog(
    date: LocalDate,
    entry: DayEntry?,
    initialColorId: String,
    onNoteChange: (String, String) -> Unit,
    onMoveNote: (String, String) -> Unit,
    onExpandNote: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val notes = entry?.notes.orEmpty()

    // 这句话现在挂在哪个槽，跟着用户点的色点走。
    var slot by remember(initialColorId) { mutableStateOf(initialColorId) }

    // 「清除」是两段式的：第一下只把文字换成「确认清除」，第二下才真的清空。
    // 这是这个弹窗里唯一"删了就没了"的动作，不该一次误触就生效。
    var confirmClear by remember(initialColorId) { mutableStateOf(false) }

    // 文本另存一份草稿，而不是每次都去读 notes[slot]。
    // 原因出在换归属那一步：DayEntryStore.moveNote 会把两个槽的内容**互换**
    // （一个槽就是一句备注，不能出现两句并存），互换之后目标槽里装的正是手里这句 ——
    // 所以草稿原样留着即可。要是直接读 notes[slot]，换归属的一瞬间会闪出另一句话。
    // 同样用 TextFieldValue 而不是裸 String：长按进来是**程序聚焦**，
    // 裸 String 时 selection 初值是 0，光标会停在第一个字前面。
    val initialText = notes[initialColorId].orEmpty()
    var draft by remember(initialColorId) {
        mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length)))
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "改这条备注",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(Modifier.height(12.dp))

                // 输入框 + 右下角的全屏图标（图二 / 图三）：四行装不下时，在这里就能进全屏，
                // 不用先收回面板、再在那一行里找图标。
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp, max = 200.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    BasicTextField(
                        value = draft,
                        onValueChange = {
                            draft = it
                            onNoteChange(slot, it.text)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            // 右边**留出 34dp** 给全屏图标：同 NoteField，文字永不跑到图标底下。
                            .padding(start = 14.dp, end = 34.dp, top = 12.dp, bottom = 12.dp)
                            .focusRequester(focusRequester),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            Box {
                                if (draft.text.isEmpty()) {
                                    Text(
                                        text = "写点什么…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                            .copy(alpha = 0.55f),
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                    NoteExpandButton(
                        onClick = { onExpandNote(slot) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 4.dp, bottom = 4.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "挂在哪个颜色上",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(10.dp))

                // 候选 = **十二色全给** + 一个「不归属」。分两排摆（6 + 7），跟底部色盘的
                // 排法一致 —— 十三个挤一行既放不下、也不好看。
                //
                // 放开到全部十二色是有意的：备注挂在哪个颜色上，和"这天涂了什么色"是
                // 两件事（你 2026-10-17 认可了这条语义）。挂到一个没涂的颜色上**不会**
                // 让日历色条多出一段；那句话照样在月帖备注区里列着 ——
                // 列表认的是"这个槽里有字"，不认"这天涂过"。
                val candidates = Palette.colors.map { it.id } + NOTE_WITHOUT_COLOR

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    // 硬分两排：前六个一排、后七个一排。写成 `chunked(6)` 会得到
                    // 6 + 6 + 1 ——「不归属」自己占一排、右边拖出一条空白，看着像漏了一个
                    // （用户 2026-10-17 指出）。注释说"6 + 7"而代码在按 6 切，是同一个老毛病。
                    listOf(candidates.take(6), candidates.drop(6)).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            // **居中**，不是左对齐：6 个那排宽 236dp、7 个那排宽 276dp，
                            // 差的 40dp 正好是一个间距 —— 各自居中之后，下排天然错开半个
                            // 间距，每个圆落在上排两个圆的缝里，读起来是个梯形。
                            // 左对齐会变成上下两排整整齐齐对着，呆板（用户 2026-10-17 指出）。
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            row.forEach { id ->
                                NoteSlotDot(
                                    colorId = id,
                                    dotColor = recordColor(entry, id),
                                    // 只要当前挂在任何一个无归属槽上，「不归属」那个圆就是选中态
                                    selected = id == slot ||
                                        (id == NOTE_WITHOUT_COLOR && isColorlessSlot(slot)),
                                    onClick = {
                                        // 「不归属」点下去不是挪到那个固定的空串槽，而是挪到
                                        // **当下第一个还空着的无归属槽** —— 无归属槽不唯一，
                                        // 这样它才真的是一层"缓存"（见 `DayEntry.kt`）。
                                        val target = if (id == NOTE_WITHOUT_COLOR) {
                                            nextFreeColorlessSlot(notes - slot)
                                        } else {
                                            id
                                        }
                                        if (target != slot) {
                                            onMoveNote(slot, target)
                                            slot = target
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(
                        onClick = {
                            if (confirmClear) {
                                // 清空这个槽的备注。颜色归属不动 —— 删的是一句话，不是那次心情。
                                onNoteChange(slot, "")
                                onDismiss()
                            } else {
                                confirmClear = true
                            }
                        },
                    ) {
                        Text(
                            text = if (confirmClear) "确认清除" else "清除",
                            // error 色是 Material 语义里的"危险动作"。这里只给这一颗按钮用。
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    TextButton(onClick = onDismiss) { Text("完成") }
                }
            }
        }
    }

}

/**
 * 「改这一句」弹窗里的一个候选归属：实心色点，选中时外面套一圈墨色环。
 *
 * 触摸区 36dp 套 20dp 的点 —— 一天最多十三个候选挤在一行里，点本身必须小，
 * 但手指落点不能小（跟 [NoteButton] 那个 44dp 是同一个道理）。
 * 环用透明色占位，选不选中都不改变尺寸，点不会跳。
 */
@Composable
private fun NoteSlotDot(colorId: String, dotColor: Color?, selected: Boolean, onClick: () -> Unit) {
    val paletteColor = remember(colorId) { Palette.byId(colorId) }
    // 读屏名字要在组合上下文里先算好 —— semantics 的 lambda 不是 @Composable。
    val spokenName = paletteColor?.displayName() ?: "不归属任何颜色"

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .border(
                width = 2.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            // 色点读屏软件念不出来，得自己报个名字。
            .semantics { contentDescription = spokenName },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .then(
                    if (dotColor != null) {
                        Modifier.background(dotColor, CircleShape)
                    } else {
                        Modifier.border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        )
                    },
                ),
        )
    }
}
