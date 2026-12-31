---
title: Color field
group: fields
order: 5
---

# ColorField

Picks a color. Type a hex value at the top, drag across the square for saturation and down for brightness, use the strip for hue, or tap one of the common colors.

<Demo id="color-field" :height="520" />

## Usage

```kotlin
var color by remember { mutableStateOf(CommonColors.first()) }

ColorField(color, { color = it }, Modifier.fillMaxWidth())
```

`onColorChanged` runs on every change during a drag. Keep the value in state and write it to disk when the user confirms.

## Typing a hex value

`#RRGGBB`, `RRGGBB` and `#RGB` are accepted. Six digits take effect at once. Three digits take effect when Done is pressed or the field loses focus, because a six-digit value also has three digits halfway through. While the text is incomplete, the color stays as it is and `onColorChanged` is not called. Leaving the field puts the current value back. `color` is therefore always valid and needs no checking.

`label` is the title of the field. If the page already shows the color, pass `hex = false` to leave the field out.

## No transparency

The result is always opaque, and any alpha in the color you pass is ignored.

## Common colors

`swatches` defaults to the eight colors in `CommonColors`. The selected one has a ring of its own color around it. They sit in a single row that does not wrap, so keep to about eight. Pass `emptyList()` to hide the row.

For just a row of ready-made colors, use [SwatchRow](/en/components/swatch-row).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `color` | The current color | required |
| `onColorChanged` | Runs on change, repeatedly during a drag | required |
| `modifier` | Modifier | `Modifier` |
| `swatches` | Common colors | `CommonColors` |
| `hex` | Show the hex field | `true` |
| `label` | Title of the hex field | `""` |
