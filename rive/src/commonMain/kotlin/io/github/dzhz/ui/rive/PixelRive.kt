package io.github.dzhz.ui.rive

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** 桌面和网页都把像素画进 Compose 图层，跟着父级裁切、变换，不盖住弹窗。 */
internal interface PixelPlayer : RiveSink {
    val schema: Map<String, RiveProperty>
    fun advance(seconds: Float): Boolean
    fun draw(size: IntSize): ImageBitmap
    fun close()
}

internal fun pixelRiveSource(open: suspend (RiveBinding) -> PixelPlayer): RiveSource = object : RiveSource {
    @Composable
    override fun Render(
        binding: RiveBinding,
        playing: Boolean,
        modifier: Modifier,
        onReady: (Map<String, RiveProperty>, RiveSink) -> Unit,
        onFailed: () -> Unit,
    ) {
        val active by rememberUpdatedState(playing)
        val ready by rememberUpdatedState(onReady)
        val fail by rememberUpdatedState(onFailed)
        var size by remember { mutableStateOf(IntSize.Zero) }
        // 原生端复用像素缓冲区，只让绘制层失效。
        var frame by remember(binding) { mutableStateOf<ImageBitmap?>(null, neverEqualPolicy()) }
        LaunchedEffect(binding) {
            var opened: PixelPlayer? = null
            try {
                fun canPlay() = active && size.width > 0 && size.height > 0
                // 首次布局前不下载或分配播放器。后续暂时收起时沿用已有实例。
                if (!canPlay()) snapshotFlow { canPlay() }.first { it }
                val player = open(binding)
                opened = player
                check(binding.accepts(player.schema))
                var dirty by mutableStateOf(true)
                val sink = object : RiveSink {
                    override fun number(name: String, value: Float) {
                        player.number(name, value)
                        dirty = true
                    }
                    override fun fire(name: String) {
                        player.fire(name)
                        dirty = true
                    }
                }
                var drawn = IntSize.Zero
                var moving = false
                var previous: Long? = null
                fun needsFrame() = canPlay() && (dirty || moving || size != drawn)
                while (true) {
                    if (!needsFrame()) {
                        snapshotFlow { needsFrame() }.first { it }
                        previous = null
                    }
                    val time = withFrameNanos { it }
                    if (!needsFrame()) continue
                    // 只跟随窗口的帧时钟。固定毫秒门槛在 90Hz 等屏幕上会隔帧跳过。
                    val elapsed = previous?.let { time - it } ?: 0L
                    previous = time
                    dirty = false
                    // 后台标签页可能直接停掉帧时钟。恢复时保留姿态，不补播暂停期间的动作。
                    val seconds = if (elapsed >= SUSPENDED_NS) 0f else (elapsed / 1e9f).coerceIn(0f, 0.1f)
                    moving = player.advance(seconds)
                    val first = frame == null
                    drawn = size
                    frame = player.draw(drawn)
                    if (first) ready(player.schema, sink)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                // 缺少桌面原生库会抛出 LinkageError。
                fail()
            } finally {
                // 即使因换绑或卸载而取消，也要先断开 Canvas 对原生像素的引用。
                frame = null
                opened?.close()
            }
        }
        Canvas(modifier.onSizeChanged { size = it }) {
            frame?.let { drawImage(it, dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt())) }
        }
    }
}

private const val SUSPENDED_NS = 500_000_000L
