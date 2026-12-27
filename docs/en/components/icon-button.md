---
title: Icon button
group: controls
order: 2
---

# AppIconButton

A small icon button for the end of a row: delete, favourite, expand. It has no fill at rest and sinks a little when pressed.

<Demo id="icon-button" :height="340" />

## Usage

```kotlin
AppIconButton({ remove(photo) }) { Icon(SoftIcons.Trash.outline, "删除", Modifier.size(22.dp)) }
```

The touch target is at least 40dp however small the icon is. Give the icon a `contentDescription` for screen readers.

Use `GlassToolbarActionButton` in a top bar and [floating tools](/en/components/floating-tools) for a joined group. A [dialog](/en/components/round-dialog) opened by the tap grows out of the button.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `onClick` | Called on tap | required |
| `enabled` | Whether it can be tapped; dimmed when not | `true` |
| `content` | The icon | required |
