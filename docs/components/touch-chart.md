---
title: 划着看的图表
group: media
order: 1
---

# 划着看的图表 TouchChart

一张没有坐标轴的走势图。平时标题行写概要，按住或横着划时换成手指处那一点的名字和数字，松手恢复。

<Demo id="touch-chart" :height="380" />

## 用法

```kotlin
val week = remember(steps) { steps.map { ChartPoint(it.day, it.count.toFloat()) } }

TouchChart("本周步数", "日均 7470", week, format = { it.roundToInt().toString() }, bars = true)
```

`points` 要用 `remember` 记住。每次传入新的列表，图表都会重新播放一次出现的动画。列表为空时什么都不显示。

图表自己没有底色和边距，放进卡片时由外面给。

## 柱子还是曲线

- `bars = true` 是柱子，适合步数、花费这类各自独立的数。
- 默认是平滑曲线，适合气温、体重这类连续变化的数。曲线不会冲过最高和最低点。

柱子默认从 0 画起。曲线默认从最小值画起，起伏更明显；需要看出和 0 的距离时给 `fromZero = true`。

## 放在列表里

按住 0.3 秒，或者横着划，才开始选点。先竖着动就把这次手势让给外面的列表，不影响滚动。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` / `summary` | 标题行左侧、右侧的字 | 必填 |
| `points` | 每一点的名字和数字，`ChartPoint(label, value)` | 必填 |
| `format` | 数字怎么写 | 必填 |
| `height` | 图的高度，不含标题行和下面的名字 | `132.dp` |
| `bars` | 画成柱子 | `false` |
| `fromZero` | 纵向从 0 画起 | 和 `bars` 相同 |
| `color` | 颜色 | 主题色 |
