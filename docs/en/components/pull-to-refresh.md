---
title: Pull to refresh with a top bar
group: feedback
order: 13
---

# Pull to refresh with a top bar

How to add pull to refresh to a page with a collapsing bar: the bar expands first, then the pull begins.

<Demo id="pull-to-refresh" :height="620" finger />

## Usage

```kotlin
val bar = rememberGlassTopAppBarScrollBehavior()

PageScaffold("账单", scrollBehavior = bar) { page ->
    DropRefresh(refreshing, { reload() }, scrollBehavior = bar, topPadding = page.top) {
        PageList(contentPadding = page.toPaddingValues()) { … }
    }
}
```

For the parameters see [drop refresh](/en/components/drop-refresh). Pass the same `scrollBehavior` to both; otherwise the bar and the pull compete for the gesture.
