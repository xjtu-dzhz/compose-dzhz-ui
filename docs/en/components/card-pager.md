---
title: Card pager
group: lists
order: 6
---

# CardPager

The card stays in place while its content pages sideways, with a row of dots below. Use it for introductions that cover one thing per page. Put anything important on the first page.

<Demo id="card-pager" :height="380" finger />

## Usage

```kotlin
CardPager(pageCount = 3, height = 210.dp) { index ->
    IntroPage(index)
}
```

`height` is the height of the content area. All pages share it, so the card does not change size. With a single page, the dots are hidden.

## Paging from code

Create the `PagerState` yourself and pass it in:

```kotlin
val state = rememberPagerState { 3 }
val scope = rememberCoroutineScope()

CardPager(3, 210.dp, state = state) { index -> IntroPage(index) }
PillButton("Next", { scope.launch { state.animateScrollToPage(state.currentPage + 1) } })
```

## Dots on their own

`PageDots` works with any pager. Tap on either side of the current dot to move one page, or hold and drag sideways to move quickly.

```kotlin
PageDots(
    pageCount = 3,
    position = { state.currentPage + state.currentPageOffsetFraction },
    onPage = { page, dragging ->
        scope.launch { if (dragging) state.scrollToPage(page) else state.animateScrollToPage(page) }
    },
)
```

## Parameters

`CardPager`:

| Parameter | Description | Default |
| --- | --- | --- |
| `pageCount` | Number of pages | required |
| `height` | Height of the content area | required |
| `state` | The current page | `rememberPagerState` |
| `containerColor` | Card background | `LayerColors.card` |
| `page` | Draws a page. Content is centered | required |

`PageDots`:

| Parameter | Description | Default |
| --- | --- | --- |
| `pageCount` | Number of pages | required |
| `position` | Current position, fractions allowed | required |
| `onPage` | The target page, and whether a drag is in progress | required |
