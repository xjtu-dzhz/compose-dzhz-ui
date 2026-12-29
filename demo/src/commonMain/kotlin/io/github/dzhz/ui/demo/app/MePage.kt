package io.github.dzhz.ui.demo.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.controls.AppSegmentedTabs
import io.github.dzhz.ui.controls.AppSlider
import io.github.dzhz.ui.controls.Avatar
import io.github.dzhz.ui.controls.IconTile
import io.github.dzhz.ui.controls.PillButton
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.SwatchRow
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.demo.tr
import io.github.dzhz.ui.effect.head
import io.github.dzhz.ui.glass.PageScaffold
import io.github.dzhz.ui.glass.live.GlassLightIntensity
import io.github.dzhz.ui.glass.rememberGlassTopAppBarScrollBehavior
import io.github.dzhz.ui.glass.rememberReportedLazyListState
import io.github.dzhz.ui.glass.tabContentPadding
import io.github.dzhz.ui.glass.toPaddingValues
import io.github.dzhz.ui.lists.ArrowPreference
import io.github.dzhz.ui.lists.PreferenceSpec
import io.github.dzhz.ui.lists.SettingsCard
import io.github.dzhz.ui.lists.SettingsIcon
import io.github.dzhz.ui.lists.SmallTitle
import io.github.dzhz.ui.lists.SwitchPreference
import io.github.dzhz.ui.nav.rememberZoomOrigin
import io.github.dzhz.ui.overlay.AppDropdownPreference
import io.github.dzhz.ui.overlay.DialogButtons
import io.github.dzhz.ui.overlay.RoundDialog
import io.github.dzhz.ui.surface.SolidCard
import io.github.dzhz.ui.surface.ContinuousRoundedShape
import io.github.dzhz.ui.theme.Brights
import io.github.dzhz.ui.theme.DzhzTheme
/** 我的：换颜色、换明暗、减弱动效，改了整个应用跟着变。 */
@Composable
internal fun MePage(look: ShowLook, push: (ShowRoute) -> Unit) {
    val bar = rememberGlassTopAppBarScrollBehavior()
    PageScaffold(tr("我的", "Me"), scrollBehavior = bar) { padding ->
        LazyColumn(Modifier.fillMaxSize(), rememberReportedLazyListState(), tabContentPadding(padding.toPaddingValues()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SolidCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), padding = PaddingValues(18.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(tr("林晚", "Lin Wan"), size = 60.dp)
                        Column(Modifier.weight(1f)) {
                            Text(tr("林晚", "Lin Wan"), style = DzhzTheme.type.title, fontWeight = FontWeight.SemiBold)
                            Text(tr("这趟走了 4 天，拍了 86 张", "4 days in, 86 photos"), color = DzhzTheme.colors.muted, style = DzhzTheme.type.small)
                        }
                    }
                }
            }
            item {
                SmallTitle(tr("主题色", "Colour"))
                SolidCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), padding = PaddingValues(14.dp)) { SwatchRow(Brights.all, look.seed, { look.seed = it }, onAuto = { look.seed = null }) }
            }
            item {
                SmallTitle(tr("外观", "Appearance"))
                AppSegmentedTabs(listOf(tr("跟随系统", "System"), tr("浅色", "Light"), tr("深色", "Dark")), look.night, { look.night = it })
                Spacer(Modifier.height(12.dp))
                SettingsCard {
                    AppDropdownPreference(tr("首页头图", "Home picture"), listOf(tr("傍晚", "Dusk"), tr("山里", "Hills"), tr("纯色", "Solid"), tr("不要图", "None")), look.head, { look.head = it }, startAction = { SettingsIcon(SoftIcons.Photo.duo, Brights.Rose) })
                    AppDropdownPreference(
                        tr("玻璃光效", "Glass lighting"),
                        listOf(tr("弱", "Weak"), tr("均衡", "Balanced"), tr("强", "Strong")),
                        look.glassLight.ordinal, { look.glassLight = GlassLightIntensity.entries[it] },
                        startAction = { SettingsIcon(SoftIcons.Sun.duo, Brights.Amber) },
                    )
                    SwitchPreference(tr("减弱动效", "Reduce motion"), look.calm, { look.calm = it }, summary = tr("去掉模糊和大幅移动", "Less blur and movement"), startAction = { SettingsIcon(SoftIcons.Spark.duo, Brights.Violet) })
                    AppDropdownPreference(tr("语言", "Language"), listOf("简体中文", "English"), if (look.english) 1 else 0, { look.english = it == 1 }, startAction = { SettingsIcon(SoftIcons.Settings.duo, Brights.Blue) })
                }
            }
            item {
                SmallTitle(tr("关于", "About"))
                SettingsCard {
                    val zoom = rememberZoomOrigin(ContinuousRoundedShape(PreferenceSpec.cardCorner), fill = DzhzTheme.colors.card)
                    val to = ShowRoute.About
                    ArrowPreference(
                        tr("设计准则", "Design notes"), { zoom.open(to) { push(to) } }, zoom.modifier,
                        summary = tr("为什么长这样", "Why it looks this way"),
                        startAction = { SettingsIcon(SoftIcons.Idea.duo, Brights.Amber) },
                    )
                }
            }
        }
    }
}

