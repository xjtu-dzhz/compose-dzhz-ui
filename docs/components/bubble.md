---
title: 气泡
group: feedback
order: 12
---

# 气泡 Bubble

一句话的气泡，朝着说话人的那个角收小。

<Demo id="bubble" :height="340" />

## 用法

```kotlin
Bubble(tail = BubbleTail.BottomStart) { Text("周末去河边吗？") }
Bubble(tail = BubbleTail.BottomEnd, color = DzhzTheme.colors.accent) { Text("好，几点？") }
```

字的颜色按底色自动选。浮在内容上面时给 `floating`。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `tail` | 说话人在哪个角 | `None` |
| `color` | 底色 | 卡片色 |
| `floating` | 带一层淡影子 | `false` |
| `onClick` / `onLongClick` | 点、长按 | `null` |
