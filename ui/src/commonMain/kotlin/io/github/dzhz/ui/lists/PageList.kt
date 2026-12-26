package io.github.dzhz.ui.lists

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.dzhz.ui.feedback.overScrollVertical
import io.github.dzhz.ui.glass.rememberReportedLazyListState
import io.github.dzhz.ui.glass.rememberReportedScrollState
import io.github.dzhz.ui.glass.tabContentPadding
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.motion.speedBlur

/**
 * 一页的主列表。页面里的长列表都用它，不直接写 `LazyColumn`，下面这些就都有了：
 *
 * - 滚动位置报给顶栏，标题栏该起雾就起雾；
 * - 底部自动让出底栏和操作条；
 * - 到头能拉一下再弹回；
 * - 甩得很快时顺着滚动方向糊一点，系统开了减少动画时不糊；
 * - 给了 [memory]，离开这一页再回来停在原处。同一页里几份数据各用各的名字；
 * - 给了 [topKey]，最前面插进报错条、新数据时，人在顶上就跟着露出来，已经往下翻了不动。
 *
 * [contentPadding] 只写这一页自己的边距，`top` 填骨架给的 `page.top`。不要快滑模糊的（聊天、视频墙）把 [blur] 关掉。
 */
@Composable
fun PageList(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    memory: String? = null,
    state: LazyListState = if (memory != null) rememberRetainedLazyListState(memory) else rememberReportedLazyListState(),
    topKey: Any? = null,
    blur: Boolean = true,
    content: LazyListScope.() -> Unit,
) {
    KeepTopOnInsert(state, topKey)
    LazyColumn(
        modifier.fillMaxSize().overScrollVertical().speedBlur(state, enabled = blur && !LocalReducedEffects.current),
        state, tabContentPadding(contentPadding),
        verticalArrangement = verticalArrangement, horizontalAlignment = horizontalAlignment, content = content,
    )
}

/** 内容不多、不用按需加载的一页：和 [PageList] 一样的滚动，里面直接摆控件。 */
@Composable
fun PageColumn(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    state: ScrollState = rememberReportedScrollState(),
    blur: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) = Column(
    modifier.fillMaxSize().overScrollVertical().speedBlur(state, enabled = blur && !LocalReducedEffects.current).verticalScroll(state).padding(tabContentPadding(contentPadding)),
    verticalArrangement, horizontalAlignment, content,
)
