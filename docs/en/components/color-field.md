---
title: Color field
group: fields
order: 5
---

# ColorField

Picks a color. Drag across the square for saturation and down for brightness, use the strip for hue, or tap one of the common colors. The current color and its hex value are shown at the top.

<Demo id="color-field" :height="480" />

## Usage

```kotlin
var color by remember { mutableStateOf(CommonColors.first()) }

ColorField(color, { color = it }, Modifier.fillMaxWidth())
```

`onColorChanged` runs on every change during a drag. Keep the value in state and write it to disk when the user confirms.

## No transparency

The result is always opaque, and any alpha in the color you pass is ignored.

## Common colors

`swatches` defaults to the eight colors in `CommonColors`. The selected one has a ring of its own color around it. They sit in a single row that does not wrap, so keep to about eight. Pass `emptyList()` to hide the row.

## ColorField or AppColorPicker

Use ColorField when you want common colors and the hex value. [AppColorPicker](/en/components/color-picker) has only the square and a hue slider, which suits pages that already show a preview or a set of colors.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `color` | The current color | required |
| `onColorChanged` | Runs on change, repeatedly during a drag | required |
| `modifier` | Modifier | `Modifier` |
| `swatches` | Common colors | `CommonColors` |
