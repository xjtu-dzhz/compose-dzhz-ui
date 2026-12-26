---
title: Touch chart
group: media
order: 1
---

# TouchChart

A chart without axes. The header shows a summary until you hold or slide across the chart, then it shows the name and value of the point under your finger.

<Demo id="touch-chart" :height="380" />

## Usage

```kotlin
val week = remember(steps) { steps.map { ChartPoint(it.day, it.count.toFloat()) } }

TouchChart("Steps this week", "7470 a day", week, format = { it.roundToInt().toString() }, bars = true)
```

Keep `points` in `remember`. The chart plays its opening animation again whenever it gets a new list. Nothing is drawn for an empty list.

The chart has no background or padding of its own. Add them on the card around it.

## Bars or a curve

- `bars = true` draws bars, which suit separate amounts such as steps or spending.
- The default is a smooth curve, which suits values that change continuously, such as temperature or weight. It never overshoots the highest or lowest point.

Bars start from 0. A curve starts from the lowest value so that changes are easier to see. Pass `fromZero = true` when the distance from 0 matters.

## Inside a list

Selection starts after holding for 0.3 seconds or sliding sideways. A gesture that starts vertically is left to the surrounding list, so scrolling still works.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `title` / `summary` | Text on the left and right of the header | required |
| `points` | A name and value for each point, `ChartPoint(label, value)` | required |
| `format` | Turns a value into text | required |
| `height` | Height of the drawing, without the header and labels | `132.dp` |
| `bars` | Draw bars | `false` |
| `fromZero` | Start the vertical range at 0 | same as `bars` |
| `color` | Color | accent color |
