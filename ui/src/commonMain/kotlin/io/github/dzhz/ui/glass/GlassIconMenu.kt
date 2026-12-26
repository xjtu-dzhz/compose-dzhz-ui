package io.github.dzhz.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.glass.live.GlassTopAppBarButtonDefaults
import io.github.dzhz.ui.glass.live.LocalGlassDarkTheme
import io.github.dzhz.ui.glass.live.LocalGlassToolbarBackdrop
import io.github.dzhz.ui.glass.live.ProvideGlassContent
import io.github.dzhz.ui.glass.menu.GlassMenuItem
import io.github.dzhz.ui.glass.menu.GlassMenuPlacement
import io.github.dzhz.ui.glass.menu.Menu
import io.github.dzhz.ui.glass.menu.glassMenuAnchor
import io.github.dzhz.ui.glass.menu.rememberGlassMenuAnchor
import io.github.dzhz.ui.overlay.LocalElementAnchor
import io.github.dzhz.ui.overlay.elementAnchor
import io.github.dzhz.ui.theme.LocalIsDarkTheme

/**
 * 玻璃菜单项模型，画的时候翻成 `GlassMenuItem`。
 * 两级为限——[Submenu] 的 children 里再放 [Submenu] 会超出玻璃的两级约束，深层子菜单会退化成不可点的叶子项。
 */
sealed interface GlassMenuEntry {
    /**
     * 普通菜单项；[selected] 是「当前这一项被选中」的单选态，[enabled] 为 false 时不可点。
     * [checked] 非空是多选项，点了不收起菜单。
     */
    data class Option(
        val text: String,
        val selected: Boolean = false,
        val enabled: Boolean = true,
        val icon: ImageVector? = null,
        val checked: Boolean? = null,
        /** 第二行小字；玻璃菜单只有一行，拼在标题后面。 */
        val note: String? = null,
        /** 删除这类：字和图标都是红的。 */
        val danger: Boolean = false,
        val onClick: () -> Unit,
    ) : GlassMenuEntry

    /** 二级菜单；[summary] 是标题右侧的补充说明（如当前选中值），玻璃没有 summary 槽，会拼进标题。 */
    data class Submenu(
        val title: String,
        val summary: String?,
        val children: List<GlassMenuEntry>,
        val icon: ImageVector? = null,
    ) : GlassMenuEntry

    /** 分隔线；落到下一项的 dividerBefore 上，末尾的分隔线不画。 */
    data object Divider : GlassMenuEntry

    /** 只看不点的，见 `DropdownScope`。 */
    @Immutable
    class Read internal constructor(internal val content: @Composable () -> Unit) : GlassMenuEntry
}

/** DSL 标记：内容块里只能用 [GlassMenuScope] 的成员，不会串到外层的同名函数。 */
@DslMarker
annotation class GlassMenuDsl

/** [GlassIconMenu] 的内容构造器。 */
@GlassMenuDsl
open class GlassMenuScope internal constructor() {
    internal val entries = mutableListOf<GlassMenuEntry>()

    /** 普通菜单项。[note] 是第二行小字，[danger] 给删除这类。 */
    fun option(
        text: String,
        selected: Boolean = false,
        enabled: Boolean = true,
        icon: ImageVector? = null,
        note: String? = null,
        danger: Boolean = false,
        onClick: () -> Unit,
    ) {
        entries += GlassMenuEntry.Option(
            text = text,
            selected = selected,
            enabled = enabled,
            icon = icon,
            note = note,
            danger = danger,
            onClick = onClick,
        )
    }

    /** 多选项，点了不收起菜单；只放在一级菜单里。 */
    fun check(text: String, checked: Boolean, icon: ImageVector? = null, note: String? = null, enabled: Boolean = true, onClick: () -> Unit) {
        entries += GlassMenuEntry.Option(text = text, enabled = enabled, icon = icon, checked = checked, note = note, onClick = onClick)
    }

    /** 二级菜单，最多两级。[summary] 非空时和 [title] 一起显示。 */
    fun submenu(
        title: String,
        summary: String? = null,
        icon: ImageVector? = null,
        content: GlassMenuScope.() -> Unit,
    ) {
        val child = GlassMenuScope()
        child.content()
        entries += GlassMenuEntry.Submenu(
            title = title,
            summary = summary,
            children = child.entries.toList(),
            icon = icon,
        )
    }

    /** 分隔线。 */
    fun divider() {
        entries += GlassMenuEntry.Divider
    }
}

private val GlassMenuEntry.Option.label: String get() = if (note.isNullOrBlank()) text else "$text · $note"

/** 二级菜单在单行文字里的写法：有 summary 时拼成「标题 · 说明」。 */
internal val GlassMenuEntry.Submenu.label: String
    get() = if (summary.isNullOrBlank()) title else "$title · $summary"

/**
 * 按当前组合重建 DSL 条目：`content` 每次重组都重新执行，选中态、禁用态跟着状态走。
 */
