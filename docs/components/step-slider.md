---
title: 分档滑杆
group: controls
order: 8
---

# 分档滑杆 StepSlider

只有几档、每档都有名字的滑杆，例如强度、字号。右上角写着此刻是哪一档，下面列出全部档位。

<Demo id="step-slider" :height="420" />

## 用法

```kotlin
var level by remember { mutableIntStateOf(1) }

StepSlider(listOf("低", "中", "高"), level, onSelect = { level = it }, title = "锻炼", suffix = "强度")
```

`suffix` 是每一档后面都一样的字。换档时只有前面变的部分有动画，后面不动。

## 拖动

靠近一档时滑块会贴上去，离开要多拉一点，两档之间很快滑过。右上角的字过了一半就换，但松手才算选中，`onSelect` 只在这时回调。

## 并列的几种

档位没有高低之分时给 `filled = false`，轨道不从左边填色。

```kotlin
StepSlider(listOf("靠窗", "中间", "过道"), seat, { seat = it }, title = "座位", filled = false)
```

数值多、不用给每档起名字时用[滑杆](/components/slider)的 `steps`。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `options` | 每档的名字，从低到高，至少两档 | 必填 |
| `selected` | 现在是第几档 | 必填 |
| `onSelect` | 松手后选中第几档 | 必填 |
| `title` | 左上角的字，读屏也念它 | `""` |
| `suffix` | 每档后面相同的字 | `""` |
| `filled` | 从左边填色到滑块 | `true` |
| `enabled` | 能不能拖 | `true` |
