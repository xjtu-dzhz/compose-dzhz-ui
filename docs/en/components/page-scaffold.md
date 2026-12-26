---
title: Page scaffold
group: page
order: 1
---

# PageScaffold

The frame of a page: top bar, content and a bottom action area. The large title folds into a single line as you scroll, and content passes under the glass top bar. Use it for every page except those that draw the full screen themselves.

<Demo id="page-scaffold" :height="620" finger />

## Usage

```kotlin
val bar = rememberGlassTopAppBarScrollBehavior()

PageScaffold("Packing list", onBack = { back() }, scrollBehavior = bar) { page ->
    PageList(contentPadding = PaddingValues(top = page.top, bottom = 24.dp)) { … }
}
```

Use [`PageList`](/en/components/page-list) for the content. The top bar link, edge stretch and bottom inset are already in place.

Pass the top padding as the list's `contentPadding`, not as `Modifier.padding`; otherwise content cannot scroll under the bar. The sides and bottom are already handled.

## Folding or pinned

With a `scrollBehavior` the large title folds as you scroll up. Without one the bar stays on a single line. Having a back button makes no difference.

When you build the list yourself, `rememberReportedLazyListState` reports the real scroll position to the bar, so the title is right even after you swap lists or scroll from code. For grids and `verticalScroll`, use `rememberReportedLazyGridState` and `rememberReportedScrollState`.

## Pull to refresh

Wrap the content in [`DropRefresh`](/en/components/drop-refresh) and share the same `scrollBehavior`. A pull expands the bar first, then starts the refresh.

```kotlin
PageScaffold("Packing list", scrollBehavior = bar) { page ->
    DropRefresh(refreshing, { reload() }, scrollBehavior = bar, topPadding = page.top) {
        PageList(contentPadding = page.toPaddingValues()) { … }
    }
}
```

A list cannot be pulled with a mouse, so in that case a refresh button appears in the top bar and calls the same `onRefresh`.

## Bottom action area

`bottomBar` sits at the bottom of the screen and its height is added to the content padding. Give it its own background and call `navigationBarsPadding()`. `bottomContent` is different: it lives inside the top bar and usually holds [docked tabs](/en/components/docked-tabs).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `title` | The title | required |
| `largeTitle` | Title shown while expanded | same as `title` |
| `subtitle` | Small line under the large title, fades as it folds | `null` |
| `onBack` | Shows a back button when set | `null` |
| `navigationIcon` | Custom leading button, takes priority over `onBack` | `null` |
| `actions` | Trailing buttons, see [Glass top bar](/en/components/glass-top-bar) | `null` |
| `bottomContent` | A row under the title, still inside the bar | `null` |
| `scrollBehavior` | Folding behavior; pinned without it | `null` |
| `showTopBar` | Whether to draw the bar; can change at any time | `true` |
| `bottomBar` / `floatingActionButton` / `snackbarHost` | Bottom area, floating button, snackbar | `null` |
| `contentWindowInsets` | System areas the content avoids | system bars and cutout; zero when `LocalTabRoot` is true |
