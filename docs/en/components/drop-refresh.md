---
title: Drop refresh
group: feedback
order: 4
---

# DropRefresh

Pulling down brings out a round knob. When its arc is full you have pulled far enough, and letting go starts the refresh. The arc then closes into a check mark and the knob goes back up. Push back before letting go to cancel.

<Demo id="drop-refresh" :height="560" finger />

In the demo, hold the left mouse button to drag like a finger.

## Usage

```kotlin
var refreshing by remember { mutableStateOf(false) }

DropRefresh(refreshing, onRefresh = { refreshing = true; load() }) {
    LazyColumn(Modifier.fillMaxSize()) { … }
}
```

The content must scroll. The list still scrolls during a refresh; pushing up tucks the knob away while loading continues.

`refreshing` should follow the real loading state. If it has not become `true` within 0.6 seconds of letting go, the knob goes back. Pulling again while loading does not call `onRefresh` twice.

The knob also appears for loads that were not started by a pull. Pass `showLoading = false` to turn that off.

## With a top bar

Inside a `PageScaffold`, share one `scrollBehavior` and pass the bar height as `topPadding`. A pull expands the bar first, then starts the refresh. The knob comes out from under the bar and hides behind it again.

<Demo id="pull-to-refresh" :height="600" finger />

```kotlin
val bar = rememberGlassTopAppBarScrollBehavior()

PageScaffold("Bills", scrollBehavior = bar) { page ->
    DropRefresh(refreshing, onRefresh = { load() }, scrollBehavior = bar, topPadding = page.top) {
        LazyColumn(state = rememberReportedLazyListState(), contentPadding = page.toPaddingValues()) { … }
    }
}
```

`rememberReportedLazyListState` reports the list position, which the bar uses to decide when to show its glass.

## Handing over to the top bar

The bar of a [board page](/en/components/board) has an avatar, and a ring turns around it during a long refresh. Give both sides the same `RefreshState`: the knob leaves after 0.6 seconds and the avatar keeps showing that loading continues.

```kotlin
val refresh = rememberRefreshState(refreshing, onRefresh = { load() })

DropRefresh(refresh) { … }
BoardTopBar(refresh = refresh, avatar = { Avatar("Lin", it) }, …)
```

## Keyboard and mouse

On desktop and web, F5 and Ctrl+R (Command+R on macOS) also refresh, and `PageScaffold` adds a refresh button to its bar. See [Mouse and keyboard](/en/guide/pointer).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `refreshing` | Whether a refresh is running | Required |
| `onRefresh` | Start refreshing | Required |
| `refresh` | Replaces the two above, shared with the top bar | |
| `modifier` | Modifier | `Modifier` |
| `topPadding` | Space to leave at the top | `0.dp` |
| `color` | Color of the arc and check mark | Text color and accent color |
| `scrollBehavior` | Collapse behavior of the page's top bar | `null` |
| `showLoading` | Also show the knob for loads not started by a pull | `true` |
