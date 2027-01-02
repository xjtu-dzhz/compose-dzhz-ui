package io.github.dzhz.ui.nav

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import io.github.dzhz.ui.motion.SystemMotion
import io.github.dzhz.ui.motion.smooth
import io.github.dzhz.ui.motion.smoother
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.tanh

/**
 * 卡片 ↔ 整页的内容交接：全部按「窗口长到了几成」排，不按时间。
 * 窗口怎么动见 [CardMotion]。
 */
object CardZoom {
    // 先让封面和头图的画面完全重合，再淡出封面，避免地名、图案在两处同时可见。
    private const val HEADER_JOIN = 0.36f
    internal fun headerProgress(grown: Float): Float = smooth(grown / HEADER_JOIN)
    internal fun headerAlpha(grown: Float): Float = 1f - smoother((grown - HEADER_JOIN) / 0.22f)

    internal fun pageScale(window: Rect, full: Size): Float =
        maxOf(window.width.coerceAtLeast(1f) / full.width, window.height.coerceAtLeast(1f) / full.height).coerceIn(0.05f, 1.06f)

    // 卡面始终铺满窗口、跟着窗口一起长大或缩回，和下面的页面交叉淡化。
    // 打开：长到一成就开始露页面，六成时卡面已退完。返回：缩到四成以下卡面才浮出来，到原位时已全是卡片。

    /** 卡面垫的页面底色铺了几成：贴近卡片时没有，只有卡面自己的玻璃，和原处那张对得上。 */
    fun fillAlpha(grown: Float, popping: Boolean = false): Float =
        if (popping) smooth(grown / 0.01f) else smooth(grown / 0.05f)

    /** 返回时窗口缩到这么小，页面这一层就完全看不见了。 */
    const val PAGE_GONE = 0.01f

    /** 页面这一层的透明度：底色铺满之后才垫到下面，之前不能从透明的卡面里透出来。 */
    fun pageAlpha(grown: Float, popping: Boolean = false): Float =
        if (popping) smooth((grown - PAGE_GONE) / 0.03f) else smooth((grown - 0.05f) / 0.04f)

    /** 卡面（连同它的底色）盖在页面上的透明度。 */
    fun veilAlpha(grown: Float, popping: Boolean = false): Float =
        if (popping) 1f - smoother((grown - 0.04f) / 0.34f) else 1f - smoother((grown - 0.1f) / 0.5f)

    /** 录下的画面还剩几成，化开时越来越糊。底板另外画，不跟着它淡。 */
    internal fun pictureAlpha(grown: Float): Float = 1f - smooth((grown - 0.02f) / 0.26f)

    /**
     * 录下的画面在窗口里放大多少（横、竖）：宽度跟着窗口、最多放大到 [PICTURE_MOST]，高度和宽度同一个比例，
     * 只在刚起步、落地回弹时跟着窗口压扁或撑开一点点。窗口长得再高，字也不会被拉长。
     */
    internal fun pictureScale(window: Size, own: Size): Pair<Float, Float> {
        val wide = (window.width / own.width.coerceAtLeast(1f)).coerceAtMost(PICTURE_MOST)
        val tall = window.height / (own.height.coerceAtLeast(1f) * wide).coerceAtLeast(0.01f)
        return wide to wide * tall.coerceIn(0.8f, PICTURE_STRETCH)
    }

    private const val PICTURE_MOST = 1.2f
    private const val PICTURE_STRETCH = 1.04f

    /** 卡面内容只轻微放大，其余尺寸交给容器铺开。小卡也不会把文字放大到数倍。 */
    internal fun faceScale(fit: Float): Float =
        if (fit <= 1f) fit else 1f + FACE_GROWTH * tanh((fit - 1f) / FACE_GROWTH)

    private const val FACE_GROWTH = 1.18f - 1f

    /** 按下的压暗还剩几成：打开的头一小段里退掉。 */
    fun pressLeft(grown: Float, popping: Boolean = false): Float =
        if (popping) 0f else 1f - smooth(grown / 0.08f)

}

/**
 * 窗口的运动，卡片和圆钮都用它：中心 X、中心 Y、宽、高各是一根真弹簧（照 MIUI 桌面 / AOSP Launcher3 的 RectFSpringAnim），
 * 按帧步进，带速度。
 *
 * - 目标每帧现给：返回时追的是原卡片此刻的真实位置，页面滚走了它整块跟着走；
 * - 中途换向（打开到一半就返回）从当前位置、带着当前速度折回去，不跳；
 * - 卡住的帧只按一小步算，画面恢复后接着演，不会一下跳到后面去。
 *
 * 打开时位置比大小快：先被抛向屏幕中央，再在路上铺开。返回时边收小边落位，
 * 落地略过冲再回正。横向走得远时途中往上抬一点，轨迹是一道弧。
 */
