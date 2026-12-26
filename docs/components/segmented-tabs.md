---
title: 分段切换条
group: controls
order: 6
---

# 分段切换条 AppSegmentedTabs

一条圆角轨道里并排几格，滑块停在选中的那格。用来切换同一页的几个视图，两到五格合适。

<Demo id="segmented-tabs" :height="400" />

## 用法

```kotlin
var span by remember { mutableIntStateOf(0) }

AppSegmentedTabs(listOf("日", "周", "月"), span, onTabSelected = { span = it })
```

点一格滑过去；也可以按住滑块拖，经过哪格就切到哪格，不等松手。`onTabSelected` 会在拖动途中回调，里面不要放很重的操作。

## 三种放法

- 直接放在页面上：左右各让 16dp，和页面卡片对齐。
- 放在卡片里：`embedded = true`，左右让 12dp，上下各留 10dp。
- 放在表格、工具条里：`compact = true`，高度 32dp，不带外边距，由外面决定。

选项多、放不下一行时用[胶囊](/components/chip)，它可以横向滚动。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `tabs` | 每格的字；空列表时什么也不画 | 必填 |
| `selectedTabIndex` | 选中第几格 | 必填 |
| `onTabSelected` | 切到第几格 | 必填 |
| `embedded` | 放在卡片里 | `false` |
| `compact` | 矮一档，不带外边距 | `false` |
| `reselectable` | 再点已选中的那格是否也回调 | `false` |
