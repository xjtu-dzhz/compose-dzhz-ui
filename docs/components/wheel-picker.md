---
title: 滚轮
group: controls
order: 9
---

# 滚轮 AppWheelPicker

上下滚动选一个整数，适合时、分这类连续的数。可以甩，停下时总是对齐整格。

<Demo id="wheel-picker" :height="300" />

## 用法

几个滚轮并排放在一行里，用 `weight` 平分宽度：

```kotlin
Row {
    AppWheelPicker(hour, { hour = it }, 0..23, label = "小时", Modifier.weight(1f))
    AppWheelPicker(minute, { minute = it }, 0..59, label = "分钟", Modifier.weight(1f))
}
```

首尾相接地循环；只有三个数或更少时不循环。点上下两格走一步，按住连着走，键盘上下键和鼠标滚轮也能调。每跨过一格回调一次 `onValueChange`。

## 显示文字

`formatter` 决定每个数写成什么，默认补成两位。选的不是数字时，让 `range` 等于列表的下标：

```kotlin
AppWheelPicker(day, { day = it }, days.indices, label = "星期", formatter = { days[it] })
```

选年月日用[日期选择](/components/date-picker)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `value` | 现在的数；超出 `range` 时取最近的 | 必填 |
| `onValueChange` | 滚到哪个数 | 必填 |
| `range` | 可选的范围 | 必填 |
| `label` | 读屏念的名称 | 必填 |
| `enabled` | 能不能滚 | `true` |
| `formatter` | 每个数显示的字 | 补成两位 |
