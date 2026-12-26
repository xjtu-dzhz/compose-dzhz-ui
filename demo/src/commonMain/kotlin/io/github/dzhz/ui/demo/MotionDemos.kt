package io.github.dzhz.ui.demo

import io.github.dzhz.ui.theme.DzhzTheme
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.Text
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.AppFilterChip
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.controls.Switch
import io.github.dzhz.ui.effect.BlurRevealText
import io.github.dzhz.ui.effect.PrivacyGroup
import io.github.dzhz.ui.effect.PrivacyKind
import io.github.dzhz.ui.effect.PrivacyVeilPrefs
import io.github.dzhz.ui.effect.PrivateContent
import io.github.dzhz.ui.effect.StreamingText
import io.github.dzhz.ui.effect.blurReveal
import io.github.dzhz.ui.effect.rememberLine
import io.github.dzhz.ui.effect.rememberRevealQueue
import io.github.dzhz.ui.motion.AppDrillContent
import io.github.dzhz.ui.motion.AppSwitchContent
import io.github.dzhz.ui.motion.RollText
import io.github.dzhz.ui.motion.RollingNumberText
import io.github.dzhz.ui.motion.SkeletonBlock
import io.github.dzhz.ui.motion.SoftAppear
import io.github.dzhz.ui.motion.SoftSwap
import io.github.dzhz.ui.motion.StepSwap
import io.github.dzhz.ui.surface.LayerColors
import io.github.dzhz.ui.surface.SolidCard
import io.github.dzhz.ui.theme.TextSizes
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

internal val MotionDemos: List<Demo> = listOf(
    Demo("soft-swap", "由糊变清", "Soft swap", DemoGroup.Motion) { SoftSwapDemo() },
    Demo("step-swap", "上一步、下一步", "Step swap", DemoGroup.Motion) { StepSwapDemo() },
    Demo("switch-content", "整块换内容", "Switch content", DemoGroup.Motion) { SwitchContentDemo() },
    Demo("roll-text", "数字滚动", "Rolling text", DemoGroup.Motion) { RollTextDemo() },
    Demo("shared-element", "卡片到详情", "Shared element", DemoGroup.Motion, full = true) { SharedElementDemo() },
    Demo("streaming-text", "逐字出现", "Streaming text", DemoGroup.Motion) { StreamingTextDemo() },
    Demo("privacy-veil", "隐私遮罩", "Privacy veil", DemoGroup.Motion) { PrivacyVeilDemo() },
    Demo("card-light", "卡片光影", "Card light", DemoGroup.Motion) { CardLightDemo() },
    Demo("speed-blur", "快滑模糊", "Speed blur", DemoGroup.Motion, full = true) { SpeedBlurDemo() },
    Demo("mesh-background", "网格渐变", "Mesh background", DemoGroup.Motion) { MeshBackgroundDemo() },
    Demo("silk-light", "流光", "Silk light", DemoGroup.Motion, full = true) { SilkLightDemo() },
    Demo("theme-reveal", "明暗切换", "Theme reveal", DemoGroup.Motion, full = true) { ThemeRevealDemo() },
)

/** 一行：左边名字，右边内容。 */
@Composable
private fun LabelRow(label: String, content: @Composable () -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(label, color = DzhzTheme.colors.muted)
        content()
    }

// ══════ 由糊变清 ══════

@Composable
private fun SoftSwapDemo() = DemoColumn {
    val steps = listOf(tr("正在上传 3 张照片", "Uploading 3 photos"), tr("正在整理", "Sorting them"), tr("已经存进相册", "Saved to your album"))
    var at by remember { mutableIntStateOf(0) }
    val ready = at == steps.lastIndex
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        SoftSwap(at, Modifier.fillMaxWidth(), Alignment.CenterStart) { Text(steps[it], fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold) }
        SoftSwap(ready, Modifier.fillMaxWidth().padding(top = 12.dp), Alignment.CenterStart) { shown ->
            if (shown) Text(tr("海边的周末，共 48 张", "Weekend by the sea, 48 in total"), color = DzhzTheme.colors.muted)
            else SkeletonBlock(Modifier.fillMaxWidth().height(20.dp), cornerRadius = 6.dp)
        }
        SoftAppear(ready) { Text(tr("可以分享给家人了", "Ready to share with family"), Modifier.padding(top = 12.dp), color = DzhzTheme.colors.accent) }
    }
    PillButton(if (ready) tr("再来一次", "Start over") else tr("下一步", "Next"), { at = (at + 1) % steps.size }, Modifier.fillMaxWidth(), primary = true)
}

// ══════ 上一步、下一步 ══════

