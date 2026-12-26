---
title: 数字格子
group: controls
order: 12
---

# 数字格子 NumberGrid

一片可以点选的小格，用在星期、周次、节次这种又短又多的选项。

<Demo id="number-grid" :height="420" />

## 用法

```kotlin
NumberGrid(
    labels = List(18) { "${it + 1}" },
    isSelected = { it in weeks },
    onClick = { weeks = if (it in weeks) weeks - it else weeks + it },
    columns = 6, marked = thisWeek, faded = { it !in busyWeeks },
)
```

只能选一个时给 `single = true`，读屏会按单选念，否则按开关念。`marked` 标出「现在」那格，没选中时字是主色。`faded` 的格子变淡，仍然能点。

长短不一的选项用[场次格](/components/slot-picker)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `labels` | 每格的字 | 必填 |
| `isSelected` | 第几格选中了 | 必填 |
| `onClick` | 点了第几格 | 必填 |
| `columns` | 一行几格 | `7` |
| `single` | 只能选一个 | `false` |
| `marked` | 标出来的那格 | `-1` |
| `faded` | 哪几格淡一些 | `{ false }` |
| `cellHeight` | 一格多高 | `40.dp` |
