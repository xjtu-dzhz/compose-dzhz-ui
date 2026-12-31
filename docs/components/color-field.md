---
title: 取色
group: fields
order: 5
---

# 取色 ColorField

选一个颜色：最上面一格是十六进制色值，可以直接填；方块里横向调鲜艳、纵向调明暗，下面一条选色相，再下面是常用色。

<Demo id="color-field" :height="520" />

## 用法

```kotlin
var color by remember { mutableStateOf(CommonColors.first()) }

ColorField(color, { color = it }, Modifier.fillMaxWidth())
```

拖动过程中每次变化都会调用 `onColorChanged`。需要保存到磁盘时，先存进状态，等用户确认再写。

## 填色值

认 `#RRGGBB`、`RRGGBB` 和 `#RGB`。填满六位时立即生效；三位的在按下完成键或离开输入框后生效，因为六位色值输入到一半也正好是三位。输入到一半、还认不出时，颜色保持不变，也不会调用 `onColorChanged`；离开输入框后写回当前的色值。因此 `color` 始终是有效的颜色，外面不用再检查。

`label` 是这一格的标题。页面上已经显示着这个颜色时，给 `hex = false` 去掉这一格。

## 没有透明度

得到的颜色始终不透明，传进来的透明度会被忽略。

## 常用色

`swatches` 默认是 `CommonColors` 的八个颜色，选中的一个外面有一圈同色的环。它们排成一行，不会换行，数量以八个左右为宜。传 `emptyList()` 则不显示这一行。

只要一排现成的颜色时用[取色点 SwatchRow](/components/swatch-row)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `color` | 当前颜色 | 必填 |
| `onColorChanged` | 颜色变了，拖动中连续调用 | 必填 |
| `modifier` | 修饰 | `Modifier` |
| `swatches` | 常用色 | `CommonColors` |
| `hex` | 显示色值那一格 | `true` |
| `label` | 色值那一格的标题 | `""` |
