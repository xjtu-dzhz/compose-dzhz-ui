---
title: Dock sheet
group: overlay
order: 9
---

# DockSheet

A panel that grows out of the bottom bar: first an input bar, then most of the screen, then all of it.

<Demo id="dock-sheet" :height="640" finger />

## Usage

```kotlin
val dock = rememberElementAnchor()
val panel = remember { DockSheetState() }

GlassBottomTabs(tabs, selected, { selected = it }, anchor = dock)
DockSheet(panel, visible = open, onDismiss = { open = false }, dock = dock, barHeight = { barHeight }) { bar ->
    if (bar) NoteField() else NoteEditor()
}
```

It is one block throughout. When it opens, the real bar hides and the panel continues from its shape; closing goes back the same way. Without a bottom bar pass `null` as `dock` and it grows from the bottom edge.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `state` | How far open and at which stop | required |
| `visible` / `onDismiss` | Visibility and dismissal | required |
| `dock` | Anchor of the bottom bar | required |
| `barHeight` | Height of the bar in pixels | required |
| `floor` | Lowest stop | `Bar` |
| `pinned` | Cannot be closed | `false` |
| `onOpen` / `onClosed` | Opening started, fully closed | `{}` |