class CardMotion(start: Rect) {
    private var cx = start.center.x
    private var cy = start.center.y
    private var w = start.width
    private var h = start.height
    private var vx = 0f
    private var vy = 0f
    private var vw = 0f
    private var vh = 0f

    private var mode = Mode.Open
    private var target = start
    private var launchTime = 0f
    private var lastNanos = Long.MIN_VALUE
    private var firstFrameSeedNanos = Long.MIN_VALUE
    private var slowFrame = false

    /** 仅在首步尚未锁存时注入同域 withFrameNanos 时间戳，避免打开首帧空等一帧。 */
    internal fun seedFirstFrame(lastFrameNanos: Long) {
        if (lastFrameNanos > 0L) firstFrameSeedNanos = lastFrameNanos
    }

    // 这一程出发时离目标多远（带方向）：算弧线抬多高、哪一侧算冲过头
    private var spanX = 0f
    private var spanY = 0f
    private var lift = 0f
    private var sideW = 0f
    private var sideH = 0f
    private var spanW = 0f

    // 只在进入收尾区间时保存一次起点和四边切线，反向时用当前的中心与宽高速度继续积分。
    private var landingStart: Rect? = null
    private var landingDuration = 0f
    private var landingTime = 0f
    private var leftSlope = 0f
    private var topSlope = 0f
    private var rightSlope = 0f
    private var bottomSlope = 0f

    enum class Mode { Open, Pop, Held }

    /** 页面、卡面和后退深度共用一份帧几何。弹簧只在 [advance] 里变化，由调用方通知重绘。 */
    private var frameRect = start
    val rect: Rect get() = frameRect

    private val projectedRect: Rect
        get() {
            var x = cx
            var y = cy
            var width = w
            var height = h
            if (mode == Mode.Pop) {
                // 冲过头的那一段按卡片自己的大小封顶：行程再长，回弹的量也只和卡片有关
                val drift = minOf(target.width, target.height) * POP_DRIFT
                x = target.center.x + capped(cx - target.center.x, -sign(spanX), drift)
                y = target.center.y + capped(cy - target.center.y, -sign(spanY), drift)
                width = target.width + capped(w - target.width, -sideW, target.width * POP_SQUASH)
                height = target.height + capped(h - target.height, -sideH, target.height * POP_SQUASH)
            }
            // 纵向走到半程时抬得最高，两端落回直线
            if (lift > 0f) {
                val along = (1f - (cy - target.center.y) / spanY).coerceIn(0f, 1f)
                y -= lift * 4f * along * (1f - along)
            }
            return Rect(x - width / 2f, y - height / 2f, x + width / 2f, y + height / 2f)
        }

    /** 通栏卡片的宽度可能提前到位。展开、手势接管和返回都取宽高的较大进度，同一矩形换向时进度不跳。 */
    fun grown(anchor: Size, full: Size): Float {
        val now = rect
        return maxOf(part(now.width, anchor.width, full.width), part(now.height, anchor.height, full.height))
    }

    private fun part(size: Float, from: Float, to: Float): Float =
        if (to - from <= 1f) 0f else ((size - from) / (to - from)).coerceIn(0f, 1f)

    /** 已经停在目标上了。 */
    val settled: Boolean
        get() {
            if (landingStart != null) return landingTime >= landingDuration
            return abs(cx - target.center.x) < 0.5f && abs(cy - target.center.y) < 0.5f &&
                abs(w - target.width) < 0.5f && abs(h - target.height) < 0.5f &&
                abs(vx) + abs(vy) + abs(vw) + abs(vh) < 20f
        }

    /**
     * 走到 [nowNanos]。[to] 是此刻的目标，[next] 是这一帧的走法；走法一换（打开改返回、松手）就重新记这一程的起点，
     * 位置和速度原样接着用。
     */
    fun advance(nowNanos: Long, to: Rect, next: Mode) = advance(nowNanos, to, next, SystemMotion.scale)

