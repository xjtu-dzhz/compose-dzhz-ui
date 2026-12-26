// 来自 ItosEO/COUI-Kit，MPL-2.0，已改名并修改，见 THIRD_PARTY_NOTICES.md。
package io.github.dzhz.ui.glass.live

import androidx.compose.runtime.Stable
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection

/** 先折叠顶栏，正文到顶后再展开；连接只挂到实际滚动容器的一个祖先。 */
@Stable
class GlassTopAppBarScrollBehavior internal constructor(val state: GlassCollapsingAppBarState) {
    val nestedScrollConnection: NestedScrollConnection get() = state.nestedScrollConnection
}
