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
Tag("管理员", color = DzhzTheme.colors.danger, style = TagStyle.Tint)
Tag("直播中", color = DzhzTheme.colors.danger, style = TagStyle.Solid)
```

Leave the colour out for counts and ordinary categories; the tag is a small grey capsule. With a colour, `style` decides how it is used:

- `Dot`: a dot of that colour, grey text and no fill. For a state such as in progress or done.
- `Tint`: coloured text on a light fill of the same colour. For a role, or for a few categories told apart by colour. The text is darkened or lightened until it is readable, so light and dark themes can share one colour.
- `Solid`: white text on a solid fill. Keep it for the single most important tag on a screen, such as a live stream.

For something tappable use a [chip](/en/components/chip); for unread counts use a [count badge](/en/components/count-badge).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | Text | required |
| `color` | Colour of the dot, tint or solid fill | grey capsule |
| `style` | How the colour is applied | `TagStyle.Dot` |
