package io.github.dzhz.ui.demo

import io.github.dzhz.ui.lists.MessageRow
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.controls.AppIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.glass.GlassIconMenu
import io.github.dzhz.ui.glass.PageScaffold
import io.github.dzhz.ui.glass.toPaddingValues
import io.github.dzhz.ui.input.appCombinedClickable
import io.github.dzhz.ui.lists.SectionDivider
import io.github.dzhz.ui.overlay.AppDropdownMenu
import io.github.dzhz.ui.overlay.DialogButtons
import io.github.dzhz.ui.overlay.ElementSheet
import io.github.dzhz.ui.overlay.MenuMorph
import io.github.dzhz.ui.overlay.PreviewMenu
import io.github.dzhz.ui.overlay.Publish
import io.github.dzhz.ui.overlay.RoundDialog
import io.github.dzhz.ui.overlay.RoundSheet
import io.github.dzhz.ui.overlay.WelcomeVeil
import io.github.dzhz.ui.overlay.morphSource
import io.github.dzhz.ui.overlay.previewMenuAnchor
import io.github.dzhz.ui.overlay.rememberElementAnchor
import io.github.dzhz.ui.overlay.rememberMorphSharedText
import io.github.dzhz.ui.overlay.rememberMorphSource
import io.github.dzhz.ui.overlay.rememberPreviewMenu
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.theme.Corners
import io.github.dzhz.ui.theme.TextSizes

internal val OverlayDemos: List<Demo> = listOf(
    Demo("round-sheet", "底部面板", "Bottom sheet", DemoGroup.Overlay, full = true) { RoundSheetDemo() },
    Demo("element-sheet", "从元素长出来的面板", "Element sheet", DemoGroup.Overlay, full = true) { ElementSheetDemo() },
    Demo("round-dialog", "对话框", "Dialog", DemoGroup.Overlay, full = true) { RoundDialogDemo() },
    Demo("icon-menu", "按钮变菜单", "Icon menu", DemoGroup.Overlay, full = true) { IconMenuDemo() },
    Demo("dropdown-menu", "下拉菜单", "Dropdown menu", DemoGroup.Overlay, full = true) { DropdownMenuDemo() },
    Demo("preview-menu", "长按预览菜单", "Preview menu", DemoGroup.Overlay, full = true) { PreviewMenuDemo() },
    Demo("welcome-veil", "欢迎过场", "Welcome veil", DemoGroup.Overlay, full = true) { WelcomeVeilDemo() },
)

/** 占满整屏的演示：铺底色，让开系统栏，内容居中排一列。 */
@Composable
private fun OverlayStage(content: @Composable ColumnScope.() -> Unit) = Box(
    Modifier.fillMaxSize().background(DzhzTheme.colors.page).windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
) {
    Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(20.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally, content)
}

@Composable
private fun OverlayNote(text: String) =
    Text(text, color = DzhzTheme.colors.muted, fontSize = TextSizes.Small, textAlign = TextAlign.Center)

@Composable
private fun OverlayCard(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(ContinuousRoundedShape(Corners.Card)).background(LayerColors.card), content = content)

@Composable
private fun RoundSheetDemo() = OverlayStage {
    var choosing by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf(false) }
    var picked by remember { mutableIntStateOf(0) }
    val times = listOf(tr("准时", "At the time"), tr("提前 10 分钟", "10 minutes before"), tr("提前 1 小时", "1 hour before"))
    PillButton(tr("提醒时间：${times[picked]}", "Remind me: ${times[picked]}"), { choosing = true }, Modifier.fillMaxWidth(), primary = true)
    PillButton(tr("打开长内容", "Open a tall sheet"), { reading = true }, Modifier.fillMaxWidth())

    RoundSheet(choosing, { choosing = false }, tr("什么时候提醒", "When to remind"), tr("只影响这一条待办", "Applies to this to-do only")) {
        OverlayCard {
            times.forEachIndexed { i, time ->
                if (i > 0) SectionDivider(20.dp, 20.dp)
                Row(Modifier.fillMaxWidth().clickable { picked = i; choosing = false }.padding(horizontal = 20.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(time, Modifier.weight(1f), fontSize = TextSizes.Body)
                    if (i == picked) Icon(SoftIcons.Done.outline, null, Modifier.size(20.dp), tint = DzhzTheme.colors.accent)
                }
            }
        }
    }
    RoundSheet(reading, { reading = false }, tr("三天行程", "Three-day itinerary")) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            OverlayCard {
                for (i in 0 until 15) {
                    if (i > 0) SectionDivider(20.dp, 20.dp)
                    Text(tr("第 ${i / 5 + 1} 天 · 第 ${i % 5 + 1} 站", "Day ${i / 5 + 1} · Stop ${i % 5 + 1}"), Modifier.padding(horizontal = 20.dp, vertical = 17.dp), fontSize = TextSizes.Body)
                }
            }
        }
    }
}

