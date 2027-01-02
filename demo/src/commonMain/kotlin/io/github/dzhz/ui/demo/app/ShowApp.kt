package io.github.dzhz.ui.demo.app

import io.github.dzhz.ui.glass.live.GlassLightIntensity
import io.github.dzhz.ui.glass.live.LocalGlassLightIntensity
import io.github.dzhz.ui.glass.live.glassEffectsSupported
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.dzhz.ui.adaptive.LocalIsWideLayout
import io.github.dzhz.ui.controls.FloatingTool
import io.github.dzhz.ui.controls.FloatingTools
import io.github.dzhz.ui.controls.Icon
import io.github.dzhz.ui.controls.SoftIcon
import io.github.dzhz.ui.controls.SoftIcons
import io.github.dzhz.ui.controls.Text
import io.github.dzhz.ui.demo.AllDemos
import io.github.dzhz.ui.demo.Demo
import io.github.dzhz.ui.demo.DemoLocale
import io.github.dzhz.ui.demo.DemoStage
import io.github.dzhz.ui.demo.tr
import io.github.dzhz.ui.glass.GlassBottomTabs
import io.github.dzhz.ui.glass.GlassSideBar
import io.github.dzhz.ui.glass.GlassSideBarWidth
import io.github.dzhz.ui.glass.GlassTab
import io.github.dzhz.ui.glass.GlassWindow
import io.github.dzhz.ui.glass.LocalGlassBarBackdrop
import io.github.dzhz.ui.glass.LocalTabBottomPadding
import io.github.dzhz.ui.glass.LocalTabRoot
import io.github.dzhz.ui.glass.PageScaffold
import io.github.dzhz.ui.glass.rememberGlassPageBackdrop
import io.github.dzhz.ui.glass.toPaddingValues
import io.github.dzhz.ui.motion.LocalReducedEffects
import io.github.dzhz.ui.nav.ColdCardWarmupOverlay
import io.github.dzhz.ui.nav.ExpandOrigins
import io.github.dzhz.ui.nav.LocalWarmupCardRegistry
import io.github.dzhz.ui.nav.PageHost
import io.github.dzhz.ui.nav.PageRoute
import io.github.dzhz.ui.nav.WarmupCardRegistry
import io.github.dzhz.ui.nav.page
import io.github.dzhz.ui.nav.pageStackOf
import io.github.dzhz.ui.nav.rootPage
import io.github.dzhz.ui.overlay.rememberElementAnchor
import io.github.dzhz.ui.page.SideDock
import io.github.dzhz.ui.page.SinkingDock
import io.github.dzhz.ui.page.TabPageHost
import io.github.dzhz.ui.page.dockBody
import io.github.dzhz.ui.page.rememberDockState
import io.github.dzhz.ui.page.sideDockInsets
import io.github.dzhz.ui.platform.LocalMemoryPressure
import io.github.dzhz.ui.platform.LocalWindowCornerRadiusPx
import io.github.dzhz.ui.theme.DzhzTheme
import kotlinx.coroutines.flow.first
/** 展示应用里能改的外观，改了马上生效。 */
@Stable
internal class ShowLook(english: Boolean) {
    var english by mutableStateOf(english)

    /** 主题色；null 是库的默认色。 */
    var seed by mutableStateOf<Color?>(null)

    /** 0 跟随系统，1 浅色，2 深色。 */
    var night by mutableIntStateOf(0)

    /** 减弱动效。 */
    var calm by mutableStateOf(false)

    var glassLight by mutableStateOf(GlassLightIntensity.Weak)

    /** 首页头图，见 [ShowHeads]。 */
    var head by mutableIntStateOf(0)
}

internal sealed class ShowRoute(override val id: String) : PageRoute {
    data object Root : ShowRoute("show")
    // 与 CardFace.key 一致，沿用卡片板在松手时登记的起点和按压尺寸。
    data class Face(val key: String) : ShowRoute(key)
    data class Place(val index: Int) : ShowRoute("show/place/$index")
    data class Part(val demo: String) : ShowRoute("show/part/$demo")
    data object About : ShowRoute("show/about")
}

internal class ColdCardWarmupConfig(
    val active: () -> Boolean,
    val fastWarm: () -> Boolean,
    val realNav: Boolean,
    val onStepDrawn: () -> Unit,
    val onFinished: () -> Unit,
)

internal val LocalColdCardWarmup = staticCompositionLocalOf<ColdCardWarmupConfig?> { null }

/** 仅开屏遮罩内预加载真实详情与转场管线的独立开关入口。 */
@Composable
fun WithColdCardWarmup(
    active: () -> Boolean,
    fastWarm: () -> Boolean = { false },
    realNav: Boolean = false,
    onStepDrawn: () -> Unit = {},
    onFinished: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val cfg = remember(active, fastWarm, realNav, onStepDrawn, onFinished) {
        ColdCardWarmupConfig(active, fastWarm, realNav, onStepDrawn, onFinished)
    }
    CompositionLocalProvider(LocalColdCardWarmup provides cfg, content = content)
}

