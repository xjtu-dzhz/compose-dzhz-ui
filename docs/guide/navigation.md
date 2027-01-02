---
title: 页面与导航
order: 4
---

# 页面与导航

页面放在一个栈里，由 [`PageHost`](/components/page-host) 显示。栈底是主界面，主界面里可以有几个标签页，由 [`TabPageHost`](/components/tab-page-host) 管。

## 登记页面

每一页实现 `PageRoute`，给一个固定的 `id`：

```kotlin
sealed class Screen(override val id: String) : PageRoute {
    data object Main : Screen("main")
    data class Photo(val key: String) : Screen("photo/$key")
    data object Settings : Screen("settings")
}
```

```kotlin
@Composable
fun App() {
    val stack = remember { navBackStackOf(Screen.Main) }

    fun open(to: Screen) {
        ExpandOrigins.onPush(to, aboveRoot = stack.size == 1)
        stack.add(to)
    }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

    PageHost(stack, ::back) { expand ->
        rootPage<Screen.Main>(stack) { Main(covered = stack.size > 1, ::open) }
        page<Screen.Photo>(expand(Screen.Photo::class)) { route -> Photo(route.key, ::back) }
        page<Screen.Settings>(expand(Screen.Settings::class)) { Settings(::back) }
    }
}
```

入栈都经过同一个 `open`，不要漏掉 `ExpandOrigins.onPush`。漏了的话，页面可能从上一次点过的卡片里长出来。

## 转场

- 点卡片打开：用 `rememberZoomOrigin` 登记那张卡片，页面从它长大，返回时收回去。
- 其他方式打开：从右侧滑入。

打开下一页时，底下那页的正文往后退，其余留在原处：背景、顶栏、贴在页面底部的操作区和悬浮按钮。

- `page` 登记的页面用了 `PageScaffold` 或 `AppPageScaffold`，不用再写什么。没用骨架的全屏页整页一起退。
- 用 `AppPageScaffold` 又自己给玻璃顶栏录采样层的，传 `recedeBody = false`，在 `glassSource` 里面用 `RecedingBody` 包住正文，顶栏糊的内容才和露出来的对得上。
- 背景写在 `page` 的 `background` 参数里。
- 主界面自己排：把会滚动的正文包进 `RecedingContent`，顶栏放在外面。里面装的是别的页面、不知道怎么排的，用 `RecedingPage`。

一路退回主界面并切换了标签时，调用 `ExpandOrigins.clear()`，返回时就不会往已经不在的卡片上收。

## 返回

返回键、系统的返回手势、页内右滑走同一条路，最上层的先接：面板和菜单，然后是页内的下一级，最后才退掉整页。

自己接返回用 `io.github.dzhz.ui.platform` 里的两个函数，页面看不见时它们自动失效：

```kotlin
BackHandler(enabled = selecting) { selecting = false }
```

需要跟着手指变化时用 `FollowingBackHandler`，它会报拖动的进度。页内的下一级已经由 [`PageLevel`](/components/page-level) 接好。

## 页面信号

页面通过几个 `CompositionLocal` 知道自己此刻的状态，由 `PageHost` 和 `TabPageHost` 提供：

| 名称 | 什么时候为真 |
| --- | --- |
| `LocalPageVisible` | 真的显示着，没有被别的页盖住，也是当前标签 |
| `LocalPageSettling` | 正在进场或退场 |
| `LocalEnterAnimations` | 里面的控件可以各自播入场动画 |

页面返回时，它开着的对话框、面板和菜单会同时收起，不用先关再返回。

它们的值是 `PageSignal`，用 `.value` 读，会随变化更新；只想看一眼用 `.peek()`。

轮询、计时、常驻动画放进 `VisiblePageEffect`，页面看不见或应用退到后台就停，回来时重新开始：

```kotlin
VisiblePageEffect(pauseWhileSettling = true) {
    while (true) { refreshClock(); delay(1000) }
}
```

自己写页面宿主时，要自己提供这几个信号。

## 主界面的几个标签

```kotlin
@Composable
fun Main(covered: Boolean, open: (Screen) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val source = rememberGlassBarBackdrop()

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalTabRoot provides true, LocalTabBottomPadding provides 100.dp) {
            TabPageHost(tabs.size, tab, { tab = it }, source?.recordInto(Modifier) ?: Modifier) { TabPage(it, open) }
        }
        CompositionLocalProvider(LocalGlassBarBackdrop provides source) {
            SinkingDock(away = covered, Modifier.align(Alignment.BottomCenter)) { … }
        }
    }
}
```

`covered` 是上面有没有别的页，传 `stack.size > 1`。各部分的说明：

- [底栏换页](/components/tab-page-host)：换页、保留状态、左右滑归谁
- [底栏进出](/components/sinking-dock)：打开下一页时底栏退出
- [玻璃底栏](/components/glass-bottom-bar)：底栏本身

一页里面再分几栏，用 `AppTabPager` 配[顶栏切换条](/components/docked-tabs)。

## 宽屏

在应用最外面算一次：

```kotlin
CompositionLocalProvider(LocalIsWideLayout provides calculateIsWideLayout()) { App() }
```

`isWideLayout()` 为真时：

- 底栏换成[侧栏](/components/side-dock)，正文用 `sideDockInsets` 让位。
- `TabPageHost` 传 `animated = false`，换页不做过渡。
- 列表和详情并排，卡片排成几列，见[宽屏排布](/components/adaptive)。

桌面和网页的窗口可以随时拉宽拉窄。选中项这类状态放在分支外面，切换时才不会丢。
