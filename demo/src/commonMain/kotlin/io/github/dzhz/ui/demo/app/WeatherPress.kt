@file:OptIn(io.github.dzhz.ui.board.ExperimentalBoardPressPreview::class)

package io.github.dzhz.ui.demo.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.board.BoardPressPreview
import io.github.dzhz.ui.board.CardFace
import io.github.dzhz.ui.board.LocalBoardPressPreview
import io.github.dzhz.ui.demo.lifeFace
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.nav.ExpandOrigins
import io.github.dzhz.ui.page.LocalPageSettling
import io.github.dzhz.ui.platform.LocalMemoryPressure
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

private const val MaxSummaryBytes = 2L * 1024 * 1024
private class PressOptions(val frames: Int, val report: (String) -> Unit)
private val LocalPressOptions = staticCompositionLocalOf<PressOptions?> { null }
internal val LocalWeatherPressStore = staticCompositionLocalOf<WeatherPressStore?> { null }

/** 预录实验入口。普通示例不安装监听或预备图层。 */
@Composable
internal fun WithWeatherPress(
    mode: String = "off",
    report: (String) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val frames = when (mode) {
        "now" -> 0
        "one" -> 1
        "two" -> 2
        "off" -> {
            content()
            return
        }
        else -> error("Unknown weather press mode $mode")
    }
    val log = rememberUpdatedState(report)
    val options = remember(frames) { PressOptions(frames) { log.value(it) } }
    CompositionLocalProvider(LocalPressOptions provides options, content = content)
}

internal class WeatherPressTicket {
    var committed = false
    var used = false
    var prepared: GraphicsLayer? = null
    var fingerprint: List<Any?>? = null
    var timeout: Job? = null
    val started = TimeSource.Monotonic.markNow()
}

/** 每次按下只保留一张候选卡。按下、移动与抬手从不等待合成或录制。 */
internal class WeatherPressStore(
    private val scope: CoroutineScope,
    private val frames: Int,
    private val report: (String) -> Unit,
) : BoardPressPreview {
    private var owner: WeatherPressTicket? = null
    var pending by mutableStateOf<WeatherPressTicket?>(null)
        private set

    override fun accepts(key: String) = key == "weather"

    override fun start(key: String): (Boolean) -> Unit {
        drop("replace")
        if (!accepts(key) || ExpandOrigins.busy) return {}
        val ticket = WeatherPressTicket()
        owner = ticket
        report("start")
        if (frames == 0) pending = ticket
        ticket.timeout = scope.launch {
            if (frames > 0) {
                val first = withFrameNanos { it }
                if (frames == 2) {
                    val next = withFrameNanos { it }
                    if (next - first !in 1..19_000_000L) {
                        if (owner === ticket) drop("busy")
                        return@launch
                    }
                }
                if (owner !== ticket) return@launch
                pending = ticket
            }
            delay(320)
            if (owner === ticket && !ticket.committed) drop("long")
        }
        return { released ->
            if (owner === ticket && !ticket.committed) {
                when {
                    !released -> drop("cancel")
                    ticket.prepared == null -> drop("miss")
                    else -> scope.launch {
                        // 点击可以发生在 Final 之前或本次分发结束时。
                        yield()
                        if (owner === ticket && !ticket.committed) drop("unclaimed")
                    }
                }
            }
        }
    }

    fun commit(key: String?) {
        val ticket = owner ?: return
        if (key != "weather" || ticket.committed || ticket.prepared == null) return drop("miss")
        ticket.committed = true
        ticket.timeout?.cancel()
        report("commit")
        ticket.timeout = scope.launch {
            delay(1100)
            if (owner === ticket) drop("expire")
        }
    }

    fun drop(reason: String) {
        val ticket = owner ?: return
        owner = null
        ticket.timeout?.cancel()
        pending = null
        report(reason)
    }

    fun record(ticket: WeatherPressTicket, layer: GraphicsLayer, values: List<Any?>, bytes: Long, draw: () -> Unit) {
        if (pending !== ticket || ticket.prepared != null || ticket.committed) return
        if (bytes !in 1..MaxSummaryBytes) return drop("size")
        val start = TimeSource.Monotonic.markNow()
        draw()
        ticket.fingerprint = values
        ticket.prepared = layer
        report("record us=" + start.elapsedNow().inWholeMicroseconds + " bytes=" + bytes +
            " readyUs=" + ticket.started.elapsedNow().inWholeMicroseconds)
    }

    fun drawn(ticket: WeatherPressTicket) {
        if (ticket.used) return
        ticket.used = true
        report("draw us=" + ticket.started.elapsedNow().inWholeMicroseconds)
    }
}

