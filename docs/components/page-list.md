---
title: 页面列表
group: page
order: 2
---

# 页面列表 PageList

一页里的主列表。用法和 `LazyColumn` 一样，页面需要的滚动行为都已经带上，不用逐项去加。

<Demo id="page-list" :height="620" finger />

## 用法

```kotlin
val bar = rememberGlassTopAppBarScrollBehavior()

PageScaffold("通知", onBack = { back() }, scrollBehavior = bar) { page ->
    PageList(contentPadding = PaddingValues(top = page.top, bottom = 24.dp), memory = "notices") {
        items(notices, key = { it.id }) { NoticeRow(it) }
    }
}
```

`contentPadding` 只写这一页自己的边距，底栏和操作条占的高度会自动加上。

## 默认带的行为

| 行为 | 说明 | 不要时 |
| --- | --- | --- |
| 顶栏跟着滚动 | 真实位置报给顶栏，标题折叠和玻璃雾化都按它算 | 始终有 |
| 底部让位 | 让出底栏、多选操作条的高度 | 始终有 |
| 到头回弹 | 内容不满一屏也能拉一下 | 始终有 |
| 快滑模糊 | 甩得很快时顺着滚动方向糊一点，简化光效时不糊 | `blur = false` |
| 记住位置 | 离开再回来停在原处 | 不传 `memory` |
| 顶上插入 | 停在顶上时跟着露出新内容，已经往下翻了就不动 | 不传 `topKey` |

## 多列和不滚动加载的页面

宽屏要分成几列时用[自适应布局](/components/adaptive)里的 `AdaptiveCardGrid`、`AdaptiveRowGrid`，它们带同样的行为。内容不多、不需要按需加载时用 `PageColumn`，里面直接摆控件。

弹窗、面板、卡片里面的小列表不是页面的主列表，仍然用 `LazyColumn`。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `contentPadding` | 这一页的边距 | 无 |
| `verticalArrangement` / `horizontalAlignment` | 同 `LazyColumn` | 靠上、靠左 |
| `memory` | 这份列表的名字，给了就记住位置 | `null` |
| `state` | 自己要控制滚动时传入 | 自动创建 |
| `topKey` | 最前面那条的标识 | `null` |
| `blur` | 快滑模糊 | `true` |
