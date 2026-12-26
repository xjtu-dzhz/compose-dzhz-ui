---
title: Color picker
group: controls
order: 11
---

# AppColorPicker

A square and a hue strip. Move across the square for saturation and up or down for brightness, and use the strip below to change the hue.

<Demo id="color-picker" :height="400" />

## Usage

```kotlin
var color by remember { mutableStateOf(Color(0xFF3E7BD6)) }

AppColorPicker(color, onColorChanged = { color = it }, Modifier.fillMaxWidth())
```

It calls back continuously during a drag. The result is always opaque; there is no alpha control.

If the page already shows the color somewhere, pass `showPreview = false` to drop the preview bar at the top.

## Text on the chosen color

People may pick very light or very dark colors. `readableOn` keeps your preferred text color if it is clear enough, and otherwise switches to black or white, whichever reads better:

```kotlin
Text("Weekend trip", color = readableOn(color, preferred = Color.White))
```

If you also need the hex value and a set of common colors, use [ColorField](/en/components/color-field).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `color` | The current color | required |
| `onColorChanged` | Receives new colors during a drag | required |
| `showPreview` | Show a bar with the current color at the top | `true` |
