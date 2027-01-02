package io.github.dzhz.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.motion.springOver

/**
 * 组件之间、以及组件与组边界之间的标准缝隙。
 *
 * 这个缝隙是**渲染时**保证的：每个块都在自己的格矩形里四面各内缩一半，
 * 所以两块在格坐标上紧挨着，画出来也一定隔着一条 [BoardTileGap]，
 * 不会出现「拖到一起挤成一条线」。
 */
internal val BoardTileGap = 8.dp

/** 只跳过已经停在目标值的动画。回弹途中经过目标、或者刚取消旧目标时仍要接管。 */
internal fun <T, V : AnimationVector> Animatable<T, V>.settledAt(target: T): Boolean =
    !isRunning && value == target && targetValue == target

internal suspend fun <T, V : AnimationVector> Animatable<T, V>.animateIfNeeded(target: T, spec: AnimationSpec<T>) {
    if (!settledAt(target)) animateTo(target, spec)
}

/** 卡片入场、松开回弹的时长。 */
internal const val BOARD_TILE_MOTION_MS = 400

/** 起步快、收尾很长的减速曲线。 */
internal val BoardTileMotion = tween<Float>(BOARD_TILE_MOTION_MS, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))

/** 五次减速：同 Launcher3 Interpolators.DECELERATE_QUINT（落点指示的淡入淡出）。 */
internal val DecelerateQuint = Easing { val r = 1f - it; 1f - r * r * r * r * r }

/*
 * 编辑态的动效一律走弹簧（阻尼比 + 响应秒数，见 [springOver]）：
 * 目标中途变了带着当前速度接着走；阻尼比略小于 1，收尾有一点过冲再落稳，不是匀速推到位。
 */

/** 其它卡片让位、落点占位跟位、组高伸缩（单位：格）。 */
internal val ReorderMotion = springOver(damping = 0.86f, seconds = 0.55f, visibilityThreshold = 0.002f)

/**
 * 别的卡片给被拖的那张让位（单位：格，x / y 一根弹簧一起走）。
 * 比落点占位（[ReorderMotion]，0.55）还快一档、几乎不过冲：让位要先于落点到位，手指停下时周围已经让开。
 */
internal val AvoidMotion = springOver(damping = 0.9f, seconds = 0.42f, visibilityThreshold = Offset(0.002f, 0.002f))

/**
 * 被拖的卡片挨近时，旁边的卡片先被「推」开一点（见 [TileNudge]）：这是真正换位之前的预兆，也是换位之后的余波。
 * 越近越推不动，最多推开 [AVOID_PUSH_CELLS] 格；[AVOID_PUSH_RESIST] 越大，阻力来得越早。
 */
internal const val AVOID_PUSH_CELLS = 0.13f
internal const val AVOID_PUSH_REACH = 1.2f
internal const val AVOID_PUSH_RESIST = 1.6f

/** 手指带动周围：旁边的卡片顺着拖动的方向被带走这么久的路程（秒），最多 [AVOID_WAKE_MAX] 格。划得快带得多，停下就回来。 */
internal const val AVOID_WAKE_SECONDS = 0.018f
internal const val AVOID_WAKE_MAX = 0.07f

/** 被推到最远时卡片自己再缩这么多：让开的同时往后退一点。 */
internal const val AVOID_PUSH_SHRINK = 0.03f

/**
 * 卡片移动时身子往后仰的角度：每格每秒的速度折多少度，封顶 [AVOID_LEAN_MAX]；[AVOID_SQUEEZE_PER_SPEED] 同理折成收缩。
 * 让位弹簧快，峰值速度高，系数取得小，不会每次都顶到封顶。
 */
internal const val AVOID_LEAN_PER_SPEED = 0.45f
internal const val AVOID_LEAN_MAX = 3f
internal const val AVOID_SQUEEZE_PER_SPEED = 0.006f

/**
 * 让位的错峰：离空位每远一格晚这么多毫秒起步（封顶 [AVOID_STAGGER_MAX_MS]），从空位旁边一圈圈荡开。
 * 只看得出先后，不显得在等。
 * 只在卡片从静止起步时错峰；已经在让位途中的卡直接改道（见 [rememberTileSlide]）。
 */
internal const val AVOID_STAGGER_MS = 18f
internal const val AVOID_STAGGER_MAX_MS = 90L

/** 进出编辑态的整体过渡（0..1）；起步有初速度（见 [EDIT_KICK]），捏合松手时接手指的速度。 */
internal val BoardEditMotion = springOver(damping = 0.88f, seconds = 0.45f, visibilityThreshold = 0.001f)

/**
 * 从静止切换编辑态时给弹簧的初速度（进度 / 秒）。弹簧从零速起步要先加速，头几帧几乎不动，
 * 看着像「愣了一下」；带着初速度出发，第一帧就在走，后面再减速落稳。
 */
internal const val EDIT_KICK = 4.5f

/** 组排序：其它组让位（px），软一点、到位前过冲一下；挨近被推开的那一下阻尼更小。 */
internal val GroupAvoidMotion = springOver(damping = 0.72f, seconds = 0.5f, visibilityThreshold = 0.5f)
internal val GroupNudgeMotion = springOver(damping = 0.5f, seconds = 0.42f, visibilityThreshold = 0.001f)

/** 组排序：被拿起的组放大多少；其余的组退后时缩多少、淡多少；挨近时最多被推开多远。 */
internal const val GROUP_LIFT_SCALE = 0.035f
internal const val GROUP_RECEDE_SCALE = 0.04f
internal const val GROUP_RECEDE_FADE = 0.45f
internal val GROUP_PUSH = 14.dp

/** 松手落位的弹簧：落下的卡片、旁边让开过的卡片都用它，一起动身、一起到位。 */
internal const val DROP_DAMPING = 0.8f
internal const val DROP_RESPONSE = 0.36f

