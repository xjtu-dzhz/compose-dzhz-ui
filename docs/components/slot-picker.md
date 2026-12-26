---
title: 场次格
group: controls
order: 13
---

# 场次格 SlotPicker

一片可以多选的时段、场地或座位。选中的前面写一个对勾，格子随着让宽；约满的划掉、按不动。

<Demo id="slot-picker" :height="340" />

## 用法

```kotlin
SlotPicker(
    labels = slots.map { it.label },
    isSelected = { slots[it] in picked },
    onClick = { toggle(slots[it]) },
    isTaken = { slots[it].full },
)
```

格子的宽度跟着字走，放不下就折行。读屏会把约满的念成「已约满」。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `labels` | 每格的字 | 必填 |
| `isSelected` | 选中了没有 | 必填 |
| `onClick` | 点了第几格 | 必填 |
| `isTaken` | 是不是约满了 | 必填 |
