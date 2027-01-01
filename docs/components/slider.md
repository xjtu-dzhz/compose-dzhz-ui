---
title: 滑杆
group: controls
order: 7
---

# 滑杆 AppSlider

拖动选一个数值。按住时轨道向外撑开，光跟着手指走，整条轻轻偏过去。两头都能拖的是 `AppRangeSlider`。

<Demo id="slider" :height="620" />

## 用法

```kotlin
var volume by remember { mutableFloatStateOf(0.6f) }

AppSlider(volume, onValueChange = { volume = it })
```

点轨道上任意一处，滑块会滑过去。`onValueChange` 在拖动时不断回调；保存、发请求放在 `onValueChangeFinished`。

键盘按 Tab 选中后，左右键每次移动一档，没有档位的移动二十分之一，松开按键时回调 `onValueChangeFinished`。两头都能拖的，每一头单独选中。

## 固定几档

`steps` 是两头之间有几个停留点，不含两头。1 到 6 共六档，中间是 4 个：

```kotlin
AppSlider(people, { people = it }, valueRange = 1f..6f, steps = 4)
```

拖动时滑块靠近一档会吸过去，要离开得多拉一点，两档之间会拉长；松手落到最近的一档，每过一档轻震一下。

## 精确定位

播放进度、翻页这类长条给 `precise = true`：撑开得更少，整条不跟着偏，也没有光，滑块始终贴着手指。

## 选一段范围

```kotlin
var price by remember { mutableStateOf(200f..600f) }

AppRangeSlider(price, { price = it }, valueRange = 0f..1000f)
```

离哪一头近就拖哪一头，两头不会互相越过。同样可以给 `steps` 固定成几档，例如选第几节到第几节：

```kotlin
AppRangeSlider(periods, { periods = it }, valueRange = 1f..11f, steps = 9)
```

## 每一档有名字

给出每一档的名字，右上角写着此刻是哪一档，下面列出全部档位。右上角的字过了一半就换，松手才算选中，`onSelect` 只在这时回调。

```kotlin
AppSlider(listOf("靠窗", "中间", "过道"), seat, onSelect = { seat = it }, title = "座位", filled = false)
```

几种并列、没有高低之分时给 `filled = false`，轨道不从左边填色，整条淡淡染上主题色。有高低的（强度、字号）不用给。

`suffix` 是每一档后面都一样的字，换档时只有前面变的部分有动画。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `value` | 现在的值；`AppRangeSlider` 是一段范围 | 必填 |
| `onValueChange` | 拖动时的新值 | 必填 |
| `enabled` | 能不能拖 | `true` |
| `valueRange` | 最小到最大 | `0f..1f` |
| `steps` | 两头之间的停留点个数，`0` 是连续的 | `0` |
| `onValueChangeFinished` | 松手后回调一次 | `null` |
| `precise` | 精确定位，只有 `AppSlider` 有 | `false` |
| `colors` | `AppSliderColors(fill, track, knob)`，浮在视频画面上时用；只有 `AppSlider` 有 | `null`，跟随主题 |

### 有名字的档位

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `options` | 每档的名字，从低到高，至少两档 | 必填 |
| `selected` | 现在是第几档 | 必填 |
| `onSelect` | 松手后选中第几档 | 必填 |
| `title` | 左上角的字，读屏也念它 | `""` |
| `suffix` | 每档后面相同的字 | `""` |
| `filled` | 从左边填色到滑块 | `true` |
| `enabled` | 能不能拖 | `true` |
