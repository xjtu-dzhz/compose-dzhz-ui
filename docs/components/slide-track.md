---
title: 拖动滑条
group: controls
order: 28
---

# 拖动滑条 SlideTrack

按住滑块拖过去，用在拼图验证、滑动确认。

<Demo id="slide-track" :height="360" finger />

## 用法

```kotlin
SlideTrack({ offset }, "向右拖动滑块", onStart = { }, onDrag = { offset = (offset + it.x).coerceIn(0f, far) }, onEnd = { check() }, onCancel = { offset = 0f })
```

位置由外面管，手指的每一下移动原样报出来。选数值用[滑杆](/components/slider)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `offset` | 滑块的位置，像素 | 必填 |
| `hint` | 滑条上的字 | 必填 |
| `onStart` / `onDrag` / `onEnd` | 按下、移动、松手 | 必填 |
| `onCancel` | 被打断 | 必填 |
| `height` | 高度 | `48.dp` |
