---
title: 底栏面板
group: overlay
order: 9
---

# 底栏面板 DockSheet

从底栏长出来的面板：底栏先长成一条输入栏，再往上拉成大半屏、整屏。

<Demo id="dock-sheet" :height="640" finger />

## 用法

```kotlin
val dock = rememberElementAnchor()
val panel = remember { DockSheetState() }

GlassBottomTabs(tabs, selected, { selected = it }, anchor = dock)
DockSheet(panel, visible = open, onDismiss = { open = false }, dock = dock, barHeight = { barHeight }) { bar ->
    if (bar) NoteField() else NoteEditor()
}
```

从头到尾是同一块：打开的一瞬间真底栏藏起来，面板照它的样子接着长大；关闭时原路收回。没有底栏时 `dock` 给 `null`，从屏幕底部长出来。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `state` | 开了多少、在哪一档 | 必填 |
| `visible` / `onDismiss` | 开没开、关掉 | 必填 |
| `dock` | 底栏的锚点 | 必填 |
| `barHeight` | 那一条有多高，像素 | 必填 |
| `floor` | 最矮收到哪一档 | `Bar` |
| `pinned` | 不能收起 | `false` |
| `onOpen` / `onClosed` | 开始打开、完全收起 | `{}` |