@Composable
private fun StepSwapDemo() = DemoColumn {
    val places = listOf(tr("海边", "Seaside"), tr("山里", "Mountains"), tr("老城", "Old town"))
    var step by remember { mutableIntStateOf(0) }
    var forward by remember { mutableStateOf(true) }
    var place by remember { mutableIntStateOf(0) }
    var nights by remember { mutableIntStateOf(2) }
    fun go(to: Int) { forward = to > step; step = to }

    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        StepSwap(step, Modifier.fillMaxWidth(), forward = forward, previous = (step - 1).takeIf { it >= 0 }, onBack = { go(step - 1) }) { shown ->
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
                when (shown) {
                    0 -> {
                        StepTitle(tr("想去哪儿", "Where to?"))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { places.forEachIndexed { i, name -> AppFilterChip(place == i, { place = i }, name) } }
                    }
                    1 -> {
                        StepTitle(tr("住几晚", "How many nights?"))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (n in 1..4) AppFilterChip(nights == n, { nights = n }, "$n") }
                        Text(tr("周末房价会高一些。", "Weekend rates are a little higher."), color = DzhzTheme.colors.muted)
                    }
                    else -> {
                        StepTitle(tr("看一眼", "Check it over"))
                        LabelRow(tr("地点", "Place")) { Text(places[place]) }
                        LabelRow(tr("晚数", "Nights")) { Text("$nights") }
                        LabelRow(tr("预计花费", "Estimate")) { Text(tr("¥${nights * 420}", "$${nights * 60}")) }
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        PillButton(tr("上一步", "Back"), { go(step - 1) }, Modifier.weight(1f), enabled = step > 0)
        PillButton(if (step < 2) tr("下一步", "Next") else tr("重填", "Start over"), { go(if (step < 2) step + 1 else 0) }, Modifier.weight(1f), primary = true)
    }
    Text(tr("第二步起可以在卡片上往右滑回去", "From step two on, swipe right on the card to go back"), color = DzhzTheme.colors.muted, fontSize = TextSizes.Note)
}

@Composable
private fun StepTitle(text: String) = Text(text, fontSize = TextSizes.Title, fontWeight = FontWeight.SemiBold)

// ══════ 整块换内容 ══════

@Composable
private fun SwitchContentDemo() = DemoColumn {
    var tab by remember { mutableIntStateOf(0) }
    val lists = listOf(
        listOf(tr("买牛奶", "Buy milk"), tr("取快递", "Pick up the parcel"), tr("交水费", "Pay the water bill")),
        listOf(tr("订周末的票", "Book weekend tickets"), tr("洗车", "Wash the car")),
        listOf(tr("修好台灯", "Fix the desk lamp"), tr("还书", "Return the books"), tr("理发", "Get a haircut"), tr("给猫打疫苗", "Vaccinate the cat")),
    )
    AppSegmentedTabs(listOf(tr("今天", "Today"), tr("以后", "Later"), tr("完成", "Done")), tab, { tab = it }, compact = true)
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        AppSwitchContent(tab, Modifier.fillMaxWidth(), indexOf = { it }) { shown ->
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) { for (text in lists[shown]) Text(text) }
        }
    }
    FolderCard()
}

/** 一层层点进去的文件夹。 */
@Composable
private fun FolderCard() {
    val photos = tr("照片", "Photos")
    val papers = tr("票据", "Receipts")
    val summer = tr("夏天", "Summer")
    val folders = mapOf(
        "" to listOf(photos, papers),
        photos to listOf(summer, tr("猫", "Cat")),
        papers to listOf(tr("房租", "Rent"), tr("保修卡", "Warranty")),
        summer to listOf(tr("灯塔", "Lighthouse"), tr("日落", "Sunset"), tr("野餐", "Picnic")),
    )
    var path by remember(photos) { mutableStateOf(emptyList<String>()) }
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        AppDrillContent(path, depthOf = { it.size }, Modifier.fillMaxWidth()) { here ->
            // 上一层要被盖住，每层自己有底
            Column(Modifier.fillMaxWidth().background(LayerColors.card)) {
                LabelRow(here.lastOrNull() ?: tr("全部文件", "All files")) {
                    if (here.isNotEmpty()) Text(tr("返回上一层", "Up one level"), Modifier.clickable { path = here.dropLast(1) }, color = DzhzTheme.colors.accent)
                }
                for (name in folders[here.lastOrNull() ?: ""].orEmpty()) {
                    val inside = name in folders
                    Row(
                        Modifier.fillMaxWidth().then(if (inside) Modifier.clickable { path = here + name } else Modifier).heightIn(min = 44.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                    ) {
                        Icon(if (inside) Icons.Default.Folder else Icons.Default.Description, null, Modifier.size(20.dp), tint = DzhzTheme.colors.muted)
                        Text(name)
                    }
                }
            }
        }
    }
}

// ══════ 数字滚动 ══════

