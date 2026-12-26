---
title: Docked tabs
group: page
order: 7
---

# DockedPageTabs

A segmented control attached to the lower edge of the top bar, part of the same sheet of glass. The title still folds, and the tabs stay on screen.

<Demo id="docked-tabs" :height="560" finger />

## Usage

Put it in the `bottomContent` of a `PageScaffold`:

```kotlin
PageScaffold(
    "Bills",
    scrollBehavior = bar,
    bottomContent = { DockedPageTabs(tabs, tab, { tab = it }, Modifier.padding(bottom = 8.dp)) },
) { padding ->
    AppTabPager(tabs.size, tab, { tab = it }) { page -> BillList(page, padding.toPaddingValues()) }
}
```

Tap a segment or drag the thumb. On wide screens the control is capped in width and centered.

## Which one to use

- Outside the top bar, inside a card or the page body, use [segmented tabs](/en/components/segmented-tabs) directly.
- For many options of uneven length, use [chips](/en/components/chip).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `tabs` | Labels | required |
| `selectedTabIndex` | The selected segment | required |
| `onTabSelected` | Called with the chosen segment | required |
| `modifier` | Often used for bottom spacing | `Modifier` |
