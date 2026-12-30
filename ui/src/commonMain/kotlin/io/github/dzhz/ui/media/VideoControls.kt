package io.github.dzhz.ui.media

import io.github.dzhz.ui.theme.ProvideColors
import io.github.dzhz.ui.theme.DzhzColors
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalContentColor
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzhz.ui.LocalUiWords
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.controls.AppSliderColors
import io.github.dzhz.ui.controls.PlaybackSlider
import io.github.dzhz.ui.controls.FloatingTool
import io.github.dzhz.ui.controls.FloatingTools
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.controls.BackButton
import io.github.dzhz.ui.controls.Tag
import io.github.dzhz.ui.controls.TagStyle
import io.github.dzhz.ui.feedback.LoadingArc
import io.github.dzhz.ui.glass.GlassToolbarActionButton
import io.github.dzhz.ui.glass.live.SpotlightPreset
import io.github.dzhz.ui.glass.LocalTabRoot
import io.github.dzhz.ui.motion.SoftAppear
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.surface.ContinuousCapsule
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.floatingFill
import io.github.dzhz.ui.surface.rememberTouch
import io.github.dzhz.ui.surface.solidSurface
import io.github.dzhz.ui.surface.touchable
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import io.github.dzhz.ui.theme.TextSizes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 控制层现在露着没有。系统栏要跟着它一起收、一起出；声音被别的应用抢走而停下时，由外面 [show] 出来。 */
@Stable
class VideoControlsState(shown: Boolean = true) {
    var shown by mutableStateOf(shown)
        private set

    /** 正拖着进度，这时画面不该自己跳。 */
    var scrubbing by mutableStateOf(false)
        internal set

    /** 点开了底下第几排，-1 是没开；收起时还要画着它，所以另记一份。 */
    internal var row by mutableIntStateOf(-1)
    internal var lastRow by mutableIntStateOf(0)
    internal var touches by mutableIntStateOf(0)

    fun show() { shown = true }

    fun hide() {
        shown = false
        row = -1
    }

    internal fun flip(to: Int) {
        row = if (row == to) -1 else to
        if (row >= 0) lastRow = row
    }
}

@Composable
fun rememberVideoControls(): VideoControlsState = remember { VideoControlsState() }

/** 几个里选一个的一项：看哪路画面、听哪路声音。选不了的不要放进 [options]。 */
@Immutable
class VideoChoice(val label: String, val options: List<String>, val picked: Int, val onPick: (Int) -> Unit)

private val LocalVideoControls = compositionLocalOf<VideoControlsState?> { null }

/**
 * 盖在视频上的一层控制：点一下画面出来，再点收起，放着的时候 4 秒没人碰自己收起；拖进度、挑倍速时不收。
 * 只管控制，不管怎么播：画面放在 [picture]，一般是一个或两个 [VideoPane]。底永远是黑的，所以不跟着应用变浅。
 *
 * @param position 播到哪，毫秒。[onSeek] 之后要马上改成新的位置，别等播放器回报，不然进度条会往回跳一下
 * @param buffered 缓冲到哪；两路一起放时给慢的那路
 * @param live 直播：没有进度、倍速和快进快退
 * @param playable 画面出错、没有视频时给 false，中间让给出错提示
 * @param onSpeed 不给就没有倍速
 * @param choices 画面、声音这类选择，倍速后面一样一颗胶囊，上面写着现在选的是哪个
 * @param tools 右上角的按钮，例如旋转屏幕
 */