@Composable
private fun ElementSheetDemo() = OverlayStage {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
        ElementTripCard(SoftIcons.Plane.outline, tr("去程航班", "Outbound flight"), tr("周五 14:35", "Fri 14:35"), Color(0xFF3478F6), Modifier.weight(1f))
        ElementTripCard(SoftIcons.Bed.outline, tr("湖边旅馆", "Lakeside inn"), tr("周五至周日", "Fri to Sun"), Color(0xFFB4632D), Modifier.weight(1f))
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
        ElementTripCard(SoftIcons.Landmark.outline, tr("美术馆", "Art museum"), tr("周六 10:00", "Sat 10:00"), Color(0xFF7A55C7), Modifier.weight(1f))
        ElementTripCard(SoftIcons.Tree.outline, tr("森林步道", "Forest trail"), tr("周日 09:00", "Sun 09:00"), Color(0xFF2E8B57), Modifier.weight(1f))
    }
    OverlayNote(tr("点一张卡片，它会长成面板。往下拖收回去。", "Tap a card and it grows into a sheet. Drag down to send it back."))
}

@Composable
private fun ElementTripCard(icon: ImageVector, name: String, time: String, color: Color, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    val anchor = rememberElementAnchor()
    val source = rememberMorphSource(anchor, pressedScale = 0.97f)
    source.Publish(cornerRadius = 22.dp, smoothCorners = true, containerColor = DzhzTheme.colors.page)
    val shared = rememberMorphSharedText(anchor)
    Column(
        modifier.morphSource(source) { open = true }.clip(ContinuousRoundedShape(22.dp)).background(color).padding(16.dp),
        Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, null, Modifier.padding(bottom = 18.dp).size(24.dp), tint = Color.White)
        Text(name, shared.modifier, color = Color.White, fontSize = TextSizes.Body, fontWeight = FontWeight.SemiBold, maxLines = 1, onTextLayout = shared.onTextLayout)
        Text(time, color = Color.White.copy(alpha = 0.8f), fontSize = TextSizes.Note, maxLines = 1)
    }
    ElementSheet(
        open, { open = false }, {}, anchor,
        headerBackground = { Box(Modifier.matchParentSize().background(color)) },
        header = {
            Column(Modifier.fillMaxWidth().padding(20.dp), Arrangement.spacedBy(6.dp)) {
                val title = rememberMorphSharedText()
                Text(name, title.modifier, color = Color.White, fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold, onTextLayout = title.onTextLayout)
                Text(time, color = Color.White.copy(alpha = 0.8f), fontSize = TextSizes.Small)
            }
        },
    ) {
        Text(tr("出发前一天会提醒你。确认单已经存好，没有网络也能打开。", "You will be reminded the day before. The confirmation is saved and opens offline."), fontSize = TextSizes.Body)
        PillButton(tr("知道了", "Got it"), { open = false }, Modifier.padding(top = 20.dp).fillMaxWidth(), primary = true)
    }
}

