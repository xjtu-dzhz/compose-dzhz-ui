---
title: 座位格
group: controls
order: 27
---

# 座位格 SeatCell

座位列表里的一格，分得清空着、有人、我的和收藏。

<Demo id="seat-cell" :height="360" />

## 用法

```kotlin
LazyVerticalGrid(GridCells.Adaptive(72.dp)) {
    items(seats) { SeatCell(it.name, it.state, { pick(it) }, selected = it.name == picked, favorite = it.name in favorites) }
}
```

有人的座位点不动，仍能长按收藏。只分「能选」和「约满」时用[时段选择](/components/slot-picker)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `label` | 座位号 | 必填 |
| `state` | 现在怎样 | 必填 |
| `onClick` | 选它 | 必填 |
| `selected` | 选中了 | `false` |
| `favorite` | 收藏了 | `false` |
| `onLongClick` | 长按 | `null` |
