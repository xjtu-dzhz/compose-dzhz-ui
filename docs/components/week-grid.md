---
title: 周表
group: lists
order: 19
---

# 周表 WeekGrid

一周的时间格：左边是时段，一列一天，每件事按真实钟点落位。

<Demo id="week-grid" :height="640" finger />

## 用法

```kotlin
WeekGrid(
    days = days, rows = slots,
    items = listOf(WeekItem("paint", 0, from = 8 * 60, to = 9 * 60 + 50, "水彩", Brights.Rose, "东楼 201")),
    onClick = { open(it) }, today = 2, now = 15 * 60 + 20,
)
```

两段之间很长的空档平时收起，有事落进去才展开。同一时间撞上几件，合成一格左右翻。长按出现的内容见[周表预览](/components/week-preview)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `days` / `rows` / `items` | 有哪些天、哪些时段、哪些事 | 必填 |
| `onClick` | 点一格 | 必填 |
| `today` | 今天是第几列，-1 是没有 | `-1` |
| `now` | 现在几点，按距零点的分钟算 | `-1` |
| `spans` | 全天的事 | 空 |
| `menu` | 长按一格出什么 | 没有 |
| `topPadding` / `bottomPadding` | 上下让出多少，跟着内容滚 | `0.dp` |
