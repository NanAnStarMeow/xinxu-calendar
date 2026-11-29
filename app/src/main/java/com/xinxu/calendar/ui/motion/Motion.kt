package com.xinxu.calendar.ui.motion

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset

/**
 * 全应用统一的动效规格。
 *
 * 这里只做一件事：把「手感」收敛成三个值。以前各处的 `tween(300)` / `tween(280)` /
 * 随手写的弹簧参数散在十几个文件里，同一个界面里两种节奏并存，看着就不像一套东西。
 *
 * 三档的来由（对照 HTML 预览里的 CSS 曲线）：
 *
 * | 用途 | HTML | 这里 |
 * |---|---|---|
 * | 尺寸 / 位置 / 圆角 | `cubic-bezier(.34,1.46,.5,1)`（带一点过冲） | [spatial] `spring(0.5, 400)` |
 * | 面板进出、大面积伸缩 | 同上，但更慢更稳 | [spatialSoft] `spring(0.65, 300)` |
 * | 颜色 / 透明度 | `.28s cubic-bezier(.2,0,0,1)` | [effects] `tween(280)` |
 *
 * **原则没变**：动效只交代「什么东西从哪儿来、去了哪儿」，不用来表演。
 * 这是一本每天都要开一次的日历，任何多余的动作在第 100 次使用时都会变成噪音。
 *
 * 调手感的顺序：先 `dampingRatio`，再 `stiffness`，最后才动时长 —— 时长是这三者里
 * 最容易被误当成「快慢旋钮」的那个。
 */
object XinxuMotion {

    /** 主弹簧：尺寸、位置、圆角、缩放。`0.5` 的阻尼会留一点回弹，正是 expressive 的调性。 */
    fun <T> spatial(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.5f, stiffness = 400f)

    /** 柔弹簧：面板、整块区域的进出。比 [spatial] 稳，不希望在整屏滑动时看到过冲。 */
    fun <T> spatialSoft(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.65f, stiffness = 300f)

    /** 颜色与透明度：短促、无回弹。 */
    fun <T> effects(): FiniteAnimationSpec<T> =
        tween(durationMillis = 280, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))

    /** 整页横向推入/退出：标准减速曲线，利落无回弹。 */
    fun pageSlide(): FiniteAnimationSpec<IntOffset> =
        tween(durationMillis = 260, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))

    /**
     * 整页由下至上升起 / 落回：标准减速曲线，利落无回弹。
     *
     * 统计页、年视图这类整屏覆盖层用它，而不是 [spatialSoft] —— 整屏位移的过冲
     * 会被成倍放大，看起来像整页在"弹"一下；这里只要"升上来"这一件事。
     */
    fun pageRise(): FiniteAnimationSpec<IntOffset> =
        tween(durationMillis = 300, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
}

/**
 * 整页从右向左滑入、返回时向右滑出的二级页面容器。
 *
 * 使用 [MutableTransitionState] 托管退场生命周期：关闭时先把目标态置为 false，
 * 等滑出动画完全播完再卸载内容，避免硬切闪烁，也不带弹簧过冲。
 *
 * 2026-11-29 按用户要求去掉压暗层：设置页、主题色、色盘这些二级页面滑入时，
 * 下层保持原亮度，只靠位移交代层级。
 */
@Composable
fun HorizontalSlidePage(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = visible
    if (!transitionState.currentState && !transitionState.targetState) return

    BackHandler(enabled = visible) { onDismiss() }

    // 外层只负责在滑入/滑出过程中拦住触摸，避免点穿到下层页面；不铺任何压暗底色。
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        AnimatedVisibility(
            visibleState = transitionState,
            enter = slideInHorizontally(animationSpec = XinxuMotion.pageSlide()) { it },
            exit = slideOutHorizontally(animationSpec = XinxuMotion.pageSlide()) { it },
            modifier = Modifier.fillMaxSize(),
        ) {
            content()
        }
    }
}
