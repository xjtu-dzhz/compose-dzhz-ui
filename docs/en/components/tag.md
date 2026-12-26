---
title: Tag
group: controls
order: 16
---

# Tag

A small static label for a state or a count. It cannot be tapped.

<Demo id="tag" :height="260" />

## Usage

```kotlin
Tag("草稿")
Tag("已完成", color = SemanticColors.current.success.foreground)
Tag("直播中", color = DzhzTheme.colors.danger, solid = true)
```

Pass a colour for a status: a dot of that colour appears in front, while the text and fill stay grey. Leave it out for categories and counts. `solid` fills the label; keep it for the single most important one on a screen, such as a live stream. For something tappable use a [chip](/en/components/chip); for unread counts use a [count badge](/en/components/count-badge).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | Text | required |
| `color` | Colour of the dot, or of the fill when solid | no dot |
| `solid` | Solid fill | `false` |
