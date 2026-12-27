---
title: Icons
group: controls
order: 31
---

# SoftIcons

The built-in icon set. Every icon shares one stroke width, one set of corners and one visual size, and each has its own motion when selected.

<Demo id="soft-icons" :height="620" />

## Usage

```kotlin
Icon(SoftIcons.Search.outline, "Search")
IconTile(SoftIcons.Map.duo, Accents.Teal.color)
FillIcon(SoftIcons.Star, on = starred, contentDescription = "Star")
```

Each icon comes in three forms: `outline` is the line drawing, `duo` adds a light fill of the same colour, and `solid` is the filled shape without its inner lines. Use `FillIcon` when the icon can be selected.

## Selection

When `on` becomes `true`, colour rises from the bottom while the icon moves once: the ball bounces and makes a full turn, the eye blinks, the umbrella closes and opens. Inner lines are cut out and outer lines stay. Icons made only of lines, such as arrows and the plus sign, get bolder.

Deselecting returns to the outline without replaying the motion. When reduced motion is on, only the colour changes.

## Your own icons

```kotlin
val Leaf = SoftIcon("Leaf", body = "M5 19C5 10 10 5 19 5C19 14 14 19 5 19Z", line = "M5 19L13 11")
```

The canvas is 24 by 24. `body` is the closed shape and `line` holds the remaining strokes, both as SVG path data; stroking is done for you. Set `autoMirror` to `true` for icons with a direction, so they flip in right-to-left layouts.

## Parameters

Parameters of `FillIcon`:

| Parameter | Description | Default |
| --- | --- | --- |
| `icon` | The icon | required |
| `on` | Whether it is selected | required |
| `contentDescription` | Text for screen readers; pass `null` when a label sits next to it | required |
| `tint` | Colour when selected | accent |
| `size` | Side length | `24.dp` |
