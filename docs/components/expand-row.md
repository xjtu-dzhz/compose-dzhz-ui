---
title: 展开收起
group: lists
order: 11
---

# 展开收起 ExpandRow

点一下在下面展开内容的一行。

<Demo id="expand-row" :height="440" />

## 用法

```kotlin
SolidCard {
    ExpandRow("第一天", expanded, { expanded = !expanded }, summary = "海边日落") {
        Photos()
    }
}
```

箭头转半圈，读屏会念已展开或已收起。头部要自己排时，用 `ExpandArrow` 画箭头、`ExpandBody` 包展开的内容，动画是同一套。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` | 标题 | 必填 |
| `expanded` | 开着没有 | 必填 |
| `onToggle` | 点了这一行 | 必填 |
| `summary` | 标题下面的说明 | `null` |
| `leading` | 标题前面 | `null` |
| `trailing` | 箭头前面 | `null` |
| `content` | 展开的内容 | 必填 |