    internal fun advance(nowNanos: Long, to: Rect, next: Mode, scale: Float, alignPage: Boolean = false) {
        if (!alignPage || next == Mode.Pop || target != to || scale <= 0f) landingStart = null
        if (next == Mode.Open && mode == Mode.Open && to != target) {
            // 分屏等场景里目标会移动到当前位置的另一侧，按新方向判断过冲。
            sideW = sign(w - to.width)
            sideH = sign(h - to.height)
        }
        if (scale <= 0f) {
            // 即使是首帧或中途反向，也不用积分几百个子步去近似停稳。
            cx = to.center.x
            cy = to.center.y
            w = to.width
            h = to.height
            vx = 0f
            vy = 0f
            vw = 0f
            vh = 0f
            lift = 0f
            target = to
            frameRect = to
            mode = next
            lastNanos = Long.MIN_VALUE
            launchTime = 0f
            return
        }
        if (lastNanos == Long.MIN_VALUE || next != mode) {
            val first = lastNanos == Long.MIN_VALUE
            if (!first && lift > 0f) {
                // 换向时把弧线的位移和切线速度都并回弹簧。已经在空中的卡片不再起第二道弧，
                // 否则横向很远、纵向很近时，新弧线会把很小的纵向位移放大成跳变。
                vy = projectedVelocityY(target)
                cy = frameRect.center.y
            }
            val startArc = first || mode == Mode.Held && next == Mode.Pop
            slowFrame = false
            mode = next
            spanX = cx - to.center.x
            spanY = cy - to.center.y
            lift = if (startArc && abs(spanY) > 1f) abs(spanX) * ARC else 0f
            sideW = sign(w - to.width)
            sideH = sign(h - to.height)
            spanW = w - to.width
            // 仅静止出发时缓起。手势接管或反向都沿用当前速度，不重新蓄力。
            if (!first && launchTime < LAUNCH_SECONDS) {
                // 从缓起时钟切回正常时钟，保持屏幕坐标下的瞬时速度。
                val rate = launchRate(launchTime)
                vx *= rate
                vy *= rate
                vw *= rate
                vh *= rate
            }
            if (!first || next == Mode.Held) launchTime = LAUNCH_SECONDS
            if (first) {
                val seed = firstFrameSeedNanos
                firstFrameSeedNanos = Long.MIN_VALUE
                val delta = if (next != Mode.Held && seed != Long.MIN_VALUE) nowNanos - seed else 0L
                lastNanos = if (delta in 1L..SEED_MAX_STALE_NANOS) {
                    nowNanos - delta.coerceAtMost(MAX_FIRST_SEED_NANOS)
                } else {
                    nowNanos
                }
            }
        }
        // 返回途中原卡片挪了（页面在滚）：已经收回几成，就跟着挪几成。快落地时整块跟着走，
        // 弹簧只管剩下那点距离，不是等目标跑了再慢半拍去追
        if (mode == Mode.Pop && abs(spanW) > 1f) {
            val follow = 1f - ((w - to.width) / spanW).coerceIn(0f, 1f)
            cx += (to.center.x - target.center.x) * follow
            cy += (to.center.y - target.center.y) * follow
            // 底页也在恢复原大。同步跟随小幅尺寸变化，避免通栏卡缩窄后又追着底页长一截。
            if (abs(to.width - target.width) <= target.width * FOLLOW_RESIZE &&
                abs(to.height - target.height) <= target.height * FOLLOW_RESIZE
            ) {
                w += (to.width - target.width) * follow
                h += (to.height - target.height) * follow
            }
        }
        target = to
        // 单次卡顿仍只走一小步。连续慢帧则按实际节奏推进，避免导航已结束、弹簧还停在半途。
        val elapsed = (nowNanos - lastNanos) / 1e9f
        val slow = mode != Mode.Held && elapsed > MAX_FRAME_SECONDS
        val limit = if (slow && slowFrame) SLOW_FRAME_SECONDS else MAX_FRAME_SECONDS
        slowFrame = slow
        var left = SystemMotion.scaled(elapsed.coerceIn(0f, limit), scale)
        lastNanos = nowNanos
        val spec = when (mode) {
            Mode.Open -> OPEN
            Mode.Pop -> POP
            Mode.Held -> HELD
        }
        while (left > 0f) {
            val step = minOf(left, STEP_SECONDS)
            left -= step
            // 用子步的中点给动画时钟平滑提速，避免按屏幕尺寸给小卡片一个很大的初速。
            val dt = if (launchTime < LAUNCH_SECONDS) {
                val rate = launchRate(launchTime + step / 2f)
                launchTime += step
                step * rate
            } else step
            // 按积分子步接手，避免低刷新率的一整帧跨过收尾区间。
            if (alignPage && mode != Mode.Pop && launchTime >= LAUNCH_SECONDS &&
                (landingStart != null || abs(w - to.width) <= to.width * 0.02f && abs(h - to.height) <= to.height * 0.02f)
            ) {
                landOnPage(to, dt + left)
                return
            }
            vx += (-spec.x * spec.x * (cx - to.center.x) - 2f * spec.dx * spec.x * vx) * dt
            vy += (-spec.y * spec.y * (cy - to.center.y) - 2f * spec.dy * spec.y * vy) * dt
            vw += (-spec.w * spec.w * (w - to.width) - 2f * spec.ds * spec.w * vw) * dt
            vh += (-spec.h * spec.h * (h - to.height) - 2f * spec.ds * spec.h * vh) * dt
            cx += vx * dt
            cy += vy * dt
            w += vw * dt
            h += vh * dt
        }
        // 打开不过冲：到了就停住，不让窗口比屏幕还大
        if (mode == Mode.Open) {
            if ((w - to.width) * sideW < 0f) { w = to.width; vw = 0f }
            if ((h - to.height) * sideH < 0f) { h = to.height; vh = 0f }
        }
        frameRect = projectedRect
    }

