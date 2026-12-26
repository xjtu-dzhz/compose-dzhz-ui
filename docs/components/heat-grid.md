---
title: 热力格
group: media
order: 10
---

# 热力格 HeatGrid

一行一个名字，格子颜色越深，数值越大。

<Demo id="heat-grid" :height="360" finger />

## 用法

```kotlin
HeatGrid(rooms, hours, value = { r, c -> use[r][c] }, picked = hour..hour, onPick = { hour = it })
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `rows` / `columns` | 行和列的名字 | 必填 |
| `value` | 0 到 1 | 必填 |
| `text` | 格子里写的数 | 空 |
| `picked` | 哪几列亮着 | 全部 |
| `marked` | 打小点的那一列 | `-1` |
| `onPick` | 点或划到哪列 | `null` |
