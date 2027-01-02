---
title: Pages and navigation
order: 4
---

# Pages and navigation

Pages live in a stack shown by [`PageHost`](/en/components/page-host). The bottom of the stack is the main screen, which can hold several tabs run by [`TabPageHost`](/en/components/tab-page-host).

## Registering pages

Each page implements `PageRoute` and has a fixed `id`:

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

Send every push through the same `open`, and do not skip `ExpandOrigins.onPush`. Without it a page may grow out of a card that was tapped earlier.

## Transitions

- Opened from a card: register the card with `rememberZoomOrigin`. The page grows out of it and shrinks back on return.
- Opened any other way: the page slides in from the right.

When another page opens, the body of the page underneath recedes. Everything else stays put: the background, the top bar, the action area at the bottom of the page and floating buttons.

- Pages registered with `page` that use `PageScaffold` or `AppPageScaffold` need nothing more. Full-screen pages without a scaffold recede as a whole.
- If you use `AppPageScaffold` and record the glass source yourself, pass `recedeBody = false` and wrap the body in `RecedingBody` inside `glassSource`, so that the blur in the bar matches what shows below it.
- Pass the background as the `background` parameter of `page`.
- For the main screen, wrap the scrolling body in `RecedingContent` and keep the top bar outside. If it hosts other pages whose layout you do not know, use `RecedingPage`.

If you return all the way to the main screen and switch tabs, call `ExpandOrigins.clear()` so nothing tries to shrink into a card that is no longer there.

## Going back

The back key, the system back gesture and a right swipe on the page all take the same path, and the topmost layer handles it first: sheets and menus, then a second level inside the page, and finally the page itself.

To handle back yourself, use the functions in `io.github.dzhz.ui.platform`. They switch off automatically while the page is hidden:

```kotlin
BackHandler(enabled = selecting) { selecting = false }
```

`FollowingBackHandler` also reports drag progress, for things that move with the finger. [`PageLevel`](/en/components/page-level) already handles this for a second level inside a page.

## Page signals

`PageHost` and `TabPageHost` tell each page about its state through composition locals:

| Name | True when |
| --- | --- |
| `LocalPageVisible` | The page is actually showing: not covered, and on the current tab |
| `LocalPageSettling` | The page is entering or leaving |
| `LocalEnterAnimations` | Controls inside may play their own entrance |

When a page is popped, its open dialogs, sheets and menus close along with it, so there is no need to dismiss them first.

Each holds a `PageSignal`. Read `.value` to follow changes, or `.peek()` to look once.

Put polling, timers and endless animations in `VisiblePageEffect`. It stops when the page is hidden or the app goes to the background, and starts again on return:

```kotlin
VisiblePageEffect(pauseWhileSettling = true) {
    while (true) { refreshClock(); delay(1000) }
}
```

If you write your own page host, provide these signals yourself.

## Tabs on the main screen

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

`covered` says whether another page is on top; pass `stack.size > 1`. The parts are described in:

- [Tab page host](/en/components/tab-page-host): switching pages, keeping state, who gets the swipe
- [Sinking dock](/en/components/sinking-dock): moving the bar away when a page opens
- [Glass bottom bar](/en/components/glass-bottom-bar): the bar itself

For sections inside a single page, use `AppTabPager` with [docked tabs](/en/components/docked-tabs).

## Wide screens

Decide once at the root of the app:

```kotlin
CompositionLocalProvider(LocalIsWideLayout provides calculateIsWideLayout()) { App() }
```

When `isWideLayout()` is true:

- Replace the bottom bar with a [side dock](/en/components/side-dock) and make room with `sideDockInsets`.
- Pass `animated = false` to `TabPageHost` so tabs switch without a transition.
- Put list and detail side by side and lay cards out in columns; see [Adaptive layouts](/en/components/adaptive).

Desktop and browser windows can be resized at any time. Keep state such as the selected item outside the branches so it survives the change.