@Composable
private fun RoundDialogDemo() = OverlayStage {
    var leaving by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var deleted by remember { mutableIntStateOf(0) }
    var reading by remember { mutableStateOf(false) }
    val mail = rememberElementAnchor()
    val deleteText = tr("删除相册", "Delete album")
    // 行里是短标题，对话框里是全文：都有的字各自飞过去，多出来的淡入
    MessageRow(
        tr("观鲸团集合时间", "Whale watching meeting time"), tr("行程", "Trips"), tr("刚刚", "Now"), SoftIcons.Mail, Brights.Blue, { reading = true },
        Modifier.morphSource(mail, cornerRadius = 21.dp, smoothCorners = true), anchor = mail,
    )
    PillButton(tr("退出编辑", "Leave editor"), { leaving = true }, Modifier.fillMaxWidth())

    PillButton(deleteText, { deleting = true }, Modifier.fillMaxWidth(), danger = true, tonal = true)
    AppIconButton({ deleting = true }) { Icon(SoftIcons.Trash.outline, deleteText, Modifier.size(24.dp), tint = DzhzTheme.colors.danger) }
    OverlayNote(if (deleted == 0) tr("点哪颗，对话框就从哪颗长出来", "Each dialog grows out of the button you tap") else tr("删除过 $deleted 次", "Deleted $deleted times"))

    RoundDialog(
        reading, { reading = false }, tr("关于公布周末观鲸团集合时间的通知", "Notice: Whale watching meeting time this weekend"),
        tr("周六早上 9:40，3 号码头。", "Saturday 9:40, pier 3."), anchor = mail,
    ) { DialogButtons(tr("知道了", "Got it"), { reading = false }) }
    RoundDialog(leaving, { leaving = false }, tr("保存修改吗", "Save changes?"), tr("这篇日记还没有保存。", "This journal entry has not been saved.")) {
        DialogButtons(tr("保存", "Save"), { leaving = false }, cancel = tr("不保存", "Discard"), onCancel = { leaving = false })
    }
    RoundDialog(deleting, { deleting = false }, deleteText, tr("里面的 24 张照片会一并删除，删除后无法恢复。", "The 24 photos inside will also be deleted. This cannot be undone.")) {
        DialogButtons(tr("删除", "Delete"), { deleted++; deleting = false }, cancel = tr("取消", "Cancel"), onCancel = { deleting = false }, danger = true)
    }
}

private class OverlayFile(val name: String, val size: Int, val day: Int)

@Composable
private fun IconMenuDemo() {
    val all = listOf(
        OverlayFile(tr("行程表", "Itinerary"), 2, 3), OverlayFile(tr("酒店确认单", "Hotel confirmation"), 1, 2),
        OverlayFile(tr("旅行照片", "Trip photos"), 480, 1), OverlayFile(tr("账单汇总", "Expense summary"), 4, 4),
    )
    val sorts = listOf(tr("最近修改", "Last modified"), tr("名称", "Name"), tr("大小", "Size"))
    var open by remember { mutableStateOf(false) }
    var sort by remember { mutableIntStateOf(0) }
    var showSize by remember { mutableStateOf(true) }
    var cleared by remember { mutableStateOf(false) }
    val files = when {
        cleared -> emptyList<OverlayFile>()
        sort == 0 -> all.sortedBy { it.day }
        sort == 1 -> all.sortedBy { it.name }
        else -> all.sortedByDescending { it.size }
    }
    val sizeText = tr("显示大小", "Show size")
    val sortText = tr("排序方式", "Sort by")
    val restoreText = tr("恢复列表", "Restore list")
    val clearText = tr("清空列表", "Clear list")
    PageScaffold(
        tr("文件", "Files"),
        actions = {
            GlassIconMenu(open, { open = it }, icon = { Icon(SoftIcons.MoreVertical.outline, tr("更多", "More")) }) {
                check(sizeText, showSize) { showSize = !showSize }
                submenu(sortText, sorts[sort]) {
                    sorts.forEachIndexed { i, name -> option(name, selected = i == sort) { sort = i } }
                }
                divider()
                option(restoreText, enabled = cleared, icon = SoftIcons.Refresh.outline) { cleared = false }
                option(clearText, enabled = !cleared, icon = SoftIcons.Trash.outline, danger = true) { cleared = true }
            }
        },
    ) { page ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = page.toPaddingValues()) {
            items(files, key = { it.day }) { file ->
                Row(Modifier.animateItem().fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(file.name, Modifier.weight(1f), fontSize = TextSizes.Body)
                    if (showSize) Text("${file.size} MB", color = DzhzTheme.colors.muted, fontSize = TextSizes.Small)
                }
            }
        }
    }
}

