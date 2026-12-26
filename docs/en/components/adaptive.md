---
title: Adaptive layouts
group: page
order: 10
---

# Adaptive layouts

Layouts that only take effect on wide screens: panes, multi-column cards, two columns and capped text width. On narrow screens they leave the page as it is, so one version of the code serves both.

<Demo id="adaptive" :height="620" />

## What counts as wide

`GlassWindow` works it out. Pages read it with `isWideLayout()`; provide `LocalIsWideLayout` again inside it to decide for yourself. A device whose shorter side is under 600dp is always narrow, so a phone in landscape does not split into panes. Otherwise a window counts as wide from 840dp, or from 600dp if it is roughly square or landscape.

## List and detail

`AdaptivePanes` checks whether two panes fit in the width this page actually has, and `TwoPane` lays them out. With a single pane, the page decides how to open the detail.

```kotlin
AdaptivePanes(paneWidth = 360.dp, minMainWidth = 420.dp) { twoPane ->
    TwoPane(
        twoPane,
        list = { Places(onPick = { if (twoPane) picked = it else open(it) }) },
        detail = { PlaceDetail(picked) },
    )
}
```

## A column of cards

```kotlin
AdaptiveCardGrid(contentPadding = PaddingValues(16.dp)) {
    fullLineItem { SearchBox() }
    items(cards.size) { Card(cards[it]) }
}
```

One column when narrow, a staggered grid with columns of at least `minColumnWidth` when wide. Use `fullLineItem` for things like a search box that span every column. If cards expand and collapse, use `AdaptiveRowGrid`: it aligns rows, so opening one card does not move the others to a different column.

For short pages built with `verticalScroll`, use `AdaptiveTwoColumns(first, second)`.

## Capped text width

```kotlin
LazyColumn(Modifier.readableWidth()) { … }
```

Caps the content at 720dp and centers it on wide screens. Apply it to the content rather than to `PageScaffold`, or the top bar will narrow as well.

## Parameters

| Name | Main parameters | Default |
| --- | --- | --- |
| `AdaptivePanes` | `paneWidth`, width of the side pane; `minMainWidth`, minimum for the main one | required |
| `TwoPane` | `listWidth`, width of the left pane | `360.dp` |
| `AdaptiveCardGrid` | `minColumnWidth`, minimum column width | `280.dp` |
| | `tileMinWidth`, when set, narrow screens get columns too | `null` |
| | `spacing` | `12.dp` |
| `AdaptiveRowGrid` | `minColumnWidth` | `360.dp` |
| `AdaptiveTwoColumns` | `minColumnWidth`, stacks when it does not fit | `300.dp` |
| | `spacing` / `verticalSpacing`, between columns / within one | `16.dp` / `0.dp` |
| `readableWidth` | `max` | `720.dp` |

For navigation on wide screens, use a [side dock](/en/components/side-dock).