@Composable
fun VideoControls(
    state: VideoControlsState, title: String, playing: Boolean, onPlay: (Boolean) -> Unit, position: Long, duration: Long, onSeek: (Long) -> Unit, modifier: Modifier = Modifier,
    buffered: Long? = null, live: Boolean = false, playable: Boolean = true, speed: Float = 1f, onSpeed: ((Float) -> Unit)? = null, speeds: List<Float> = VideoSpeeds,
    choices: List<VideoChoice> = emptyList(), tools: List<FloatingTool> = emptyList(), onBack: (() -> Unit)? = null, picture: @Composable BoxScope.() -> Unit,
) {
    val words = LocalUiWords.current.video
    val rows = buildList {
        if (!live && onSpeed != null) add(VideoChoice(words.speed, speeds.map(::plain), speeds.indexOf(speed)) { onSpeed(speeds[it]) })
        addAll(choices)
    }
    LaunchedEffect(state.shown, playing, state.scrubbing, state.row, state.touches) {
        if (!state.shown || !playing || state.scrubbing || state.row >= 0) return@LaunchedEffect
        delay(HIDE_AFTER)
        state.hide()
    }
    ProvideColors(DzhzColors.Dark) {
        CompositionLocalProvider(LocalIsDarkTheme provides true, LocalVideoControls provides state, LocalContentColor provides Color.White) {
            Box(
                modifier.background(Color.Black)
                    // 碰一下哪儿都从头计时，不拦手势
                    .pointerInput(state) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); state.touches++ } }
                    .clickable(remember { MutableInteractionSource() }, null, onClickLabel = if (state.shown) words.hideControls else words.showControls) { if (state.shown) state.hide() else state.show() },
            ) {
                picture()
                AnimatedVisibility(state.shown, Modifier.matchParentSize(), enter = fadeIn(tween(200)), exit = fadeOut(tween(260))) {
                    Box(Modifier.fillMaxSize().drawBehind { drawShade() }) {
                        TopLine(title, tools, onBack)
                        if (playable) Row(Modifier.align(Alignment.Center), Arrangement.spacedBy(28.dp), Alignment.CenterVertically) {
                            fun jump(by: Long) = onSeek((position + by).coerceIn(0L, duration.coerceAtLeast(0L)))
                            if (!live) SkipKey(back = true) { jump(-SKIP * 1000L) }
                            PlayKey(playing) { onPlay(!playing) }
                            if (!live) SkipKey(back = false) { jump(SKIP * 1000L) }
                        }
                        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(6.dp)) {
                            SoftAppear(state.row >= 0, Modifier.align(Alignment.End)) {
                                Box(Modifier.padding(bottom = 6.dp).widthIn(max = 460.dp).clip(ContinuousRoundedShape(Corners.Menu)).background(floatingFill).padding(14.dp)) {
                                    SoftSwap(state.lastRow, blur = 5.dp) { at -> rows.getOrNull(at)?.let { ChoiceLine(it) } }
                                }
                            }
                            if (!live) TimeLine(state, position, duration, buffered, playable, onSeek)
                            if (live || rows.isNotEmpty()) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                                if (live) Tag(words.live, color = DzhzTheme.colors.danger, style = TagStyle.Solid)
                                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState(), reverseScrolling = true), Arrangement.spacedBy(8.dp, Alignment.End)) {
                                    rows.forEachIndexed { i, row ->
                                        val now = row.options.getOrNull(row.picked) ?: row.label
                                        val rate = i == 0 && rows.size > choices.size
                                        PillButton({ state.flip(i) }, Modifier.semantics { contentDescription = listOf(row.label, now).joinToString() }, small = true, tonal = state.row == i) {
                                            // 两样都选了同一个名字也分得清：前面淡淡地写是哪一样
                                            if (!rate) Text(row.label, Modifier.padding(end = 6.dp).graphicsLayer { alpha = 0.6f }, style = DzhzTheme.type.small, maxLines = 1)
                                            Text(if (rate) "${plain(speed)}×" else now, style = DzhzTheme.type.small, fontWeight = FontWeight.Medium, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 默认的几档倍速。 */
val VideoSpeeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f)

private const val HIDE_AFTER = 4000L
private const val SKIP = 10
private const val KEY_STEP = 5000L

/** 画面上主题色看不清，固定用白的。 */
private val OnPicture = AppSliderColors(Color.White, Color.White.copy(alpha = 0.26f), Color(0xFF3A3A3C))

/** 2.0 写成 2，1.25 照写。 */
private fun plain(speed: Float): String = if (speed % 1f == 0f) "${speed.toInt()}" else "$speed"

internal fun videoClock(ms: Long): String {
    val all = ms.coerceAtLeast(0L) / 1000
    fun two(n: Long) = n.toString().padStart(2, '0')
    return if (all >= 3600) "${all / 3600}:${two(all / 60 % 60)}:${two(all % 60)}" else "${two(all / 60)}:${two(all % 60)}"
}

/** 整片压暗一点，上下再各压一截，字和按钮才看得清，中间的画面还亮着。 */
private fun DrawScope.drawShade() {
    drawRect(Color.Black, alpha = 0.18f)
    val reach = minOf(size.height * 0.4f, 160.dp.toPx())
    fun fade(a: Float) = Color.Black.copy(alpha = a)
    drawRect(Brush.verticalGradient(0f to fade(0.5f), 0.5f to fade(0.2f), 1f to fade(0f), startY = 0f, endY = reach), size = Size(size.width, reach))
    drawRect(Brush.verticalGradient(0f to fade(0f), 0.5f to fade(0.26f), 1f to fade(0.6f), startY = size.height - reach, endY = size.height), Offset(0f, size.height - reach), Size(size.width, reach))
}

@Composable
private fun BoxScope.TopLine(title: String, tools: List<FloatingTool>, onBack: (() -> Unit)?) = Row(
    Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(12.dp).height(48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) {
    // 视频可能是从底栏那一级的页面里直接盖上来的，照样要能退
    if (onBack != null) CompositionLocalProvider(LocalTabRoot provides false) { BackButton(onBack) }
    Text(title, Modifier.weight(1f), color = Color.White, fontSize = TextSizes.Body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    // 只有一个时和左边的返回一对，几个才并成一条
    val only = tools.singleOrNull()?.takeIf { it.icon != null && it.usable }
    if (only?.icon != null) GlassToolbarActionButton(only.onClick) { Icon(only.icon, only.label) }
    else if (tools.isNotEmpty()) FloatingTools(tools)
}

@Composable
private fun TimeLine(state: VideoControlsState, position: Long, duration: Long, buffered: Long?, enabled: Boolean, onSeek: (Long) -> Unit) {
    val words = LocalUiWords.current.video
    // 拖着时时间跟着手指走，松手才真的跳
    var aim by remember { mutableStateOf<Float?>(null) }
    val known = duration > 0L
    val at = aim?.let { (it * duration).toLong() } ?: position
    val usable = enabled && known
    DisposableEffect(state) { onDispose { state.scrubbing = false } }
    fun part(ms: Long) = if (known) (ms.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val figures = DzhzTheme.type.note.merge(TextStyle(fontFeatureSettings = "tnum", fontWeight = FontWeight.Medium))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        // 字体不一定有等宽数字，按总时长留好宽度，进度条的头才不会跟着秒数抖
        Box(contentAlignment = Alignment.CenterEnd) {
            Text(videoClock(duration).replace(Regex("[0-9]"), "0"), Modifier.graphicsLayer { alpha = 0f }.clearAndSetSemantics { }, style = figures)
            Text(videoClock(at), color = Color.White, style = figures)
        }
        PlaybackSlider(
            aim ?: part(position), { aim = it; state.scrubbing = it != null },
            Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = words.progress; stateDescription = words.progressOf(videoClock(at), videoClock(duration)) }
                .onKeyEvent {
                    if (!usable || it.type != KeyEventType.KeyDown) return@onKeyEvent false
                    val step = when (it.key) { Key.DirectionLeft -> -KEY_STEP; Key.DirectionRight -> KEY_STEP; else -> return@onKeyEvent false }
                    onSeek((position + step).coerceIn(0L, duration))
                    true
                }.focusable(usable),
            enabled = usable, colors = OnPicture, buffered = buffered?.let(::part),
            onCommit = { aim?.let { onSeek((it * duration).toLong()) } },
        )
        Text(videoClock(duration), color = Color.White.copy(alpha = 0.72f), style = figures)
    }
}

@Composable
private fun ChoiceLine(choice: VideoChoice) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
    Text(choice.label, color = DzhzTheme.colors.muted, style = DzhzTheme.type.note)
    AppSegmentedTabs(choice.options, choice.picked, choice.onPick, compact = true)
}

/** 中间的圆按钮，和浮着的工具条同一块底、同一种光。 */
@Composable
private fun RoundKey(size: Dp, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val touch = rememberTouch(light = SpotlightPreset.OpaqueMedium2)
    Box(
        Modifier.size(size).touchable(touch).solidSurface(touch, ContinuousCapsule, floatingFill, raised = { 1f })
            .clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        Alignment.Center,
    ) { content() }
}

/** 播放和暂停是同一个图形：三角从中间分成两半，各自长成一根竖条。 */
@Composable
private fun PlayKey(playing: Boolean, onClick: () -> Unit) {
    val words = LocalUiWords.current.video
    val turned = animateFloatAsState(if (playing) 1f else 0f, spring(0.82f, 420f, 0.001f))
    RoundKey(68.dp, if (playing) words.pause else words.play, onClick) {
        Canvas(Modifier.size(30.dp)) {
            val t = turned.value
            val u = size.width / 30f
            fun mix(a: Float, b: Float) = (a + (b - a) * t) * u
            // 三角左右各半，尖头那半的右边高度是 0；描边把角都圆掉
            fun half(l: Float, r: Float, lt: Float, rt: Float, l2: Float, r2: Float) = Path().apply {
                moveTo(mix(l, l2), mix(15f - lt, 6.5f)); lineTo(mix(r, r2), mix(15f - rt, 6.5f)); lineTo(mix(r, r2), mix(15f + rt, 23.5f)); lineTo(mix(l, l2), mix(15f + lt, 23.5f)); close()
            }
            val round = Stroke(3.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
            for (part in listOf(half(9f, 16.5f, 9f, 4.5f, 8.4f, 10.4f), half(16.5f, 24f, 4.5f, 0f, 19.6f, 21.6f))) { drawPath(part, Color.White); drawPath(part, Color.White, style = round) }
        }
    }
}

@Composable
private fun SkipKey(back: Boolean, onClick: () -> Unit) {
    val words = LocalUiWords.current.video
    val turn = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val way = if (back) -1f else 1f
    RoundKey(52.dp, if (back) words.skipBack(SKIP) else words.skipAhead(SKIP), {
        onClick()
        scope.launch { turn.animateTo(42f * way, tween(110)); turn.animateTo(0f, spring(0.55f, 300f)) }
    }) {
        Canvas(Modifier.size(30.dp).graphicsLayer { rotationZ = turn.value }) {
            val u = size.width / 30f
            val line = Stroke(2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
            // 圈从正上方起，尽头留一段口子；快进是它的镜像
            scale(-way, 1f) {
                drawArc(Color.White, -90f, 296f, false, Offset(4f * u, 5f * u), Size(22f * u, 22f * u), style = line)
                drawPath(Path().apply { moveTo(18.4f * u, 1.2f * u); lineTo(14.6f * u, 5f * u); lineTo(18.4f * u, 8.8f * u) }, Color.White, style = line)
            }
        }
        Text("$SKIP", Modifier.padding(top = 2.dp), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * 一路画面，连同画面上的字：是哪一路、正在缓冲、出了什么错。放在 [VideoControls] 里时，控制层出来，左上角的名字会往下让开标题。
 *
 * @param label 只有一路时不用写
 * @param error 出错的原因；给了 [onRetry] 就带一颗重试
 */
@Composable
fun VideoPane(modifier: Modifier = Modifier, label: String = "", buffering: Boolean = false, error: String? = null, onRetry: (() -> Unit)? = null, picture: @Composable BoxScope.() -> Unit) {
    val controls = LocalVideoControls.current?.shown == true
    val aside = animateFloatAsState(if (controls) 1f else 0f, spring(1f, 300f))
    Box(modifier.background(Color.Black), Alignment.Center) {
        picture()
        if (label.isNotBlank()) Text(
            label, Modifier.align(Alignment.TopStart).statusBarsPadding().graphicsLayer { translationY = 60.dp.toPx() * aside.value }.padding(12.dp)
                .clip(ContinuousCapsule).background(Color.Black.copy(alpha = 0.46f)).padding(horizontal = 10.dp, vertical = 4.dp),
            color = Color.White.copy(alpha = 0.86f), fontSize = TextSizes.Note, maxLines = 1,
        )
        if (error != null) Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Text(error, color = Color.White, fontSize = TextSizes.Body, fontWeight = FontWeight.Medium)
            if (onRetry != null) PillButton(LocalUiWords.current.retry, onRetry, small = true)
        } else if (buffering) {
            // 播放键露着时弧绕在它外面，收起后缩成一个小圈
            Box(Modifier.graphicsLayer { val s = 0.46f + 0.54f * aside.value; scaleX = s; scaleY = s }) { LoadingArc(size = 86.dp, strokeWidth = 3.5.dp, color = Color.White) }
        }
    }
}
