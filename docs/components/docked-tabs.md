---
title: 顶栏切换条
group: page
order: 7
---

# 顶栏切换条 DockedPageTabs

挂在顶栏下沿的切换条，和顶栏是同一块玻璃。标题照常折叠，切换条始终留在屏幕上。

<Demo id="docked-tabs" :height="560" finger />

## 用法

放进 `PageScaffold` 的 `bottomContent`：

```kotlin
PageScaffold(
    "账单",
    scrollBehavior = bar,
    bottomContent = { DockedPageTabs(tabs, tab, { tab = it }, Modifier.padding(bottom = 8.dp)) },
) { padding ->
    AppTabPager(tabs.size, tab, { tab = it }) { page -> BillList(page, padding.toPaddingValues()) }
}
```

可以点，也可以按住滑块拖。宽屏上切换条限宽居中，不会拉满整屏。

## 选哪一种

- 不在顶栏里，放在卡片或正文中：直接用[切换条](/components/segmented-tabs)。
- 选项多、长短不一：用[筛选胶囊](/components/chip)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `tabs` | 每一格的文字 | 必填 |
| `selectedTabIndex` | 选中第几格 | 必填 |
| `onTabSelected` | 选了哪一格 | 必填 |
| `modifier` | 常用来留出下边距 | `Modifier` |
