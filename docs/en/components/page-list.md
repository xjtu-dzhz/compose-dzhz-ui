---
title: Page list
group: page
order: 2
---

# PageList

The main list of a page. It is used like `LazyColumn`, with the scrolling behaviour a page needs already in place.

<Demo id="page-list" :height="620" finger />

## Usage

```kotlin
val bar = rememberGlassTopAppBarScrollBehavior()

PageScaffold("Notices", onBack = { back() }, scrollBehavior = bar) { page ->
    PageList(contentPadding = PaddingValues(top = page.top, bottom = 24.dp), memory = "notices") {
        items(notices, key = { it.id }) { NoticeRow(it) }
    }
}
```

`contentPadding` holds only the page's own margins. Room for the bottom bar and the selection bar is added automatically.

## What it includes

| Behaviour | Description | To turn it off |
| --- | --- | --- |
| Top bar follows | The real position drives the title collapse and the glass haze | Always on |
| Bottom inset | Leaves room for the bottom bar and the selection bar | Always on |
| Edge stretch | Works even when the content is shorter than the screen | Always on |
| Speed blur | Blurs along the scroll direction in a fast fling; off with reduced effects | `blur = false` |
| Remembered position | Returns to the same place after leaving the page | Omit `memory` |
| Insert at top | Shows new items when resting at the top, stays put otherwise | Omit `topKey` |

## Columns and short pages

For several columns on wide screens, use `AdaptiveCardGrid` or `AdaptiveRowGrid` from [adaptive layout](/en/components/adaptive); they include the same behaviour. For short pages that need no lazy loading, use `PageColumn` and place content directly.

Small lists inside dialogs, sheets and cards are not the main list of a page. Keep using `LazyColumn` there.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `contentPadding` | Margins of this page | none |
| `verticalArrangement` / `horizontalAlignment` | Same as `LazyColumn` | top, start |
| `memory` | Name of this list; remembers the position when set | `null` |
| `state` | Pass one to control scrolling yourself | created for you |
| `topKey` | Identity of the first item | `null` |
| `blur` | Speed blur | `true` |
