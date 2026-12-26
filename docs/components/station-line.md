---
title: 站点线
group: lists
order: 14
---

# 站点线 StationLine

竖着的一串站点，走过的一段灌上颜色。行程、办理进度都可以用。

<Demo id="station-line" :height="460" />

## 用法

```kotlin
StationLine(
    listOf(Station("东门", "8:00"), Station("湖边", "8:20", "停 5 分钟"), Station("山脚", "8:45")),
    at = 1.4f,
)
```

`at` 是走到哪里，1.4 表示过了第二站、走到去第三站的四成；负数是还没出发。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `stations` | 站点，各有名字、时间、说明 | 必填 |
| `at` | 走到哪里 | `-1f` |
| `color` | 走过那段的颜色 | 主色 |