    private fun projectedVelocityY(to: Rect): Float {
        if (lift == 0f) return vy
        val along = 1f - (cy - to.center.y) / spanY
        return if (along in 0f..1f) vy + 4f * lift * (1f - 2f * along) * vy / spanY else vy
    }

    // 四边共用一段三次 Hermite 插值，末切线为零，停在目标的同一帧交还触摸。
    private fun landOnPage(to: Rect, dt: Float) {
        val from = landingStart ?: beginLanding(to)
        if (landingTime >= landingDuration) return
        landingTime = minOf(landingTime + dt, landingDuration)
        val t = landingTime / landingDuration
        val u = 1f - t
        fun edge(start: Float, end: Float, slope: Float): Float =
            end + u * u * ((1f + 2f * t) * (start - end) + t * landingDuration * slope)
        fun speed(gap: Float, slope: Float): Float =
            u * ((1f - 3f * t) * slope - 6f * t * gap / landingDuration)
        frameRect = Rect(
            edge(from.left, to.left, leftSlope),
            edge(from.top, to.top, topSlope),
            edge(from.right, to.right, rightSlope),
            edge(from.bottom, to.bottom, bottomSlope),
        )
        val left = speed(from.left - to.left, leftSlope)
        val top = speed(from.top - to.top, topSlope)
        val right = speed(from.right - to.right, rightSlope)
        val bottom = speed(from.bottom - to.bottom, bottomSlope)
        cx = frameRect.center.x
        cy = frameRect.center.y
        w = frameRect.width
        h = frameRect.height
        vx = (left + right) / 2f
        vy = (top + bottom) / 2f
        vw = right - left
        vh = bottom - top
    }

    private fun beginLanding(to: Rect): Rect {
        val from = projectedRect
        val vertical = projectedVelocityY(to)
        landingDuration = 0.08f
        landingTime = 0f
        // 起始斜率不超过平均斜率的三倍，途中不会越过目标或倒走。
        fun slope(gap: Float, velocity: Float): Float {
            if (velocity * gap >= 0f) return 0f
            landingDuration = minOf(landingDuration, -3f * gap / velocity)
            return velocity
        }
        leftSlope = slope(from.left - to.left, vx - vw / 2f)
        topSlope = slope(from.top - to.top, vertical - vh / 2f)
        rightSlope = slope(from.right - to.right, vx + vw / 2f)
        bottomSlope = slope(from.bottom - to.bottom, vertical + vh / 2f)
        lift = 0f
        landingStart = from
        return from
    }

    private fun launchRate(time: Float) = 0.46f + 0.54f * smooth(time / LAUNCH_SECONDS)

    /** 往 [side] 那一侧偏出去的量按 [cap] 软封顶（越过越难再过），另一侧原样。 */
    private fun capped(offset: Float, side: Float, cap: Float): Float {
        val over = offset * side
        return if (over <= 0f || cap <= 0f) offset else side * cap * tanh(over / cap)
    }

    /** 各属性弹簧的角频率（弧度 / 秒）与阻尼比。 */
    private class Spec(val x: Float, val y: Float, val w: Float, val h: Float, val dx: Float, val dy: Float, val ds: Float)

    companion object {
        // 打开时位置先行，尺寸接近临界阻尼。
        private val OPEN = Spec(x = 45f, y = 44f, w = 22f, h = 22f, dx = 1f, dy = 1f, ds = 0.87f)

        // 返回：尺寸与位置同步收拢，纵向比横向稍松
        private val POP = Spec(x = 24f, y = 23f, w = 23f, h = 23f, dx = 0.95f, dy = 0.90f, ds = 0.87f)

        // 手指按着：紧跟
        private val HELD = Spec(x = 45f, y = 45f, w = 45f, h = 45f, dx = 1f, dy = 1f, ds = 1f)

        private const val FOLLOW_RESIZE = 0.05f
        private const val LAUNCH_SECONDS = 0.220f

        /** 横向走多远，途中就往上抬起它的这么多。 */
        private const val ARC = 0.16f

        /** 落地时最多缩到原件的 96%，位置最多冲过原位「短边的 6%」。 */
        const val POP_SQUASH = 0.04f
        const val POP_DRIFT = 0.06f

        private const val STEP_SECONDS = 0.004f
        private const val MAX_FRAME_SECONDS = 0.034f
        private const val SEED_MAX_STALE_NANOS = 50_000_000L
        private const val MAX_FIRST_SEED_NANOS = 17_000_000L
        // 持续低帧率时仍限制每次积分的工作量，不追补应用挂起期间的全部时间。
        private const val SLOW_FRAME_SECONDS = 0.120f
    }
}