/** 松手落位（px）。 */
internal val BoardDropMotion = springOver(damping = DROP_DAMPING, seconds = DROP_RESPONSE, visibilityThreshold = 0.5f)

/** 拿起：快一点、弹一下。 */
internal val BoardGrabMotion = springOver(damping = 0.7f, seconds = 0.3f, visibilityThreshold = 0.001f)

/**
 * 把整体编辑进度里的一段 [from, to] 拉成 0..1。角标、把手、组头按钮、每张卡片各取一段：
 * 它们先后错开，却都挂在同一个进度上——不各自计时，所以捏合时跟手、松手后没有空等的间隙。
 */
internal fun stage(progress: Float, from: Float, to: Float): Float =
    ((progress - from) / (to - from)).coerceIn(0f, 1f)

/** 回弹缓出：先冲过头约 6% 再落回 1。小记号到位时用它，带一点「弹到位」的劲。 */
internal fun backOut(t: Float): Float {
    val u = t - 1f
    return 1f + 2.2f * u * u * u + 1.2f * u * u
}

/** 手指停稳这么久，占着位置的卡片才让开（Launcher3 文件夹内是 250ms，这里更短，跟手优先）。目标格本来空着不用等。 */
internal const val REORDER_HOVER_MS = 70L

/** 落点指示淡入淡出：同 Launcher3 config_dragOutlineFadeTime + DECELERATE_QUINT。 */
internal val DropSlotFade = tween<Float>(500, easing = DecelerateQuint)

/**
 * 按下后尽早给出小幅反馈，长按才沉到底。开始滚动时由 instantPress 释放。
 * 内缩和压暗是同一个进度的两种表现；松手时走到哪，打开的转场就从哪接手。
 */
internal val TilePressIn = tween<Float>(160, easing = CubicBezierEasing(0.25f, 0.2f, 0.4f, 1f))

/** 按到底时缩多少、暗多少。 */
internal const val TILE_PRESS_SHRINK = 0.035f

/**
 * 果冻：松手走欠阻尼弹簧，按压深度冲过 0 再来回晃几下；按下时竖向压得比横向多，
 * 回弹冲过头时反过来竖向拉长，读起来是 Q 弹而不是均匀缩放。只在绘制阶段读，不重组不重排。
 */
internal val TileJellyOut = springOver(damping = 0.42f, seconds = 0.42f, visibilityThreshold = 0.001f)
internal const val TILE_JELLY_SQUASH = 0.35f

/** 卡面明细行默认不可点（拖拽幽灵、转场里画的那张）。 */
internal val NeverInteractive: () -> Boolean = { false }

/** 编辑态每张卡片自己再收一点，让出一圈空隙给角标与把手。 */
internal const val EDIT_TILE_SCALE = 0.96f

/**
 * 编辑态整块卡片区收拢到的比例：所有卡片当一个整体往屏幕中部缩，而不是各缩各的。
 * 卡片本来就大，缩多了显得空，收得浅一些。
 */
internal const val EDIT_BOARD_SCALE = 0.92f

/**
 * 右下角缩放把手的热区边长，从格子边界（含格间距）往里量。格间距那一截占掉了一部分，
 * 30dp 时卡面上实际只剩二十来 dp，很难按准；44dp 是常规触控尺寸，卡面中部仍归移动。
 */
internal val RESIZE_HANDLE_TOUCH = 44.dp

/**
 * 缩放把手的图示：一段弧**骑在卡片圆角的轮廓线上**
 * （与圆角同心同半径），两头圆帽；颜色用这张卡自己的字色（和卡面上的图标、小标题同一个色），
 * 像是卡片边缘加粗了一小段，而不是另贴上去的白色零件。方角卡片至少留 [RESIZE_GRIP_MIN_ARC] 的弧。
 */
internal val RESIZE_GRIP_MIN_ARC = 12.dp

/** 括线本身的粗细；抓着改大小时加粗到 [RESIZE_GRIP_HELD_STROKE]。 */
internal val RESIZE_GRIP_STROKE = 2.5.dp
internal val RESIZE_GRIP_HELD_STROKE = 4.dp

/** 把手那段弧张开的角度（居中在圆角 45° 处）；抓着改大小时张开到 [RESIZE_GRIP_HELD_SWEEP]。 */
internal const val RESIZE_GRIP_SWEEP = 48f
internal const val RESIZE_GRIP_HELD_SWEEP = 76f

/** 左上角移除按钮的热区边长：视觉只有 18dp，热区放大到 32dp，点偏一点也点得到。 */
internal val REMOVE_TOUCH = 32.dp

/** 移除角标里那个叉：半臂长与线宽（对齐 Material Close 在 11dp 里的比例）。 */
internal val REMOVE_CROSS_ARM = 3.5.dp
internal val REMOVE_CROSS_STROKE = 1.5.dp
internal val REMOVE_SIZE = 20.dp
internal val REMOVE_HALO = 5.dp

/** 组标题行本身的高度：固定值，组的高度因此是数据的纯函数（组排序的让位几何靠它）。 */
internal val GROUP_HEADER_ROW = 34.dp

/** 组标题行 + 它与网格之间的间距：主页算几何表用的「标题区总高」。 */
internal val GROUP_HEADER_HEIGHT = 42.dp

/** 前几组参与入场；再往下的组首屏看不到，直接就位。 */
internal const val GROUP_ENTER_MAX = 4

/** 第 [index] 组整组顺延的入场延迟：上一组第一排起跳后再接下一组，整页从上到下连成一串。 */
internal fun groupEnterDelay(index: Int): Long = index.coerceIn(0, GROUP_ENTER_MAX) * 60L
