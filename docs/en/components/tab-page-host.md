---
title: Tab page host
group: page
order: 6
---

# TabPageHost

Holds the pages behind a bottom bar. Tap a tab or swipe sideways to switch; both pages shrink and fade a little as they trade places.

<Demo id="tab-page-host" :height="620" finger />

## Usage

```kotlin
val source = rememberGlassBarBackdrop()

Box(Modifier.fillMaxSize()) {
    CompositionLocalProvider(LocalTabRoot provides true, LocalTabBottomPadding provides 100.dp) {
        TabPageHost(
            tabs.size, selected, { selected = it },
            source?.recordInto(Modifier) ?: Modifier,
        ) { index -> TabPage(index) }
    }
    CompositionLocalProvider(LocalGlassBarBackdrop provides source) {
        GlassBottomTabs(tabs, selected, { selected = it }, Modifier.align(Alignment.BottomCenter))
    }
}
```

- With `LocalTabRoot` set, a `PageScaffold` inside no longer reserves the bottom system area, and back buttons are not drawn.
- `LocalTabBottomPadding` is the height of the bar. Use `tabContentPadding(padding.toPaddingValues())` for lists so the last item clears it.

## Page state

Visited pages stay alive, so scroll positions and input survive. Unvisited pages are composed ahead of time while the app is idle, but their side effects, such as loading, wait until you switch. Use `prewarm` for pages that should load early.

Hidden pages take no touches and their `LocalPageVisible` is false. See the [navigation guide](/en/guide/navigation).

## Who gets the swipe

- Starting on the top bar, or within 72dp of either side of the screen, switches tabs.
- Elsewhere, content that scrolls sideways goes first. Tabs switch only if nothing else wants the swipe.
- Add `Modifier.ownsHorizontalDrag()` to controls that are dragged sideways and tabs will never take over.
- Moves after a long press do not count, and neither do mouse drags.

For sections inside one page, use `AppTabPager` rather than a second `TabPageHost`.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `pageCount` / `selected` | Number of pages and the current one | required |
| `onSelect` | Called when a swipe lands on a page | required |
| `animated` | Whether switching is animated; often off with a side bar | `true` |
| `swipeEnabled` | Whether swiping works | same as `animated` |
| `overWallpaper` | Turn on over a wallpaper to avoid a flash between pages | `false` |
| `canSelect` | Whether a page can be swiped to | `{ true }` |
| `prewarm` | Whether a page loads early | `{ false }` |
