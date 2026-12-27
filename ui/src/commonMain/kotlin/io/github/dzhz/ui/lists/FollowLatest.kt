package io.github.dzhz.ui.lists

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonSkippableComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest

/**
 * 聊天、日志这类往下长的列表：一打开就在最底下，停在底下时跟着新内容走；手指往上翻就停在看的地方，翻回底下又跟上。
 *
 * 在画列表的那个组合里调 [Stick]，内容一变，同一帧里就排到最底下，没有先露出来再滚过去的一下。
 * 底部让位变了（键盘弹出、输入栏长高）而内容没变时，在量出新高度的地方调 [stick]。
 */
@Stable
class FollowLatest internal constructor(private val list: LazyListState) {
    /** 正跟着最新的。设成 false 就停在此刻看的地方，例如要定位到中间某一条。 */
    var following by mutableStateOf(true)

    private var last = -1

    /** [count] 是列表一共多少项。项数没变、只是最后一项长高了也要跟，所以不能跳过。 */
    @Composable
    @NonSkippableComposable
    fun Stick(count: Int) = SideEffect {
        last = count - 1
        stick()
    }

    fun stick() {
        // 手指或惯性正带着列表走时不抢
        if (following && last >= 0 && !list.isScrollInProgress) list.requestScrollToItem(last, Bottom)
    }

    internal suspend fun watch(near: Float) = snapshotFlow { list.isScrollInProgress }.collectLatest { moving ->
        if (!moving) return@collectLatest
        following = false
        var reached = false
        try {
            // 滑的途中内容还在长：碰到过底、之后没往回翻，就算停在底下
            snapshotFlow { list.canScrollForward to list.lastScrolledForward }.collect { (more, forward) -> reached = !more || reached && forward }
        } finally {
            following = reached || toEnd() < near
        }
    }

    /** 离最底下还有多远。 */
    private fun toEnd(): Float {
        val info = list.layoutInfo
        val end = info.visibleItemsInfo.lastOrNull() ?: return 0f
        if (end.index < info.totalItemsCount - 1) return Float.MAX_VALUE
        return (end.offset + end.size - (info.viewportEndOffset - info.afterContentPadding)).toFloat()
    }

    private companion object {
        /** 比任何一项都高：列表自己收回到正好铺满。 */
        const val Bottom = Int.MAX_VALUE / 2
    }
}

@Composable
fun rememberFollowLatest(list: LazyListState): FollowLatest {
    val follow = remember(list) { FollowLatest(list) }
    val near = with(LocalDensity.current) { 48.dp.toPx() }
    LaunchedEffect(follow, near) { follow.watch(near) }
    return follow
}