@Composable
internal fun WeatherPressHost(content: @Composable () -> Unit) {
    val options = LocalPressOptions.current
    if (options == null) {
        content()
        return
    }
    val scope = rememberCoroutineScope()
    val allowed = !LocalReducedEffects.current && !LocalMemoryPressure.current && LocalWindowInfo.current.isWindowFocused
    val store = remember(options, scope, allowed) {
        if (allowed) WeatherPressStore(scope, options.frames, options.report) else null
    }
    DisposableEffect(store) { onDispose { store?.drop("dispose") } }
    CompositionLocalProvider(LocalWeatherPressStore provides store, LocalBoardPressPreview provides store) {
        Box(Modifier.fillMaxSize()) {
            content()
            if (store != null) RecordWeatherSummary(store)
        }
    }
}

@Composable
private fun summaryFingerprint(face: CardFace, tint: Color): List<Any?> = listOf(
    face.key, face.title, face.stat, face.statDetail, face.icon, tint, LocalDensity.current.density,
    LocalDensity.current.fontScale, LocalLayoutDirection.current, LayerColors.card,
    DzhzTheme.type.title, DzhzTheme.type.small, DzhzTheme.colors.muted, DzhzTheme.colors,
    LocalWindowInfo.current.containerSize, LocalFontFamilyResolver.current,
)

@Composable
private fun RecordWeatherSummary(store: WeatherPressStore) {
    val ticket = store.pending ?: return
    key(ticket) {
        val face = lifeFace("weather")
        val tint = face.colors.tint(LocalIsDarkTheme.current)
        val values = summaryFingerprint(face, tint)
        val layer = rememberGraphicsLayer()
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).clearAndSetSemantics { }.drawWithContent {
                val bytes = size.width.toLong() * size.height.toLong() * 4L
                store.record(ticket, layer, values, bytes) {
                    layer.record { this@drawWithContent.drawContent() }
                }
            },
        ) { FaceSummary(face, tint) }
    }
}

@Composable
internal fun WeatherSummary(face: CardFace, tint: Color) {
    val store = LocalWeatherPressStore.current
    val ticket = store?.pending
    val layer = ticket?.prepared
    if (store == null || ticket == null || layer == null || !ticket.committed ||
        ticket.fingerprint != summaryFingerprint(face, tint)
    ) {
        FaceSummary(face, tint)
        return
    }
    if (!LocalPageSettling.current.value) {
        LaunchedEffect(ticket) { if (store.pending === ticket) store.drop("settled") }
        FaceSummary(face, tint)
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (constraints.maxWidth != layer.size.width || layer.size.height !in constraints.minHeight..constraints.maxHeight) {
            FaceSummary(face, tint)
        } else {
            Spacer(
                Modifier.fillMaxWidth().layout { measurable, incoming ->
                    val p = measurable.measure(incoming.copy(minHeight = layer.size.height, maxHeight = layer.size.height))
                    layout(p.width, p.height) { p.place(0, 0) }
                }.semantics { text = AnnotatedString(listOfNotNull(face.stat ?: face.title, face.statDetail).joinToString(" ")) }
                    .drawWithContent {
                        drawLayer(layer)
                        store.drawn(ticket)
                    },
            )
        }
    }
}
