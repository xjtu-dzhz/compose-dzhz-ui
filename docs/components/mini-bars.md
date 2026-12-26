---
title: 小柱子
group: media
order: 9
---

# 小柱子 MiniBars

一排没有坐标的小柱子，可以分几段颜色。看走势、要读数的用[走势图](/components/touch-chart)。

<Demo id="mini-bars" :height="320" finger />

## 用法

```kotlin
MiniBars(weeks.map { MiniBar(listOf(it.runs.toFloat() to DzhzTheme.colors.accent), it.name) }, max = 7f, isPicked = { it == picked }, onPick = { picked = it })
```

给了 `onPick` 能点，也能按住横着划。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `bars` | 每根的分段和名字 | 必填 |
| `max` | 顶到头是多少 | 必填 |
| `columns` | 一行几根，多了折行 | 全部 |
| `isPicked` / `onPick` | 哪几根亮着、点了哪根 | 没有 |
| `height` | 高度 | `64.dp` |
