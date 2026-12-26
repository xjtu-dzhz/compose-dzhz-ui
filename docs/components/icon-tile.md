---
title: 图标底板
group: controls
order: 17
---

# 图标底板 IconTile

列表和卡片左边带浅底的图标。

<Demo id="icon-tile" :height="360" />

## 用法

```kotlin
IconTile(Icons.Default.Map, Accents.Teal.color)
IconTile(Accents.Violet.color, size = 56.dp) { Text("7") }
```

只定大小，圆角和图标按比例跟着变，全应用看着是一套。里面要放首字、表情或小图时用带 `content` 的那个。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `icon` | 图标 | 必填 |
| `color` | 图标的颜色，底是它的淡色 | 必填 |
| `size` | 边长 | `40.dp` |
