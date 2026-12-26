---
title: 下拉刷新
group: feedback
order: 4
---

# 下拉刷新 DropRefresh

往下拉时从顶上带出一颗圆钮，弧画满就是拉够了，松手开始刷新，完成后弧合拢成对勾再收回。松手前往回推可以反悔。

<Demo id="drop-refresh" :height="560" finger />

演示里按住鼠标左键就当成手指。

## 用法

```kotlin
var refreshing by remember { mutableStateOf(false) }

DropRefresh(refreshing, onRefresh = { refreshing = true; load() }) {
    LazyColumn(Modifier.fillMaxSize()) { … }
}
```

里面要有能滚动的内容。刷新期间列表照常能滚，往上推会把圆钮收起，数据继续加载。

`refreshing` 要跟着真实的加载状态。松手后 0.6 秒内它没有变成 `true`，就当作没有刷新，圆钮直接收回。加载期间再次下拉，不会重复调用 `onRefresh`。

打开页面时的加载也会露出圆钮。只想在下拉时显示，给 `showLoading = false`。

## 上面有顶栏时

放在 `PageScaffold` 里，两边用同一个 `scrollBehavior`，顶栏的高度交给 `topPadding`。下拉先展开顶栏，展开完才算下拉；圆钮从顶栏下沿出现，收回时藏到它后面。

<Demo id="pull-to-refresh" :height="600" finger />

```kotlin
val bar = rememberGlassTopAppBarScrollBehavior()

PageScaffold("账单", scrollBehavior = bar) { page ->
    DropRefresh(refreshing, onRefresh = { load() }, scrollBehavior = bar, topPadding = page.top) {
        LazyColumn(state = rememberReportedLazyListState(), contentPadding = page.toPaddingValues()) { … }
    }
}
```

`rememberReportedLazyListState` 把列表位置告诉顶栏，顶栏据此决定什么时候显出玻璃底。

## 由顶栏接着显示

[主页](/components/board)的顶栏有头像，刷新得久时头像外圈会转。把同一份 `RefreshState` 交给两边，圆钮停 0.6 秒就先收起，由头像接着表示还在刷新。

```kotlin
val refresh = rememberRefreshState(refreshing, onRefresh = { load() })

DropRefresh(refresh) { … }
BoardTopBar(refresh = refresh, avatar = { Avatar("林", it) }, …)
```

## 键盘和鼠标

在桌面和网页上，F5、Ctrl+R（macOS 为 Command+R）也会刷新，`PageScaffold` 的顶栏会多一颗刷新按钮。详见[鼠标和键盘](/guide/pointer)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `refreshing` | 是否正在刷新 | 必填 |
| `onRefresh` | 开始刷新 | 必填 |
| `refresh` | 代替上面两个，和顶栏共用一份 | |
| `modifier` | 修饰 | `Modifier` |
| `topPadding` | 上面让开多少 | `0.dp` |
| `color` | 弧和对勾的颜色 | 弧用正文色，对勾用主题色 |
| `scrollBehavior` | 这一页顶栏的折叠行为 | `null` |
| `showLoading` | 不是下拉引起的加载也露出圆钮 | `true` |
