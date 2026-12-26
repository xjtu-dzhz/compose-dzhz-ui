---
title: 取色
group: fields
order: 5
---

# 取色 ColorField

选一个颜色：方块里横向调鲜艳、纵向调明暗，下面一条选色相，再下面是常用色。左上角显示当前颜色和它的十六进制值。

<Demo id="color-field" :height="480" />

## 用法

```kotlin
var color by remember { mutableStateOf(CommonColors.first()) }

ColorField(color, { color = it }, Modifier.fillMaxWidth())
```

拖动过程中每次变化都会调用 `onColorChanged`。需要保存到磁盘时，先存进状态，等用户确认再写。

## 没有透明度

得到的颜色始终不透明，传进来的透明度会被忽略。

## 常用色

`swatches` 默认是 `CommonColors` 的八个颜色，选中的一个外面有一圈同色的环。它们排成一行，不会换行，数量以八个左右为宜。传 `emptyList()` 则不显示这一行。

## 和 AppColorPicker 怎么选

需要常用色和色值时用 ColorField。[AppColorPicker](/components/color-picker) 只有方块和色相条，页面上已经有预览或常用色时用它。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `color` | 当前颜色 | 必填 |
| `onColorChanged` | 颜色变了，拖动中连续调用 | 必填 |
| `modifier` | 修饰 | `Modifier` |
| `swatches` | 常用色 | `CommonColors` |
