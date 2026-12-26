---
title: 圆点和图例
group: lists
order: 13
---

# 圆点和图例 Dot、Legend

小圆点标分类和状态，图例说明每种颜色是什么。

<Demo id="legend" :height="400" />

## 用法

```kotlin
Dot(Accents.Teal.color)
Legend(
    listOf(LegendItem("步行", teal), LegendItem("骑行", amber)),
    picked = kind, onPick = { kind = it },
)
```

给了 `onPick` 图例就能点，图上怎么突出由你画。图上画的不是圆点时，把同样的画法给 `LegendItem` 的 `mark`，图例和图才对得上。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `items` | 每一项的名字和颜色 | 必填 |
| `picked` | 点中第几项 | `-1` |
| `onPick` | 点了第几项，取消是 -1 | `null` |
