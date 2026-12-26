---
title: 页面骨架
group: page
order: 1
---

# 页面骨架 PageScaffold

一页的外框：顶栏、正文、底部操作区。大标题随滚动收成一行小标题，正文从玻璃顶栏下面滚过。除了自己画满整屏的内容，页面都用它。

<Demo id="page-scaffold" :height="620" finger />

## 用法

```kotlin
val bar = rememberGlassTopAppBarScrollBehavior()

PageScaffold("行李清单", onBack = { back() }, scrollBehavior = bar) { page ->
    PageList(contentPadding = PaddingValues(top = page.top, bottom = 24.dp)) { … }
}
```

正文用 [`PageList`](/components/page-list)，顶栏跟滚、回弹、底部让位都已经带上。

正文的顶部留白放进列表的 `contentPadding`，不要写成 `Modifier.padding`，否则内容滚不到顶栏下面。左右和底部骨架已经让开了。

## 折叠和钉住

给了 `scrollBehavior`，大标题随上滑收起；不给，顶栏固定为一行。有没有返回键不影响这一点。

自己搭列表时，用 `rememberReportedLazyListState` 把真实的滚动位置报给顶栏，切换列表、代码滚动之后标题也不会停错。网格和 `verticalScroll` 分别用 `rememberReportedLazyGridState`、`rememberReportedScrollState`。

## 下拉刷新

把 [`DropRefresh`](/components/drop-refresh) 放在正文最外层，和骨架用同一个 `scrollBehavior`：先展开顶栏，再开始下拉。

```kotlin
PageScaffold("行李清单", scrollBehavior = bar) { page ->
    DropRefresh(refreshing, { reload() }, scrollBehavior = bar, topPadding = page.top) {
        PageList(contentPadding = page.toPaddingValues()) { … }
    }
}
```

用鼠标时列表拉不动，顶栏右侧会多一颗刷新按钮，执行的是同一个 `onRefresh`。

## 底部操作区

`bottomBar` 贴在屏幕底部，占掉的高度自动算进正文。它自己要铺底色，并用 `navigationBarsPadding()` 让开导航条。`bottomContent` 在顶栏里，用来放[切换条](/components/docked-tabs)，两者不是一回事。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` | 标题 | 必填 |
| `largeTitle` | 展开时的大标题 | 同 `title` |
| `subtitle` | 大标题下的小字，收起时淡出 | `null` |
| `onBack` | 给了就有返回键 | `null` |
| `navigationIcon` | 自己画左上角的按钮，优先于 `onBack` | `null` |
| `actions` | 右上角的按钮，见[玻璃顶栏](/components/glass-top-bar) | `null` |
| `bottomContent` | 标题下面、仍在顶栏里的一行 | `null` |
| `scrollBehavior` | 折叠行为，不给就钉住 | `null` |
| `showTopBar` | 画不画顶栏，可以随时切换 | `true` |
| `bottomBar` / `floatingActionButton` / `snackbarHost` | 底部操作区、悬浮按钮、提示条 | `null` |
| `contentWindowInsets` | 正文要让开的系统区域 | 系统栏和挖孔；`LocalTabRoot` 为真时是零 |
