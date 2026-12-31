package io.github.dzhz.ui.rive

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.page.LocalPageSettling
import io.github.dzhz.ui.page.LocalPageVisible
import kotlinx.coroutines.flow.first

enum class RiveProperty { NUMBER, TRIGGER }

/** 默认画板和状态机使用的具名 ViewModel。两张属性表的键不能重复。 */
data class RiveBinding(
    val viewModelName: String,
    val required: Map<String, RiveProperty> = emptyMap(),
    val optional: Map<String, RiveProperty> = emptyMap(),
) {
    init {
        require(viewModelName.isNotBlank())
        require(required.keys.none { it in optional })
    }

    internal fun accepts(schema: Map<String, RiveProperty>) = required.all { (name, kind) -> schema[name] == kind }
}

/** 平台播放器的输入端。在界面线程同步消费 [numbers] 的内容，不持有传入的集合。 */
interface RiveSink {
    fun number(name: String, value: Float)
    fun numbers(values: Map<String, Float>) {
        values.forEach { (name, value) -> number(name, value) }
    }
    fun fire(name: String)
}

/**
 * 可以共享的素材来源。每次挂载独立创建和释放播放器，在界面线程报告就绪或失败。
 * 请用 remember 保持来源稳定。平台实现应在 playing 为 false 时保留姿态并停止推进。
 */
fun interface RiveSource {
    @Composable
    fun Render(
        binding: RiveBinding,
        playing: Boolean,
        modifier: Modifier,
        onReady: (Map<String, RiveProperty>, RiveSink) -> Unit,
        onFailed: () -> Unit,
    )
}

// A native front layer can be hidden independently of its Compose layout. Gate
// the caller's session as well as the renderer so drivers also sleep while covered.
internal interface RiveVisibility {
    @Composable
    fun isExposed(): Boolean
}

/**
 * 播放一个带数据绑定的动画。请用 [modifier] 指定大小。加载时在播放器上方显示 [fallback]，
 * 没有运行时、减少动态效果、缺少必需属性或运行失败时只显示 [fallback]。
 *
 * 同一次挂载只调用一次 [onReady]。切换素材或绑定时旧会话失效，重试可用 key 重建。
 * 页面被遮挡、正在转场或宿主退到后台时暂停，回到前台后继续遵守 [playing]。
 */
@Composable
fun RiveAnimation(
    source: RiveSource?,
    binding: RiveBinding,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
    onReady: (RiveSession) -> Unit = {},
    onFailed: () -> Unit = {},
    fallback: @Composable () -> Unit = {},
) {
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor
    val reduced = LocalReducedEffects.current || (scale ?: 1f) <= 0f
    if (source == null || reduced) {
        Box(modifier, propagateMinConstraints = true) { fallback() }
        return
    }
    var visible by remember { mutableStateOf(false) }
    // 切换素材和收起布局可能在同一帧发生。上一帧的可见性不能替新素材确认尺寸。
    var hasSize by remember(source, binding) { mutableStateOf(false) }
    Box(
        modifier.onSizeChanged { hasSize = it.width > 0 && it.height > 0 }
            .onVisibilityChanged(minFractionVisible = 0f) { visible = it },
        propagateMinConstraints = true,
    ) {
        val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
        val exposed = if (source is RiveVisibility) source.isExposed() else true
        val active = exposed && playing && visible && hasSize && lifecycle.isAtLeast(Lifecycle.State.RESUMED) &&
            LocalPageVisible.current.value && !LocalPageSettling.current.value
        key(source, binding) {
            val ready by rememberUpdatedState(onReady)
            val fail by rememberUpdatedState(onFailed)
            val current by rememberUpdatedState(active)
            var mounted by remember { mutableStateOf(active) }
            var failed by remember { mutableStateOf(false) }
            var session by remember { mutableStateOf<RiveSession?>(null) }
            val owner = remember { RiveOwner() }
            DisposableEffect(owner) {
                onDispose { owner.close() }
            }
            val reportFailure = remember {
                {
                    if (owner.open) {
                        owner.close()
                        failed = true
                        fail()
                    }
                }
            }
            if (!mounted && active) LaunchedEffect(Unit) { mounted = true }
            if (mounted && !failed) {
                source.Render(binding, active, Modifier, onReady = { schema, sink ->
                    if (owner.open && session == null) {
                        if (!binding.accepts(schema)) {
                            reportFailure()
                        } else {
                            val inputs = RiveSession(binding, schema, sink, current, reportFailure)
                            owner.inputs = inputs
                            session = inputs
                            ready(inputs)
                        }
                    }
                }, onFailed = reportFailure)
                session?.let { inputs ->
                    LaunchedEffect(inputs, active) {
                        inputs.setActive(active)
                        if (!active) return@LaunchedEffect
                        while (inputs.isPlaying) {
                            // 静止时不轮询，不给整个窗口排空帧。
                            snapshotFlow { inputs.pending }.first { it }
                            withFrameNanos { inputs.flush() }
                        }
                    }
                }
            }
            if (session == null || failed) fallback()
        }
    }
}

// 资源加载完成的通知可能在退出后才到，旧通知不能触碰下一次挂载。
private class RiveOwner {
    var open = true
    var inputs: RiveSession? = null

    fun close() {
        open = false
        inputs?.close()
        inputs = null
    }
}