@Composable
internal fun rememberGlassMenuEntries(content: GlassMenuScope.() -> Unit): List<GlassMenuEntry> {
    val scope = remember { GlassMenuScope() }
    scope.entries.clear()
    scope.content()
    return scope.entries.toList()
}

/**
 * 顶栏右上角图标按钮 + 它弹出的菜单：按钮是自己的顶栏圆钮（[GlassToolbarActionButton]），菜单是玻璃
 * 自带组件（材质、两级子菜单都在那边）。菜单的窗口采样源由窗口根部的 `ProvideGlassMenuBackdrop` 提供，
 * 没有时菜单退回不透明的实色面板。
 *
 * 按钮本身变成菜单（[GlassMenuPlacement.FromElement]）：面板画在和按钮同一个窗口的根部覆盖层里
 * （OverlayHost），从圆钮长出来、图标由面板带着走。圆钮在 [LocalElementAnchor] 下把自己的
 * 玻璃外观（采样源、材质、投影、形状、图标、按压形变）交给锚点，变形落在按钮上的那一端由覆盖层照它画；
 * 变形期间真按钮藏起来（[elementAnchor]），打开、收起落定各硬切一次，同一窗口同一帧，不交叉淡化。
 *
 * @param expanded 菜单是否展开
 * @param onExpandedChange 请求展开 / 收起
 * @param icon 触发按钮里的图标
 * @param content 菜单项，见 [GlassMenuScope]
 */
@Composable
fun GlassIconMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    content: GlassMenuScope.() -> Unit,
) {
    // 锚点把按钮的位置交给菜单：滚动后也跟着按钮走
    val anchor = rememberGlassMenuAnchor()
    val items = rememberGlassMenuEntries(content).toGlassMenuItems()

    // 圆钮把自己的外观交给锚点（GlassTopAppBarButton 读 LocalElementAnchor）；被菜单接手时整颗藏起来
    CompositionLocalProvider(LocalElementAnchor provides anchor.element) {
        GlassToolbarActionButton(
            onClick = { anchor.open { onExpandedChange(true) } },
            modifier = modifier.glassMenuAnchor(anchor).elementAnchor(anchor.element),
        ) { icon() }
    }

    // 菜单跟应用的深浅色模式走，不跟系统：和顶栏按钮同一套口径。
    CompositionLocalProvider(LocalGlassDarkTheme provides LocalIsDarkTheme.current) {
        Menu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            items = items,
            onItemClick = { item ->
                // 先收起再执行：菜单项自己的 onclick 里不用再写关闭；多选项留着菜单
                if (item.checked == null) onExpandedChange(false)
                item.value.invoke()
            },
            anchor = anchor,
            placement = GlassMenuPlacement.FromElement,
            // 圆钮的触控区是 48dp、可见圆 40dp：内缩 4dp，面板从看得见的那颗圆长出来。
            // 圆钮报告了自己的可见表面时以它为准，这里只是兜底按钮（没交外观）的估计。
            anchorInset = DpOffset(4.dp, 4.dp),
            // 圆钮交出了外观时图标用它的内容拷贝；这里是兜底按钮的图标
            trigger = { ToolbarButtonContent(icon) },
        )
    }
}

/** 变形时面板带着走的图标：用和圆钮里一样的内容色，和真按钮看起来是同一颗。 */
@Composable
private fun ToolbarButtonContent(icon: @Composable () -> Unit) {
    if (LocalGlassToolbarBackdrop.current == null) return icon()
    val style = GlassTopAppBarButtonDefaults.style()
    ProvideGlassContent(color = style.contentColor, textStyle = style.textStyle, content = icon)
}

/** DSL 条目 → 玻璃菜单项，value 就是点击时要执行的动作。玻璃只有两级，[nested] 里再放二级的只留字、点不动。 */
internal fun List<GlassMenuEntry>.toGlassMenuItems(nested: Boolean = false): List<GlassMenuItem<() -> Unit>> {
    val items = mutableListOf<GlassMenuItem<() -> Unit>>()
    // 分隔线记给下一项；玻璃的 Divider 是「下一项的 dividerBefore」
    var dividerBefore = false
    forEach { entry ->
        when (entry) {
            is GlassMenuEntry.Option -> {
                items += GlassMenuItem(
                    value = entry.onClick,
                    text = entry.label,
                    icon = entry.icon,
                    selected = entry.selected,
                    enabled = entry.enabled,
                    checked = entry.checked,
                    danger = entry.danger,
                    dividerBefore = dividerBefore,
                )
                dividerBefore = false
            }

            is GlassMenuEntry.Submenu -> {
                items += GlassMenuItem(
                    value = {},
                    text = entry.label,
                    icon = entry.icon,
                    enabled = !nested,
                    dividerBefore = dividerBefore,
                    children = if (nested) emptyList() else entry.children.toGlassMenuItems(nested = true),
                )
                dividerBefore = false
            }

            GlassMenuEntry.Divider -> dividerBefore = true

            is GlassMenuEntry.Read -> Unit
        }
    }
    return items
}