/** 设计准则：每条一句话，下面放一个能试的例子。 */
@Composable
internal fun AboutPage(onBack: () -> Unit) {
    val bar = rememberGlassTopAppBarScrollBehavior()
    PageScaffold(tr("设计准则", "Design notes"), onBack = onBack, scrollBehavior = bar) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(), rememberReportedLazyListState(), PaddingValues(start = 16.dp, end = 16.dp, top = padding.top + 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Rule(tr("能点的才有光", "Only what responds has light"), tr("手指按到哪里，光就从哪里漫开。没有光的地方就是用来看的。", "Light spreads from your fingertip. Anything without it is there to be read.")) {
                    var n by remember { mutableIntStateOf(0) }
                    PillButton(if (n == 0) tr("按住试试", "Press and hold") else tr("按了 $n 次", "Pressed $n times"), { n++ }, Modifier.fillMaxWidth(), primary = true)
                }
            }
            item {
                Rule(tr("选中是一块滑过去的底", "Selection slides"), tr("几个里选一个时，底色从旧的滑到新的，手指也能直接拖着它走。", "The highlight travels from the old choice to the new one, and you can drag it yourself.")) {
                    var at by remember { mutableIntStateOf(0) }
                    AppSegmentedTabs(listOf(tr("早", "Morning"), tr("中", "Noon"), tr("晚", "Evening")), at, { at = it }, embedded = true)
                }
            }
            item {
                Rule(tr("同一个东西只画一份", "One thing, drawn once"), tr("按钮变菜单、卡片变页面，从头到尾是同一块在变，不是两张图叠着淡。", "A button becomes its menu and a card becomes its page. Nothing is cross-faded.")) {
                    var open by remember { mutableStateOf(false) }
                    PillButton(tr("让它变成对话框", "Turn into a dialog"), { open = true }, Modifier.fillMaxWidth())
                    RoundDialog(open, { open = false }, tr("就是刚才那颗按钮", "Still the same button"), tr("关掉时会缩回原处。", "It shrinks back when you close it.")) { DialogButtons(tr("收回去", "Close"), { open = false }) }
                }
            }
            item {
                Rule(tr("快慢都跟手", "Follows at any speed"), tr("阻力只看拖了多远，不看拖了多快；松手后稳稳停住。", "Resistance depends on distance, never on speed. It settles without bouncing about.")) {
                    var v by remember { mutableFloatStateOf(0.4f) }
                    AppSlider(v, { v = it })
                }
            }
            item {
                Rule(tr("圆的是人，圆角方的是东西", "Round for people, rounded squares for things"), tr("看一眼形状，就知道那是谁还是什么。", "The shape alone tells you which is which.")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(tr("林晚", "Lin Wan")); Avatar("Theo"); IconTile(SoftIcons.Ticket.duo, Brights.Amber); IconTile(SoftIcons.Bus.duo, Brights.Teal)
                    }
                }
            }
        }
    }
}

@Composable
private fun Rule(title: String, note: String, sample: @Composable () -> Unit) = SolidCard(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = DzhzTheme.type.title, fontWeight = FontWeight.SemiBold)
        Text(note, color = DzhzTheme.colors.muted, style = DzhzTheme.type.small)
        Spacer(Modifier.height(6.dp))
        sample()
    }
}
