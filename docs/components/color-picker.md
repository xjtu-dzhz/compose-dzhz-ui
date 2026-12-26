---
title: 取色器
group: controls
order: 11
---

# 取色器 AppColorPicker

一块方块加一条色相：方块里横着调饱和度、竖着调明度，下面的滑条换色相。

<Demo id="color-picker" :height="400" />

## 用法

```kotlin
var color by remember { mutableStateOf(Color(0xFF3E7BD6)) }

AppColorPicker(color, onColorChanged = { color = it }, Modifier.fillMaxWidth())
```

拖动时不断回调。选出来的颜色总是不透明的，没有透明度一项。

页面上已经有别的地方显示这个颜色时，给 `showPreview = false`，省掉顶上那条预览。

## 在选出的颜色上写字

用户可能选到很浅或很深的颜色。`readableOn` 先看想用的字色够不够清楚，不够就换成黑白里更清楚的那个：

```kotlin
Text("周末行程", color = readableOn(color, preferred = Color.White))
```

还要显示色值、列出常用色时用[取色 ColorField](/components/color-field)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `color` | 现在的颜色 | 必填 |
| `onColorChanged` | 拖动时的新颜色 | 必填 |
| `showPreview` | 顶上显示一条当前颜色 | `true` |
