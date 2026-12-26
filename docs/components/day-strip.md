---
title: 一排日期
group: controls
order: 20
---

# 一排日期 DayStrip

横着的一排日期，从最近几天里挑一天。选整月的日期用[日期选择](/components/date-picker)。

<Demo id="day-strip" :height="260" finger />

## 用法

```kotlin
DayStrip(
    dates.map { StripDay(weekday(it), "${it.day}", if (it.day == 1) "${it.month} 月" else "") },
    selected = index, onSelect = { index = it }, today = 0,
)
```

选中的那天在外面时自己滚进来。`bottom` 一般只在每月一号写月份。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `days` | 每天的星期、日期、月份 | 必填 |
| `selected` / `onSelect` | 选中哪天 | 必填 |
| `today` | 今天是第几个，数字下面有小点 | `-1` |
