package io.github.dzhz.ui.controls

import io.github.dzhz.ui.surface.bleed
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.dzhz.ui.background.LocalWallpaperBackdrop
import io.github.dzhz.ui.background.pageBackgroundColor
import io.github.dzhz.ui.glass.live.ChipTabRow
import io.github.dzhz.ui.glass.live.GlassChipTabItem
import io.github.dzhz.ui.glass.live.LocalGlassToolbarBackdrop
import io.github.dzhz.ui.glass.live.glassBackdrop
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import io.github.dzhz.ui.glass.live.rememberGlassBackdrop
import io.github.dzhz.ui.glass.liveSource
import io.github.dzhz.ui.skin.LocalSkinTone
import io.github.dzhz.ui.theme.LocalIsDarkTheme
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt

/**
 * 一排单选分类胶囊，整行横向滚动、自带左右 16dp 和上下 8dp 留白。
 * 是玻璃的 `ChipTabRow`（玻璃材质、选中过渡、点到的项自动滚进视野）；画不了玻璃的设备、开着主题时用 [AppFilterChip]。
 */
@Composable
fun <K : Any> AppChipTabRow(
    options: List<K>,
    selected: K,
    onSelect: (K) -> Unit,
    label: (K) -> String,
    modifier: Modifier = Modifier,
    /** 胶囊底下的颜色（玻璃材质采它）。默认页面底色（有壁纸时透明，露出全局背景）；放在卡片里传卡片色。 */
    containerColor: Color = Color.Unspecified,
    /** 所在容器的左右内边距：整行伸到容器边缘，滚动渐隐落在边缘上。 */
    bleed: Dp = 0.dp,
    /** 重复点已选中项是否也回调 [onSelect]（排序靠它翻升 / 降序）。 */
    reselectable: Boolean = false,
) {
    if (options.isEmpty()) return
    // pageBackgroundColor 是 @Composable getter，先在组合里取出来再走 takeOrElse
    val fallback = pageBackgroundColor
    GlassChipTabRow(
        all = options,
        // 选中项不在列表里（数据刷新的间隙）时落到第一项
        selected = if (selected in options) selected else options.first(),
        onSelect = onSelect,
        label = label,
        containerColor = containerColor.takeOrElse { fallback },
        modifier = modifier.fillMaxWidth().bleed(bleed),
        reselectable = reselectable,
        multi = null,
    )
}

/** [AppChipTabRow] 的多选版：落在 [selected] 里的都高亮，点一项回调 [onToggle]，增删由宿主决定。 */
@Composable
fun <K : Any> AppMultiChipTabRow(
    options: List<K>,
    selected: Set<K>,
    onToggle: (K) -> Unit,
    label: (K) -> String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    bleed: Dp = 0.dp,
) {
    if (options.isEmpty()) return
    val fallback = pageBackgroundColor
    GlassChipTabRow(
        all = options,
        selected = options.first(),
        onSelect = onToggle,
        label = label,
        containerColor = containerColor.takeOrElse { fallback },
        modifier = modifier.fillMaxWidth().bleed(bleed),
        reselectable = true,
        multi = selected,
    )
}

/** [multi] 非 null 即多选，[selected] 不再参与。[all] 里重复的只显示一次。 */
@Composable
private fun <K : Any> GlassChipTabRow(
    all: List<K>,
    selected: K,
    onSelect: (K) -> Unit,
    label: (K) -> String,
    containerColor: Color,
    modifier: Modifier,
    reselectable: Boolean,
    multi: Set<K>?,
) {
    val options = all.distinct()
    // 有主题时选中的那颗是实色，玻璃材质染不成深色块，换普通胶囊
    if (!glassEffectsSupported || LocalSkinTone.current != null) return FilterChipRow(options, selected, onSelect, label, modifier, reselectable, multi)
    val labels = options.map(label)
    val items = remember(options, labels) { options.zip(labels) { key, text -> GlassChipTabItem(key, text) } }
    // 顶栏里采顶栏那层模糊；页面里自己垫一条底色——不采整页，页面采样源里也录着这排胶囊自己。
    // 有壁纸时底色是透明的，玻璃要盖住的底由壁纸采样源当父源垫进来，
    // 不然透明的采样层盖不住底下的正文，字会清清楚楚透上来。
    // 这条底色只录不画（sampleOnly）：它和后面的页面同色，画上屏只会盖掉上方兄弟（如搜索框）
    // 伸进这一行的投影，在胶囊行上沿切出一条硬线
    val toolbar = LocalGlassToolbarBackdrop.current
    val wallpaper = LocalWallpaperBackdrop.current
    val own = if (toolbar == null) rememberGlassBackdrop(parent = wallpaper.liveSource(), sampleOnly = true) else null
    // 排在后面的兄弟（列表里紧跟的卡片）会盖住选中胶囊向下伸出的投影，在卡片上沿切出硬线：
    // 抬一层，让这一行画在同一父布局的兄弟之上（LazyColumn 的 item 也是兄弟）。只改绘制顺序，没有额外开销
    Box(modifier.zIndex(1f)) {
        if (own != null) Box(Modifier.matchParentSize().glassBackdrop(own).background(containerColor))
        ChipTabRow(
            modifier = Modifier.fillMaxWidth(),
            items = items,
            selectedKey = selected,
            onSelectedKeyChange = { key -> options.firstOrNull { it == key }?.let(onSelect) },
            backdrop = toolbar ?: own!!,
            dark = LocalIsDarkTheme.current,
            reselectable = reselectable,
            selectedKeys = multi,
        )
    }
}

/** 普通胶囊的同款排布。 */
@Composable
private fun <K : Any> FilterChipRow(
    options: List<K>,
    selected: K,
    onSelect: (K) -> Unit,
    label: (K) -> String,
    modifier: Modifier,
    reselectable: Boolean,
    multi: Set<K>?,
) {
    val scroll = rememberScrollState()
    val places = remember(options.size) { arrayOfNulls<Rect>(options.size) }
    val side = with(LocalDensity.current) { 16.dp.toPx() }
    val at = if (multi == null) options.indexOf(selected) else -1
    var wide by remember { mutableIntStateOf(0) }
    var first by remember { mutableStateOf(true) }
    // 选中的在外面时滚进来，尽量放在中间；刚进来时直接在那儿
    LaunchedEffect(at, wide) {
        val place = places.getOrNull(at) ?: return@LaunchedEffect
        if (wide == 0) return@LaunchedEffect
        val to = (side + place.center.x - wide / 2f).roundToInt().coerceAtLeast(0)
        if (first) scroll.scrollTo(to) else scroll.animateScrollTo(to, spring(1f, 220f))
        first = false
    }
    Row(
        modifier.onSizeChanged { wide = it.width }.horizontalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { index, option ->
            AppFilterChip(
                modifier = Modifier.onPlaced { places[index] = it.boundsInParent() }, selected = multi?.contains(option) ?: (option == selected), onClick = { if (multi != null || reselectable || option != selected) onSelect(option) }, label = label(option), multi = multi != null)
        }
    }
}