/** 装成应用时的样子：四个页面，把库里的控件放在真实的用途里；「探索」里能单独打开每一个。 */
@Composable
fun ShowApp(english: Boolean, dark: Boolean = isSystemInDarkTheme(), dynamicColor: Boolean = false) {
    val look = remember { ShowLook(english) }
    DzhzTheme(dark = when (look.night) { 1 -> false; 2 -> true; else -> dark }, seed = look.seed, dynamicColor = dynamicColor) {
        DemoLocale(look.english) {
            CompositionLocalProvider(
                LocalReducedEffects provides (look.calm || LocalReducedEffects.current),
                LocalGlassLightIntensity provides look.glassLight,
            ) {
                GlassWindow(glassEffectsSupported) {
                    val warmup = LocalColdCardWarmup.current
                    val skipWarmup = LocalReducedEffects.current || LocalMemoryPressure.current
                    val useRealWarmup = warmup != null && warmup.realNav && !skipWarmup
                    val warmupRegistry = remember(useRealWarmup) { if (useRealWarmup) WarmupCardRegistry() else null }
                    var warmupBlurDp by remember { mutableStateOf(0.dp) }
                    Box(Modifier.fillMaxSize()) {
                        Box(
                            Modifier.fillMaxSize().graphicsLayer {
                                val px = warmupBlurDp.toPx()
                                if (px > 0.5f) {
                                    clip = true
                                    renderEffect = BlurEffect(px, px, TileMode.Clamp)
                                }
                            },
                        ) {
                            CompositionLocalProvider(LocalWarmupCardRegistry provides warmupRegistry) {
                                WeatherPressHost {
                                    ShowPages(
                                        look = look,
                                        realWarmupRegistry = warmupRegistry,
                                        realWarmupActive = useRealWarmup && warmup.active(),
                                        onWarmupStep = warmup?.onStepDrawn ?: {},
                                        onWarmupFinished = warmup?.onFinished ?: {},
                                    )
                                }
                            }
                        }
                        if (warmup != null) {
                            if (skipWarmup) {
                                LaunchedEffect(warmup) {
                                    warmupBlurDp = 0.dp
                                    warmup.onFinished()
                                }
                            } else if (!warmup.realNav) {
                                ColdCardWarmupOverlay(
                                    active = warmup.active(),
                                    screenCornerPx = LocalWindowCornerRadiusPx.current,
                                    fastWarm = warmup.fastWarm(),
                                    onBehindBlurChanged = { warmupBlurDp = it },
                                    onStepDrawn = warmup.onStepDrawn,
                                    onFinished = warmup.onFinished,
                                ) {
                                    // 预加载期间完整渲染图表，不改变正式页面的分阶段开关。
                                    CompositionLocalProvider(LocalDetailStaged provides false) {
                                        FacePage("weather", onBack = {})
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowPages(
    look: ShowLook,
    realWarmupRegistry: WarmupCardRegistry? = null,
    realWarmupActive: Boolean = false,
    onWarmupStep: () -> Unit = {},
    onWarmupFinished: () -> Unit = {},
) {
    val stack = remember { pageStackOf(ShowRoute.Root) }
    val preview = LocalWeatherPressStore.current
    var realWarmupInFlight by remember { mutableStateOf(false) }
    fun back() {
        preview?.drop("back")
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }
    fun push(to: ShowRoute) {
        preview?.commit((to as? ShowRoute.Face)?.key)
        ExpandOrigins.onPush(to, aboveRoot = stack.size == 1)
        stack.add(to)
    }
    if (realWarmupRegistry != null) {
        LaunchedEffect(realWarmupActive, realWarmupRegistry) {
            if (!realWarmupActive) return@LaunchedEffect
            realWarmupInFlight = true
            try {
                var pushed = false
                for (i in 0 until 40) {
                    if (realWarmupRegistry.trigger("weather")) {
                        pushed = true
                        onWarmupStep()
                        break
                    }
                    withFrameNanos { }
                }
                if (!pushed) return@LaunchedEffect
                // 等待真实打开动画完成（含 ExpandOverlay + OriginContentOverlay + RootPageFrame 模糊核）。
                withFrameNanos { }
                for (i in 0 until 90) {
                    withFrameNanos { }
                    if (ExpandOrigins.contentTransition.value == null) break
                }
                onWarmupStep()
                // 让 LocalEnterAnimations 切 true，确保 TouchChart 绘制完整贝塞尔曲线与圆头描边。
                repeat(8) { withFrameNanos { } }
                onWarmupStep()
                // 走真实返回路径（触发 ExpandOrigins.onPop 与关闭期渲染管线）。
                if (stack.size > 1) {
                    back()
                    onWarmupStep()
                    withFrameNanos { }
                    for (i in 0 until 90) {
                        withFrameNanos { }
                        if (stack.size == 1 && ExpandOrigins.contentTransition.value == null) break
                    }
                    repeat(2) { withFrameNanos { } }
                    onWarmupStep()
                }
            } finally {
                realWarmupInFlight = false
                while (stack.size > 1) stack.removeAt(stack.lastIndex)
                if (ExpandOrigins.contentTransition.value != null) ExpandOrigins.clear()
                onWarmupFinished()
            }
        }
    }
    PageHost(stack, ::back) { expand ->
        rootPage<ShowRoute.Root>(stack) { ShowShell(look, ::push) }
        page<ShowRoute.Face>(expand(ShowRoute.Face::class)) { route ->
            if (realWarmupInFlight && route.key == "weather") {
                CompositionLocalProvider(LocalDetailStaged provides false) {
                    FacePage(route.key, ::back)
                }
            } else {
                FacePage(route.key, ::back)
            }
        }
        page<ShowRoute.Place>(expand(ShowRoute.Place::class)) { PlacePage(it.index, ::back) }
        page<ShowRoute.About>(expand(ShowRoute.About::class)) { AboutPage(::back) }
        page<ShowRoute.Part>(expand(ShowRoute.Part::class)) { route ->
            val demo = AllDemos.first { it.id == route.demo }
            if (demo.full) FullPart(demo, ::back)
            else PageScaffold(tr(demo.zh, demo.en), onBack = ::back) { DemoStage(demo, it.toPaddingValues()) }
        }
    }
}

/** 自己占满整屏的演示：左上角浮一颗返回。 */
@Composable
private fun FullPart(demo: Demo, onBack: () -> Unit) = Box(Modifier.fillMaxSize()) {
    DemoStage(demo)
    FloatingTools(
        listOf(FloatingTool(SoftIcons.Undo.outline, tr("返回", "Back"), onClick = onBack)),
        Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(16.dp),
    )
}

internal class ShowTab(val zh: String, val en: String, val icon: SoftIcon)

internal val ShowTabs = listOf(
    ShowTab("今天", "Today", SoftIcons.Home),
    ShowTab("行程", "Trip", SoftIcons.Calendar),
    ShowTab("探索", "Explore", SoftIcons.Star),
    ShowTab("我的", "Me", SoftIcons.Person),
)

/** 底栏连同它上面那颗按钮要占的高度。 */
private val BarRoom = 104.dp

/** 外壳：窄屏是沉在底部的玻璃底栏，宽屏换成侧栏；随手记从栏里长出来。 */
@Composable
private fun ShowShell(look: ShowLook, push: (ShowRoute) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val wide = maxWidth >= 720.dp
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(false) }
    val glass = rememberGlassPageBackdrop()
    val bar = remember(glass) { glass?.createBarBackdrop() }
    val dock = rememberElementAnchor()
    val note = remember { NoteState() }
    val faces = ShowTabs.mapIndexed { index, tab ->
        GlassTab(index) { on ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val ink = if (on) DzhzTheme.colors.accent else DzhzTheme.colors.ink
                Icon(if (on) tab.icon.duo else tab.icon.outline, null, Modifier.size(22.dp), tint = ink)
                Text(tr(tab.zh, tab.en), color = ink, style = DzhzTheme.type.note, maxLines = 1)
            }
        }
    }
    CompositionLocalProvider(LocalIsWideLayout provides wide, LocalTabRoot provides true, LocalTabBottomPadding provides if (wide) 0.dp else BarRoom) {
        TabPageHost(ShowTabs.size, selected, { selected = it }, bar?.recordInto(Modifier) ?: Modifier, swipeEnabled = !editing) { index ->
            Box(Modifier.fillMaxSize().background(DzhzTheme.colors.page).padding(if (wide && index > 0) sideDockInsets(false, GlassSideBarWidth) else PaddingValues(0.dp))) {
                when (index) {
                    0 -> TodayPage(look, if (wide) sideDockInsets(false, GlassSideBarWidth) else PaddingValues(0.dp), if (wide) 24.dp else BarRoom, { editing = it }, push)
                    1 -> TripPage(push)
                    2 -> ExplorePage(push)
                    else -> MePage(look, push)
                }
            }
        }
    }
    if (wide) SideDock(editing, onRight = false, perch = { NoteKey(note, Modifier.align(Alignment.BottomEnd).padding(bottom = 20.dp)) }) {
        GlassSideBar(faces, selected, { selected = it }, pageBackdrop = glass, anchor = dock)
    } else {
        val state = rememberDockState()
        SinkingDock(editing, Modifier.align(Alignment.BottomCenter), state, perch = { NoteKey(note, Modifier.align(Alignment.BottomEnd).padding(end = 14.dp).graphicsLayer { alpha = (1f - state.sunk).coerceIn(0f, 1f) }) }) {
            CompositionLocalProvider(LocalGlassBarBackdrop provides bar) {
                GlassBottomTabs(faces, selected, { selected = it }, maxWidth = 400.dp, capsuleModifier = Modifier.dockBody(), anchor = dock)
            }
        }
    }
    NoteSheet(note, dock.takeIf { !editing })
}
