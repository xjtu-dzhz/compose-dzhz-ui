---
title: 顶栏页的下拉刷新
group: feedback
order: 13
---

# 顶栏页的下拉刷新

有折叠顶栏的页面怎么接下拉刷新：先把顶栏展开，再开始下拉。

<Demo id="pull-to-refresh" :height="620" finger />

## 用法

```kotlin
val bar = rememberGlassTopAppBarScrollBehavior()

PageScaffold("账单", scrollBehavior = bar) { page ->
    DropRefresh(refreshing, { reload() }, scrollBehavior = bar, topPadding = page.top) {
        PageList(contentPadding = page.toPaddingValues()) { … }
    }
}
```

参数见[下拉刷新](/components/drop-refresh)。骨架和刷新用同一个 `scrollBehavior`，少传一处，顶栏和下拉会抢手势。
