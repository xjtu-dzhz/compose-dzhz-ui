---
title: Step slider
group: controls
order: 8
---

# StepSlider

A slider with a few named stops, such as intensity or text size. The current stop is written at the top right and all stops are listed below.

<Demo id="step-slider" :height="420" />

## Usage

```kotlin
var level by remember { mutableIntStateOf(1) }

StepSlider(listOf("Low", "Medium", "High"), level, onSelect = { level = it }, title = "Workout", suffix = " intensity")
```

`suffix` is text shared by every stop. When the stop changes, only the part before it is animated. No space is added, so include one if the language needs it.

## Dragging

The knob is drawn to a nearby stop, takes a little more pull to leave, and moves quickly in between. The text at the top right changes at the halfway point, but the choice is made only on release. That is when `onSelect` runs.

## Options without an order

If the options are not a scale from low to high, pass `filled = false` and the track is not filled from the left.

```kotlin
StepSlider(listOf("Window", "Middle", "Aisle"), seat, { seat = it }, title = "Seat", filled = false)
```

For many values that do not need names, use the `steps` parameter of the [slider](/en/components/slider).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `options` | Name of each stop, low to high, at least two | required |
| `selected` | Index of the current stop | required |
| `onSelect` | Receives the index on release | required |
| `title` | Text at the top left, also read by screen readers | `""` |
| `suffix` | Text shared by every stop | `""` |
| `filled` | Fill the track up to the knob | `true` |
| `enabled` | Whether it responds | `true` |
