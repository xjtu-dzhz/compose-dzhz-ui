---
title: 画笔栏
group: controls
order: 30
---

# 画笔栏 PenBar

写字画画时的工具条：笔色、笔宽、撤销和重做。

<Demo id="pen-bar" :height="320" finger />

## 用法

```kotlin
PenBar(pens, selected, { selected = it }, width = width, onWidth = { width = it }, onUndo = { undo() }, canUndo = strokes.isNotEmpty())
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `colors` | 有哪些笔色 | 必填 |
| `selected` / `onSelect` | 选中哪支 | 必填 |
| `width` / `onWidth` | 笔宽，不给就不能调 | `null` |
| `onUndo` / `onRedo` | 撤销、重做，不给就没有 | `null` |
| `title` | 最前面的一句，例如页码 | `null` |
