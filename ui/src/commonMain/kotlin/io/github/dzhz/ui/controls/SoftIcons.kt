package io.github.dzhz.ui.controls

import io.github.dzhz.ui.theme.DzhzTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 库里自己画的图标：同一种粗细、圆头圆角。平时用 [outline] 的线条；放进 [IconTile] 用 [duo]，里面多填一层淡的同色；
 * 能开关的（收藏、点赞）用 [FillIcon]，选中了才填满。
 *
 * 应用自己的图标也照这个格式画：24 见方的画布，[body] 是闭合的身子，[line] 是身子外面的线，写 SVG 的路径。
 */
@Immutable
class SoftIcon(private val name: String, internal val body: String, private val line: String, private val autoMirror: Boolean = false) {
    val outline: ImageVector by lazy { draw(0f) }
    val duo: ImageVector by lazy { draw(0.24f) }
    val solid: ImageVector by lazy { draw(1f, lines = false) }

    private fun draw(filled: Float, lines: Boolean = true) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = autoMirror).apply {
        if (body.isNotEmpty()) addPath(
            addPathNodes(body), fill = if (filled > 0f) Ink else null, fillAlpha = filled,
            stroke = Ink, strokeLineWidth = WIDTH, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
        if (lines && line.isNotEmpty()) addPath(addPathNodes(line), stroke = Ink, strokeLineWidth = WIDTH, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    }.build()

    private companion object {
        val Ink = SolidColor(Color.Black)
        const val WIDTH = 1.9f
    }
}

/**
 * 开关用的图标：[on] 时颜色从底下灌满，再轻轻弹一下；取消时安静退掉。第一次出现就开着的直接是满的。
 */
@Composable
fun FillIcon(icon: SoftIcon, on: Boolean, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = DzhzTheme.colors.accent, size: Dp = 24.dp) {
    val rest = DzhzTheme.colors.muted
    val filled = animateFloatAsState(if (on) 1f else 0f, tween(if (on) 340 else 200))
    val pop = remember { Animatable(1f) }
    var last by remember { mutableStateOf(on) }
    LaunchedEffect(on) {
        val rises = on && !last
        // 先记下再挂起：连着点、请求失败退回来，都不会停在半路
        last = on
        if (rises) { pop.animateTo(1.2f, tween(150, 180)); pop.animateTo(1f, spring(0.42f, 420f)) } else pop.snapTo(1f)
    }
    val line = rememberVectorPainter(icon.outline)
    val full = rememberVectorPainter(icon.solid)
    Canvas(
        modifier.size(size).graphicsLayer { scaleX = pop.value; scaleY = pop.value }
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
    ) {
        val part = filled.value.coerceIn(0f, 1f)
        with(line) { draw(this@Canvas.size, colorFilter = ColorFilter.tint(lerp(rest, tint, part))) }
        if (part > 0f) clipRect(top = this.size.height * (1f - part)) { with(full) { draw(this@Canvas.size, colorFilter = ColorFilter.tint(tint)) } }
    }
}

/** 现成的一套。 */
object SoftIcons {
    /** 加。 */
    val Add = SoftIcon("Add", "", "M12 5.5V18.5M5.5 12H18.5")
    /** 横过来。 */
    val Rotate = SoftIcon("Rotate", "M4 13.6C4 12.1 5.2 10.9 6.7 10.9H17.3C18.8 10.9 20 12.1 20 13.6V17.1C20 18.6 18.8 19.8 17.3 19.8H6.7C5.2 19.8 4 18.6 4 17.1Z", "M6.6 7.4C7.8 5.5 9.8 4.4 12 4.4C14.3 4.4 16.4 5.6 17.6 7.5M17.9 4.2V7.7H14.4")
    /** 往右。 */
    val ArrowRight = SoftIcon("ArrowRight", "", "M9.6 6.4L15.2 12L9.6 17.6", autoMirror = true)
    /** 往上，发送。 */
    val ArrowUp = SoftIcon("ArrowUp", "", "M12 18.8V5.4M6.4 10.8L12 5.2L17.6 10.8")
    /** 提醒。 */
    val Bell = SoftIcon("Bell", "M12 4C8.7 4 6.6 6.4 6.6 9.4V12.6L5.2 15.2C4.8 16 5.3 16.9 6.2 16.9H17.8C18.7 16.9 19.2 16 18.8 15.2L17.4 12.6V9.4C17.4 6.4 15.3 4 12 4Z", "M10.2 19.8C10.7 20.2 11.3 20.4 12 20.4C12.7 20.4 13.3 20.2 13.8 19.8")
    /** 图片坏了。 */
    val Broken = SoftIcon("Broken", "M4.2 8.4C4.2 6.1 5.9 4.4 8.2 4.4H15.8C18.1 4.4 19.8 6.1 19.8 8.4V15.6C19.8 17.9 18.1 19.6 15.8 19.6H8.2C5.9 19.6 4.2 17.9 4.2 15.6Z", "M12.9 4.6L10.7 9.2L13.5 12.2L10.9 15.6L12.5 19.4")
    /** 日程。 */
    val Calendar = SoftIcon("Calendar", "M4.2 9.2C4.2 7.2 5.7 5.8 7.6 5.8H16.4C18.3 5.8 19.8 7.2 19.8 9.2V16.4C19.8 18.3 18.3 19.8 16.4 19.8H7.6C5.7 19.8 4.2 18.3 4.2 16.4Z", "M8.4 3.9V7.4M15.6 3.9V7.4M4.6 11H19.4")
    /** 对勾。 */
    val Check = SoftIcon("Check", "", "M5.4 12.6L10 17.1L18.8 7.4")
    /** 叉。 */
    val Close = SoftIcon("Close", "", "M6.6 6.6L17.4 17.4M17.4 6.6L6.6 17.4")
    /** 备份。 */
    val Cloud = SoftIcon("Cloud", "M7.6 18.6C5.4 18.6 3.7 16.9 3.7 14.8C3.7 12.9 5.1 11.3 6.9 11C7.3 8 9.6 5.8 12.5 5.8C15.3 5.8 17.5 7.7 18 10.4C19.5 10.9 20.4 12.4 20.4 14.1C20.4 16.6 18.5 18.6 16.1 18.6Z", "M12 15.6V10.6M9.8 12.6L12 10.4L14.2 12.6")
    /** 空的收件盒。 */
    val Empty = SoftIcon("Empty", "M4.2 8.4C4.2 6.1 5.9 4.4 8.2 4.4H15.8C18.1 4.4 19.8 6.1 19.8 8.4V15.6C19.8 17.9 18.1 19.6 15.8 19.6H8.2C5.9 19.6 4.2 17.9 4.2 15.6Z", "M4.4 13.4H8.2C8.7 13.4 9.1 13.7 9.3 14.2C9.7 15.3 10.7 16 12 16C13.3 16 14.3 15.3 14.7 14.2C14.9 13.7 15.3 13.4 15.8 13.4H19.6")
    /** 出错。 */
    val Error = SoftIcon("Error", "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", "M12 7.8V12.6M12 16V16.05")
    /** 上下选。 */
    val ExpandBoth = SoftIcon("ExpandBoth", "", "M8.2 9.4L12 5.6L15.8 9.4M8.2 14.6L12 18.4L15.8 14.6")
    /** 往下。 */
    val ExpandDown = SoftIcon("ExpandDown", "", "M6.4 9.6L12 15.2L17.6 9.6")
    /** 文件夹。 */
    val Folder = SoftIcon("Folder", "M3.8 8.4C3.8 6.6 5.2 5.2 7 5.2H9.1C9.9 5.2 10.6 5.5 11.1 6.1L12.3 7.3H17C18.8 7.3 20.2 8.7 20.2 10.5V15.6C20.2 17.4 18.8 18.8 17 18.8H7C5.2 18.8 3.8 17.4 3.8 15.6Z", "")
    /** 主页。 */
    val Home = SoftIcon("Home", "M4.6 11.2C4.6 10.3 5 9.5 5.7 8.9L10.4 4.9C11.3 4.1 12.7 4.1 13.6 4.9L18.3 8.9C19 9.5 19.4 10.3 19.4 11.2V16.4C19.4 18.3 17.9 19.8 16 19.8H8C6.1 19.8 4.6 18.3 4.6 16.4Z", "M9.6 19.6V16.2C9.6 14.9 10.7 13.8 12 13.8C13.3 13.8 14.4 14.9 14.4 16.2V19.6")
    /** 想法。 */
    val Idea = SoftIcon("Idea", "M12 3.8C8.5 3.8 5.8 6.5 5.8 9.9C5.8 12.1 6.9 13.8 8.4 15C8.9 15.4 9.2 16 9.2 16.6H14.8C14.8 16 15.1 15.4 15.6 15C17.1 13.8 18.2 12.1 18.2 9.9C18.2 6.5 15.5 3.8 12 3.8Z", "M10 20.1H14")
    /** 说明。 */
    val Info = SoftIcon("Info", "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", "M12 11.4V16.2M12 8V8.05")
    /** 链接。 */
    val Link = SoftIcon("Link", "", "M10.2 13.8C11.7 15.3 13.9 15.3 15.3 13.9L18.1 11.1C19.6 9.6 19.6 7.3 18.1 5.9C16.7 4.4 14.4 4.4 12.9 5.9L12 6.8M13.8 10.2C12.3 8.7 10.1 8.7 8.7 10.1L5.9 12.9C4.4 14.4 4.4 16.7 5.9 18.1C7.3 19.6 9.6 19.6 11.1 18.1L12 17.2")
    /** 消息。 */
    val Mail = SoftIcon("Mail", "M3.8 8.6C3.8 6.7 5.3 5.2 7.2 5.2H16.8C18.7 5.2 20.2 6.7 20.2 8.6V15.4C20.2 17.3 18.7 18.8 16.8 18.8H7.2C5.3 18.8 3.8 17.3 3.8 15.4Z", "M4.6 7.4L10.2 11.9C11.3 12.7 12.7 12.7 13.8 11.9L19.4 7.4")
    /** 调色盘。 */
    val Palette = SoftIcon("Palette", "M12 3.8C7.4 3.8 3.8 7.4 3.8 12C3.8 16.6 7.4 20.2 12 20.2C13.3 20.2 14 19.3 14 18.3C14 17.2 13.3 16.8 13.3 15.8C13.3 14.9 14 14.2 15 14.2H16.6C18.7 14.2 20.2 12.8 20.2 10.8C20.2 6.8 16.6 3.8 12 3.8Z", "M8.1 12V12.05M9.7 8.2V8.25M14.2 7.8V7.85")
    /** 等着。 */
    val Pending = SoftIcon("Pending", "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", "M12 7.6V12.2L15 14.1")
    /** 人。 */
    val Person = SoftIcon("Person", "M15.9 8.1A3.9 3.9 0 1 1 8.1 8.1A3.9 3.9 0 1 1 15.9 8.1ZM5 18.9C5.6 15.9 8.4 14.6 12 14.6C15.6 14.6 18.4 15.9 19 18.9C19 19.6 18.6 20 18 20H6C5.4 20 5 19.6 5 18.9Z", "")
    /** 照片。 */
    val Photo = SoftIcon("Photo", "M4.2 8.4C4.2 6.1 5.9 4.4 8.2 4.4H15.8C18.1 4.4 19.8 6.1 19.8 8.4V15.6C19.8 17.9 18.1 19.6 15.8 19.6H8.2C5.9 19.6 4.2 17.9 4.2 15.6Z", "M4.4 16.2L8.2 12.4C9 11.6 10.2 11.6 11 12.4L17.4 18.8M13.6 15L14.7 13.9C15.4 13.1 16.6 13.1 17.4 13.9L19.6 16.1M15.2 8.6V8.65")
    /** 地点。 */
    val Pin = SoftIcon("Pin", "M12 20.4C12 20.4 18.4 15.6 18.4 10.2C18.4 6.6 15.6 3.8 12 3.8C8.4 3.8 5.6 6.6 5.6 10.2C5.6 15.6 12 20.4 12 20.4Z", "M14.2 10.2A2.2 2.2 0 1 1 9.8 10.2A2.2 2.2 0 1 1 14.2 10.2Z")
    /** 提问。 */
    val Question = SoftIcon("Question", "M20.2 12A8.2 8.2 0 1 1 3.8 12A8.2 8.2 0 1 1 20.2 12Z", "M9.8 9.9C9.9 8.7 10.8 7.9 12 7.9C13.2 7.9 14.2 8.8 14.2 9.9C14.2 11.5 12 11.6 12 13.2M12 16V16.05")
    /** 账单。 */
    val Receipt = SoftIcon("Receipt", "M5.8 7C5.8 5.2 7.2 4 8.8 4H15.2C16.8 4 18.2 5.2 18.2 7V19.6L15.9 18.1L13.9 19.6L12 18.1L10.1 19.6L8.1 18.1L5.8 19.6Z", "M9.4 8.6H14.6M9.4 12.2H13")
    /** 重来。 */
    val Refresh = SoftIcon("Refresh", "", "M18.9 9.4C17.8 6.7 15.1 4.8 12 4.8C8 4.8 4.8 8 4.8 12C4.8 16 8 19.2 12 19.2C15.2 19.2 17.9 17.1 18.8 14.3M19.2 4.9V9.5H14.6")
    /** 存下来。 */
    val Save = SoftIcon("Save", "", "M12 4.8V14.8M7.8 11L12 15.2L16.2 11M5.4 19.2H18.6")
    /** 搜索。 */
    val Search = SoftIcon("Search", "", "M16.6 10.6A6 6 0 1 1 4.6 10.6A6 6 0 1 1 16.6 10.6ZM15.1 15.1L19.6 19.6")
    /** 设置。 */
    val Settings = SoftIcon("Settings", "M15.7 8.2A2.5 2.5 0 1 1 10.7 8.2A2.5 2.5 0 1 1 15.7 8.2ZM13.1 15.8A2.5 2.5 0 1 1 8.1 15.8A2.5 2.5 0 1 1 13.1 15.8Z", "M4.6 8.2H10.4M16 8.2H19.4M4.6 15.8H7.8M13.4 15.8H19.4")
    /** 排序。 */
    val Sort = SoftIcon("Sort", "", "M5 7.4H19M5 12H15M5 16.6H10.6", autoMirror = true)
    /** 闪光。 */
    val Spark = SoftIcon("Spark", "M12 3.8C12.4 8.3 15.7 11.6 20.2 12C15.7 12.4 12.4 15.7 12 20.2C11.6 15.7 8.3 12.4 3.8 12C8.3 11.6 11.6 8.3 12 3.8Z", "")
    /** 收藏。 */
    val Star = SoftIcon("Star", "M11.30 5.06Q12.00 3.70 12.70 5.06L14.67 8.92L18.96 9.61Q20.46 9.85 19.39 10.93L16.33 14.01L17.00 18.29Q17.23 19.80 15.87 19.11L12.00 17.15L8.13 19.11Q6.77 19.80 7.00 18.29L7.67 14.01L4.61 10.93Q3.54 9.85 5.04 9.61L9.33 8.92Z", "")
    /** 停止。 */
    val Stop = SoftIcon("Stop", "M8 9.8C8 8.8 8.8 8 9.8 8H14.2C15.2 8 16 8.8 16 9.8V14.2C16 15.2 15.2 16 14.2 16H9.8C8.8 16 8 15.2 8 14.2Z", "")
    /** 删除。 */
    val Trash = SoftIcon("Trash", "M6.6 7.6L7.4 17.4C7.5 18.9 8.7 20 10.2 20H13.8C15.3 20 16.5 18.9 16.6 17.4L17.4 7.6Z", "M4.8 7.4H19.2M9.4 7.2V6C9.4 4.9 10.2 4.2 11.2 4.2H12.8C13.8 4.2 14.6 4.9 14.6 6V7.2M10.4 11.6L10.7 15.8M13.6 11.6L13.3 15.8")
    /** 震动。 */
    val Vibration = SoftIcon("Vibration", "M8 6.8C8 5.4 9.1 4.4 10.4 4.4H13.6C14.9 4.4 16 5.4 16 6.8V17.2C16 18.6 14.9 19.6 13.6 19.6H10.4C9.1 19.6 8 18.6 8 17.2Z", "M4.4 9.4V14.6M19.6 9.4V14.6")
    /** 赞。 */
    val Thumb = SoftIcon("Thumb", "M8.8 10.4L11.3 5C11.7 4.1 12.6 3.8 13.3 4.1C14.5 4.6 15.1 5.8 14.8 7L14.1 9.7H17.4C19 9.7 20.2 11.2 19.8 12.8L18.5 17.8C18.2 19.1 17.1 20 15.8 20H8.8Z", "M5 11V19.4")
    /** 说话。 */
    val Mic = SoftIcon("Mic", "M12 3.8C10.1 3.8 8.8 5.2 8.8 7V11.4C8.8 13.2 10.1 14.6 12 14.6C13.9 14.6 15.2 13.2 15.2 11.4V7C15.2 5.2 13.9 3.8 12 3.8Z", "M5.8 11.4C5.8 14.9 8.4 17.4 12 17.4C15.6 17.4 18.2 14.9 18.2 11.4M12 17.6V20.4")
    /** 拖动。 */
    val Grip = SoftIcon("Grip", "", "M6 9.4H18M6 14.6H18")
    /** 撤销。 */
    val Undo = SoftIcon("Undo", "", "M8.6 5.6L4.8 9.4L8.6 13.2M5 9.4H14.2C17 9.4 19.2 11.6 19.2 14.2C19.2 16.9 17 19 14.2 19H9")
    /** 重做。 */
    val Redo = SoftIcon("Redo", "", "M15.4 5.6L19.2 9.4L15.4 13.2M19 9.4H9.8C7 9.4 4.8 11.6 4.8 14.2C4.8 16.9 7 19 9.8 19H15")
    /** 班车。 */
    val Bus = SoftIcon("Bus", "M4.8 7.8C4.8 5.9 6.3 4.4 8.2 4.4H15.8C17.7 4.4 19.2 5.9 19.2 7.8V15C19.2 16.4 18.1 17.5 16.7 17.5H7.3C5.9 17.5 4.8 16.4 4.8 15Z", "M5 11.8H19M8.2 14.7V14.75M15.8 14.7V14.75M7.8 17.6V19.6M16.2 17.6V19.6")
    /** 座位。 */
    val Seat = SoftIcon("Seat", "M6 14.2C6 13 7 12 8.2 12H15.8C17 12 18 13 18 14.2C18 15.4 17 16.4 15.8 16.4H8.2C7 16.4 6 15.4 6 14.2Z", "M7.4 11.8V7.2C7.4 5.5 8.7 4.2 10.4 4.2H13.6C15.3 4.2 16.6 5.5 16.6 7.2V11.8M8.2 16.6V19.8M15.8 16.6V19.8")
    /** 券。 */
    val Ticket = SoftIcon("Ticket", "M3.8 8.4C3.8 7 4.9 5.8 6.4 5.8H17.6C19.1 5.8 20.2 7 20.2 8.4V9.6C18.9 9.8 18 10.8 18 12C18 13.2 18.9 14.2 20.2 14.4V15.6C20.2 17 19.1 18.2 17.6 18.2H6.4C4.9 18.2 3.8 17 3.8 15.6V14.4C5.1 14.2 6 13.2 6 12C6 10.8 5.1 9.8 3.8 9.6Z", "M13.6 9V9.05M13.6 12V12.05M13.6 15V15.05")
    /** 卡。 */
    val Card = SoftIcon("Card", "M3.8 8.4C3.8 6.6 5.2 5.2 7 5.2H17C18.8 5.2 20.2 6.6 20.2 8.4V15.6C20.2 17.4 18.8 18.8 17 18.8H7C5.2 18.8 3.8 17.4 3.8 15.6Z", "M4 9.8H20M7.4 14.8H10.6")
    /** 奖杯。 */
    val Trophy = SoftIcon("Trophy", "M7.6 4.6H16.4V9.8C16.4 12.4 14.5 14.4 12 14.4C9.5 14.4 7.6 12.4 7.6 9.8Z", "M7.4 6.4H5C4.6 9.2 5.8 10.8 7.8 11.2M16.6 6.4H19C19.4 9.2 18.2 10.8 16.2 11.2M12 14.6V17.6M8.6 19.6H15.4M9.6 19.4C9.9 18.2 10.8 17.6 12 17.6C13.2 17.6 14.1 18.2 14.4 19.4")
}
