---
title: 图标
group: controls
order: 31
---

# 图标 SoftIcons

库里自带的一套图标，线条粗细、圆角和大小统一，选中时会做各自的动作。

<Demo id="soft-icons" :height="620" />

## 用法

```kotlin
Icon(SoftIcons.Search.outline, "搜索")
IconTile(SoftIcons.Map.duo, Accents.Teal.color)
FillIcon(SoftIcons.Star, on = starred, contentDescription = "收藏")
```

同一个图标有三种样子：`outline` 是线条，`duo` 在里面多填一层淡的同色，`solid` 只有填满的身子、没有里面的线。需要切换选中状态时用 `FillIcon`。

## 选中效果

`on` 变成 `true` 时，颜色从底下灌满，图标同时动一次：球弹起来转一圈，眼睛眨一下，伞收拢再撑开。里面的线会镂空，外面的线保留；箭头、加号这类只有线条的图标会变粗。

取消选中时直接退回线条，不重放动作。系统要求减弱动效时，只有颜色变化。

## 自己的图标

```kotlin
val Leaf = SoftIcon("Leaf", body = "M5 19C5 10 10 5 19 5C19 14 14 19 5 19Z", line = "M5 19L13 11")
```

画布 24 见方，`body` 是闭合的外形，`line` 是其余的线，都写 SVG 路径，不用自己描边。有方向的图标把 `autoMirror` 设为 `true`，从右往左排版时会翻转。

## 参数

`FillIcon` 的参数：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `icon` | 图标 | 必填 |
| `on` | 是否选中 | 必填 |
| `contentDescription` | 读屏念的文字，旁边已有文字时给 `null` | 必填 |
| `tint` | 选中后的颜色 | 主色 |
| `size` | 边长 | `24.dp` |
