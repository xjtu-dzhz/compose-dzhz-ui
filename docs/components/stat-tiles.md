---
title: 数据格
group: lists
order: 12
---

# 数据格 StatTiles

一排数据格，数字是主角。能点时，选中的那格变宽，颜色从手指按下的地方漫开。

<Demo id="stat-tiles" :height="420" />

## 用法

```kotlin
StatTiles(
    listOf(
        StatItem("想法", "12", Accents.Amber.color),
        StatItem("问题", "5", Accents.Rose.color),
    ),
    selected = filter, onSelect = { filter = it },
)
```

再点一次取消，`onSelect` 收到 -1。不给 `onSelect` 就只是看的。数字变了会滚动，是 0 的那格退一档，仍然能点。

数字平时是正文色，选中才变色。有一两个最要紧的，用 `emphasized` 让它一直是主题色：

```kotlin
StatTiles(listOf(StatItem("张数", "3"), StatItem("剩余面额", "¥45.00", emphasized = true)))
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `items` | 每格的名字、数字、颜色，要不要强调 | 必填 |
| `selected` | 选中第几格 | `-1` |
| `onSelect` | 选了第几格 | `null` |
