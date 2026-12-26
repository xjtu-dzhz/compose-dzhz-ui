---
title: Swatch row
group: controls
order: 14
---

# SwatchRow

A row of ready-made colours. One tap picks one.

<Demo id="swatch-row" :height="300" />

## Usage

```kotlin
SwatchRow(colors, selected = color, onSelect = { color = it }, more = { showPalette = true })
```

It scrolls sideways when it does not fit. With `more`, a palette button at the end can open the full [color picker](/en/components/color-picker).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `colors` | The colours | required |
| `selected` | The current colour; nothing is ringed if it is not in the list | required |
| `onSelect` | Called with the chosen colour | required |
| `more` | Opens more colours | `null` |