@Composable
private fun DropdownMenuDemo() = OverlayStage {
    val ranges = listOf(tr("本周", "This week"), tr("本月", "This month"), tr("今年", "This year"))
    val groups = listOf(tr("按类别", "By category"), tr("按日期", "By date"), tr("按成员", "By member"))
    var range by remember { mutableIntStateOf(1) }
    var group by remember { mutableIntStateOf(0) }
    var copied by remember { mutableIntStateOf(0) }
    var rowOpen by remember { mutableStateOf(false) }
    var tabOpen by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OverlayCard {
            Row(Modifier.fillMaxWidth().clickable { rowOpen = true }.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("账单", "Bills"), Modifier.weight(1f), fontSize = TextSizes.Body)
                Text("${ranges[range]} · ${groups[group]}", color = DzhzTheme.colors.muted, fontSize = TextSizes.Small)
                Icon(SoftIcons.ExpandDown.outline, null, Modifier.size(20.dp), tint = DzhzTheme.colors.muted)
            }
        }
        val groupBy = tr("分组方式", "Group by")
        val copyTotal = tr("复制合计", "Copy total")
        AppDropdownMenu(rowOpen, { rowOpen = false }) {
            ranges.forEachIndexed { i, name -> option(name, selected = i == range) { range = i } }
            divider()
            submenu(groupBy, groups[group]) { groups.forEachIndexed { i, name -> option(name, selected = i == group) { group = i } } }
            option(copyTotal, icon = SoftIcons.Copy.outline) { copied++ }
        }
    }
    Box {
        PillButton(ranges[range], { tabOpen = true })
        AppDropdownMenu(tabOpen, { tabOpen = false }, morph = MenuMorph.FromTab) {
            ranges.forEachIndexed { i, name -> option(name, selected = i == range) { range = i } }
        }
    }
    OverlayNote(if (copied == 0) tr("整行从右侧展开，按钮从正下方展开", "The row opens from its right side, the button from below") else tr("复制过 $copied 次", "Copied $copied times"))
}

@Composable
private fun PreviewMenuDemo() = OverlayStage {
    var last by remember { mutableStateOf<String?>(null) }
    OverlayCard {
        LetterRow(tr("周末的计划", "Weekend plans"), tr("短信，原样抬起来", "A message, lifted as it is"), null) { last = it }
        SectionDivider(20.dp, 20.dp)
        LetterRow(
            tr("寄自海边的信", "A letter from the coast"), tr("长信，展开成预览", "A long letter, opened as a preview"),
            tr(
                "这里的风很大，早上能看到渔船出港。我们住的地方离灯塔不远，晚上灯光会扫过窗户。\n\n昨天沿着海边走了很久，捡到几枚贝壳，回去带给你。",
                "It is windy here, and the fishing boats leave early. We are staying near the lighthouse, and its light passes the window at night.\n\nYesterday we took a long walk along the shore and found a few shells to bring back for you.",
            ),
        ) { last = it }
    }
    OverlayNote(last?.let { tr("选了：$it", "Chosen: $it") } ?: tr("长按一条，或用鼠标右键", "Long-press a row, or right-click"))
}

@Composable
private fun LetterRow(title: String, note: String, body: String?, onPick: (String) -> Unit) {
    val menu = rememberPreviewMenu()
    val save = tr("下载", "Download")
    val share = tr("分享", "Share")
    val delete = tr("删除", "Delete")
    PreviewMenu(
        menu, containerColor = LayerColors.card, header = title,
        preview = if (body == null) null else ({
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) {
                Text(title, fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold)
                Text(body, fontSize = TextSizes.Body)
            }
        }),
    ) {
        option(save, icon = SoftIcons.Save.outline) { onPick(save) }
        option(share, icon = SoftIcons.Share.outline) { onPick(share) }
        divider()
        option(delete, icon = SoftIcons.Trash.outline, danger = true) { onPick(delete) }
    }
    Column(
        Modifier.previewMenuAnchor(menu).appCombinedClickable(onLongClick = menu::open) {}.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        Arrangement.spacedBy(4.dp),
    ) {
        Text(title, fontSize = TextSizes.Body, fontWeight = FontWeight.Medium)
        Text(note, color = DzhzTheme.colors.muted, fontSize = TextSizes.Note)
    }
}

@Composable
private fun WelcomeVeilDemo() {
    var show by remember { mutableStateOf(false) }
    var card by remember { mutableStateOf<Rect?>(null) }
    OverlayStage {
        Column(
            Modifier.fillMaxWidth().onGloballyPositioned { card = it.boundsInWindow() }.clip(ContinuousRoundedShape(Corners.Card))
                .background(LayerColors.card).padding(24.dp),
            Arrangement.spacedBy(6.dp),
        ) {
            Text(tr("手帐 3.0", "Journal 3.0"), fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold)
            Text(tr("过场结束时，光会收进这张卡片。", "The light folds into this card at the end."), color = DzhzTheme.colors.muted, fontSize = TextSizes.Small)
        }
        PillButton(tr("播放", "Play"), { show = true }, Modifier.fillMaxWidth(), primary = true)
    }
    WelcomeVeil(
        show, tr("手帐", "Journal"), "3.0",
        listOf(tr("照片和文字排在同一页", "Photos and words on one page"), tr("地图上能看到去过的地方", "See every place you have been")),
        onEntered = { show = false }, into = { card }, intoCorner = Corners.Card,
    )
}
