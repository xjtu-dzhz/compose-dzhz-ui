---
title: Pen bar
group: controls
order: 30
---

# PenBar

A toolbar for drawing: pen colours, width, undo and redo.

<Demo id="pen-bar" :height="320" finger />

## Usage

```kotlin
PenBar(pens, selected, { selected = it }, width = width, onWidth = { width = it }, onUndo = { undo() }, canUndo = strokes.isNotEmpty())
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `colors` | Pen colours | required |
| `selected` / `onSelect` | Selected pen | required |
| `width` / `onWidth` | Width; leave out to hide it | `null` |
| `onUndo` / `onRedo` | Undo and redo; leave out to hide them | `null` |
| `title` | Text in front, such as a page number | `null` |
