---
title: 宽屏排布
group: page
order: 10
---

# 宽屏排布

几个只在宽屏上起作用的布局件：分栏、多列卡片、两列、正文限宽。窄屏上它们不改变排版，一份页面代码两边都能用。

<Demo id="adaptive" :height="620" />

## 宽窄怎么定

`GlassWindow` 已经算好，页面里用 `isWideLayout()` 读。要自己定时，在里面再提供一次 `LocalIsWideLayout`。设备短边不到 600dp 时始终是窄屏，手机横过来不会变成分栏；其余情况窗口宽度达到 840dp，或达到 600dp 且接近方形、横向时是宽屏。

## 列表加详情

`AdaptivePanes` 按这一页实际拿到的宽度决定放不放得下两栏，`TwoPane` 负责排。只有一栏时怎么进详情由页面自己定。

```kotlin
AdaptivePanes(paneWidth = 360.dp, minMainWidth = 420.dp) { twoPane ->
    TwoPane(
        twoPane,
        list = { Places(onPick = { if (twoPane) picked = it else open(it) }) },
        detail = { PlaceDetail(picked) },
    )
}
```

## 一竖条卡片

```kotlin
AdaptiveCardGrid(contentPadding = PaddingValues(16.dp)) {
    fullLineItem { SearchBox() }
    items(cards.size) { Card(cards[it]) }
}
```

窄屏一列，宽屏按 `minColumnWidth` 分成几列瀑布流，搜索框这类用 `fullLineItem` 横跨所有列。卡片会展开收起时改用 `AdaptiveRowGrid`，它按行对齐，展开一张不会让别的卡片换列。

内容不多、用 `verticalScroll` 的页面用 `AdaptiveTwoColumns(first, second)`。

## 正文限宽

```kotlin
LazyColumn(Modifier.readableWidth()) { … }
```

宽屏上限到 720dp 并居中。加在正文上，不要加在 `PageScaffold` 上，否则顶栏也会变窄。

## 参数

| 名称 | 主要参数 | 默认 |
| --- | --- | --- |
| `AdaptivePanes` | `paneWidth` 副栏宽，`minMainWidth` 主栏至少多宽 | 必填 |
| `TwoPane` | `listWidth` 左栏宽 | `360.dp` |
| `AdaptiveCardGrid` | `minColumnWidth` 每列至少多宽 | `280.dp` |
| | `tileMinWidth` 给了以后窄屏也分列 | `null` |
| | `spacing` 间距 | `12.dp` |
| `AdaptiveRowGrid` | `minColumnWidth` | `360.dp` |
| `AdaptiveTwoColumns` | `minColumnWidth` 放不下就竖着排 | `300.dp` |
| | `spacing` / `verticalSpacing` 两列之间、上下之间 | `16.dp` / `0.dp` |
| `readableWidth` | `max` 最宽 | `720.dp` |

宽屏的导航用[侧栏](/components/side-dock)。
