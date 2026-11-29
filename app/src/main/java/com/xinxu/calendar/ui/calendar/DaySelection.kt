package com.xinxu.calendar.ui.calendar

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 「选中的那一天长什么样」的**唯一**定义处。
 *
 * ## 2026-10-29：收敛成一种，不能再配
 *
 * 之前这里是 7 种形状 × 6 种填充的试验台，后来收敛到「圆角方块 / 光晕」两种，
 * 现在连光晕也删了 —— 用户用下来觉得它"和软件相性不太合"。
 *
 * 于是 `SelectionStyle`、`SelectionFill`、`SelectionStyleStore` 整套都删掉了：
 * 只剩一个样式时，再保留"可配置"的结构只会让每个消费点都多背一层间接。
 * 选中态现在是一条写死的视觉规则，改它就改这一个文件。
 *
 * ## 2026-11-26：并入主题色，并且开始有动效
 *
 * 选中态从「`primary` 深底 + 无过渡」改成「`primaryContainer` 浅底 + 2dp `primary` 描边 + 缩放」，
 * 颜色与形状都交给 `DayCellContent` 里的 `animate*AsState` 过渡（规格见 `XinxuMotion`）。
 * 这样一来 `primary` 就不必再压成近墨色躲着十二色 —— 它可以是一件正常的主色。
 *
 * ## 2026-11-26 第二版：今天与选中**互换外衣**（真机反馈）
 *
 * 上一版把「浅底 + 粗描边」给了选中、把「一圈细描边」给了今天，用下来是反的：
 * 选中是**临时的手柄**（点一下就走），今天才是**一直待在那儿的锚点**。
 * 于是对调：
 * - 今天 → `primaryContainer` 浅底 + 2dp `primary` 描边 + 圆角略放大 + 一点点缩放；
 * - 选中（且不是今天）→ 只有一圈 1.6dp `primary` 细描边，**不加底色**；
 * - 同一格既是今天又是选中时，实心那套胜出，不叠加第二圈线。
 *
 * 这里只留下**静态的规格值**，动效在两个圆角之间插值，所以形状不再是一个常量。
 */

/** 格子静止时的圆角。 */
val CELL_RADIUS_IDLE: Dp = 18.dp

/** 「实心高亮」（今天）时的圆角。比静止大 2dp，是「被按下去、边缘舒展开」的那一点点差别。 */
val CELL_RADIUS_FILLED: Dp = 20.dp

/** 实心高亮的形状（静态版）。给不参与过渡的地方用（如按压高亮层）。 */
val FILLED_SHAPE: Shape = RoundedCornerShape(CELL_RADIUS_FILLED)

/** 今天那圈**粗**描边的宽度。2dp，**贴内缘画**，不占布局 —— 否则色条位置会跟着挪 1~2dp。 */
val FILLED_BORDER_WIDTH: Dp = 2.dp

/** 选中（但今天不是它）那一圈**细**描边的宽度。 */
val SELECT_BORDER_WIDTH: Dp = 1.6.dp

/**
 * 实心高亮的底色：主题色的浅容器。
 *
 * 浅色容器底上，格子里的色条比在深色底上更清楚 —— 这也是改版把深底换掉的一个实际理由。
 */
@Composable
fun filledBackground(): Color = MaterialTheme.colorScheme.primaryContainer

/** 实心高亮格里日期数字的颜色。 */
@Composable
fun filledContentColor(): Color = MaterialTheme.colorScheme.onPrimaryContainer

/** 今天那圈粗描边、选中那圈细描边的颜色。 */
@Composable
fun markBorderColor(): Color = MaterialTheme.colorScheme.primary

/** 今天或选中时日期数字是否加粗。 */
const val BOLD_NUMBER_WHEN_MARKED: Boolean = true
