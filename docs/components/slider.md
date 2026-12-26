---
title: 滑杆
group: controls
order: 7
---

# 滑杆 AppSlider

拖动选一个数值。按住时轨道向外撑开，光跟着手指走，整条轻轻偏过去。两头都能拖的是 `AppRangeSlider`。

<Demo id="slider" :height="440" />

## 用法

```kotlin
var volume by remember { mutableFloatStateOf(0.6f) }

AppSlider(volume, onValueChange = { volume = it })
```

点轨道上任意一处，滑块会滑过去。`onValueChange` 在拖动时不断回调；保存、发请求放在 `onValueChangeFinished`。

## 固定几档

`steps` 是两头之间有几个停留点，不含两头。1 到 6 共六档，中间是 4 个：

```kotlin
AppSlider(people, { people = it }, valueRange = 1f..6f, steps = 4)
```

拖动时滑块跟着手指，松手落到最近的一档，每过一档轻震一下。档位各有名字时用[分档滑杆](/components/step-slider)。

## 精确定位

播放进度、翻页这类长条给 `precise = true`：撑开得更少，整条不跟着偏，也没有光，滑块始终贴着手指。

## 选一段范围

```kotlin
var price by remember { mutableStateOf(200f..600f) }

AppRangeSlider(price, { price = it }, valueRange = 0f..1000f)
```

离哪一头近就拖哪一头，两头不会互相越过。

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