@Composable
private fun RollTextDemo() = DemoColumn {
    var month by remember { mutableIntStateOf(2026 * 12 + 8) }
    var likes by remember { mutableIntStateOf(97) }
    var percent by remember { mutableIntStateOf(100) }
    var balance by remember { mutableDoubleStateOf(128.5) }
    LaunchedEffect(percent) { if (percent < 100) { delay(70); percent++ } }
    val sign = tr("¥", "$")

    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        RollText(tr("${month / 12} 年 ${month % 12 + 1} 月", "${month % 12 + 1} / ${month / 12}"), fontSize = TextSizes.Large, fontWeight = FontWeight.Bold)
        LabelRow(tr("喜欢", "Likes")) { RollText(tr("$likes 人", "$likes people")) }
        LabelRow(tr("下载", "Download")) { RollText("$percent%", rollLast = false) }
        LabelRow(tr("余额", "Balance")) { RollingNumberText(balance, { sign + twoDecimals(it) }) }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        PillButton(tr("上个月", "Previous"), { month-- }, Modifier.weight(1f))
        PillButton(tr("下个月", "Next"), { month++ }, Modifier.weight(1f))
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        PillButton(tr("喜欢", "Like"), { likes++ }, Modifier.weight(1f))
        PillButton(tr("下载", "Download"), { percent = 0 }, Modifier.weight(1f), enabled = percent == 100)
        PillButton(tr("充值", "Top up"), { balance += 50.0 }, Modifier.weight(1f))
    }
}

private fun twoDecimals(value: Float): String {
    val cents = (value * 100).roundToInt()
    return "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"
}

// ══════ 逐字出现 ══════

@Composable
private fun StreamingTextDemo() = DemoColumn {
    var round by remember { mutableIntStateOf(0) }
    val greetings = listOf(tr("早上好，今天适合出门。", "Good morning. A fine day to be out."), tr("晚上好，忙完了就歇一会儿。", "Good evening. Take a break when you're done."))
    val states = listOf(tr("正在查周末的天气…", "Checking the weekend weather…"), tr("正在比较三条路线…", "Comparing three routes…"))
    val answer = tr(
        "周六上午坐九点四十的船过去，先看灯塔，再沿着海边的步道走到码头吃饭。下午可能有阵雨，带把伞；傍晚云会散开，六点左右正好看日落。",
        "Take the 9:40 ferry on Saturday, see the lighthouse first, then follow the coast path to the pier for lunch. Showers are likely in the afternoon, so bring an umbrella. The clouds clear by evening, just in time for the sunset around six.",
    )
    SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
        BlurRevealText(greetings[round % 2], style = DzhzTheme.type.title)
        StreamingText(states[round % 2], Modifier.padding(top = 12.dp), color = DzhzTheme.colors.muted)
        Box(Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 150.dp)) { key(round) { GrowingAnswer(answer) } }
    }
    PillButton(tr("再来一遍", "Play again"), { round++ }, Modifier.fillMaxWidth(), primary = true)
}

/** 装作一段段收到的回答。 */
@Composable
private fun GrowingAnswer(full: String) {
    var received by remember { mutableIntStateOf(0) }
    LaunchedEffect(full) { while (received < full.length) { delay(120); received = minOf(received + 7, full.length) } }
    val queue = rememberRevealQueue(active = received < full.length)
    val line = queue.rememberLine(0)
    Text(full.take(received), Modifier.fillMaxWidth().blurReveal(line), onTextLayout = line::onTextLayout)
}

// ══════ 隐私遮罩 ══════

private val Amounts = PrivacyKind("demo_amounts")

@Composable
private fun PrivacyVeilDemo() = DemoColumn {
    // 开关默认是关的，演示里先打开
    remember { PrivacyVeilPrefs.setHides(Amounts, true) }
    var round by remember { mutableIntStateOf(0) }
    val on = PrivacyVeilPrefs.hides(Amounts)
    val rows = listOf(tr("工资", "Salary") to tr("¥12,800.00", "$3,200.00"), tr("房租", "Rent") to tr("¥3,200.00", "$1,150.00"), tr("买菜", "Groceries") to tr("¥486.30", "$212.40"))
    val balance = tr("余额", "Balance")
    key(round) {
        SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
            Text(balance, color = DzhzTheme.colors.muted)
            PrivateContent(Amounts, balance, Modifier.padding(top = 4.dp)) {
                Text(tr("¥9,113.70", "$1,837.60"), fontSize = TextSizes.Large, fontWeight = FontWeight.Bold)
            }
        }
    }
    key(round) {
        PrivacyGroup {
            SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(18.dp)) {
                for ((name, amount) in rows) LabelRow(name) { PrivateContent(Amounts, name) { Text(amount) } }
            }
        }
    }
    LabelRow(tr("隐藏金额", "Hide amounts")) { Switch(on, { PrivacyVeilPrefs.setHides(Amounts, it); round++ }) }
    PillButton(tr("重新遮住", "Cover again"), { round++ }, Modifier.fillMaxWidth(), enabled = on)
}
