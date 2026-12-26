---
title: 取色点
group: controls
order: 14
---

# 取色点 SwatchRow

一排现成的颜色，点一下就选好。

<Demo id="swatch-row" :height="300" />

## 用法

```kotlin
SwatchRow(colors, selected = color, onSelect = { color = it }, more = { showPalette = true })
```

放不下时横着滑。给了 `more`，最后会多一颗调色盘，用来打开完整的[取色面板](/components/color-picker)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `colors` | 有哪些颜色 | 必填 |
| `selected` | 现在选的，不在里面时都不圈 | 必填 |
| `onSelect` | 选了哪个 | 必填 |
| `more` | 打开更多颜色 | `null` |
