---
title: Slider
group: controls
order: 7
---

# AppSlider

Drag to pick a value. While held, the track swells, a light follows the finger and the whole bar leans slightly with it. `AppRangeSlider` has a knob at each end.

<Demo id="slider" :height="620" />

## Usage

```kotlin
var volume by remember { mutableFloatStateOf(0.6f) }

AppSlider(volume, onValueChange = { volume = it })
```

Tap anywhere on the track and the knob slides there. `onValueChange` runs continuously during a drag. Put saving and network requests in `onValueChangeFinished`.

With keyboard focus, the left and right arrows move one stop at a time, or a twentieth of the range when there are no stops. `onValueChangeFinished` runs when the key is released. Each knob of a range slider takes focus separately.

## Fixed stops

`steps` is the number of stops between the two ends, not counting the ends. From 1 to 6 there are six values, so four in between:

```kotlin
AppSlider(people, { people = it }, valueRange = 1f..6f, steps = 4)
```

The knob is drawn to a nearby stop, takes a little more pull to leave and stretches in between. It settles on the nearest stop when released, with a light tick at each stop it passes.

## Precise positioning

For playback progress or paging, pass `precise = true`. The track swells less, does not lean and has no light, and the knob stays exactly under the finger.

## Picking a range

```kotlin
var price by remember { mutableStateOf(200f..600f) }

AppRangeSlider(price, { price = it }, valueRange = 0f..1000f)
```

A touch grabs whichever knob is closer. The two never cross. `steps` works here too, for example to pick a range of class periods:

```kotlin
AppRangeSlider(periods, { periods = it }, valueRange = 1f..11f, steps = 9)
```

## Named stops

Pass a name for each stop. The current stop is written at the top right and all stops are listed below. The text changes at the halfway point, but the choice is made only on release. That is when `onSelect` runs.

```kotlin
AppSlider(listOf("Window", "Middle", "Aisle"), seat, onSelect = { seat = it }, title = "Seat", filled = false)
```

If the options are not a scale from low to high, pass `filled = false`. The track is not filled from the left and takes a light tint of the accent color instead. Leave it out for scales such as intensity or text size.

`suffix` is text shared by every stop. When the stop changes, only the part before it is animated. No space is added, so include one if the language needs it.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `value` | The current value; a range for `AppRangeSlider` | required |
| `onValueChange` | Receives new values during a drag | required |
| `enabled` | Whether it responds | `true` |
| `valueRange` | Minimum to maximum | `0f..1f` |
| `steps` | Number of stops between the ends; `0` is continuous | `0` |
| `onValueChangeFinished` | Runs once after release | `null` |
| `precise` | Precise positioning, `AppSlider` only | `false` |
| `colors` | `AppSliderColors(fill, track, knob)`, for use over video; `AppSlider` only | `null`, from the theme |

### Named stops

| Parameter | Description | Default |
| --- | --- | --- |
| `options` | Name of each stop, low to high, at least two | required |
| `selected` | Index of the current stop | required |
| `onSelect` | Receives the index on release | required |
| `title` | Text at the top left, also read by screen readers | `""` |
| `suffix` | Text shared by every stop | `""` |
| `filled` | Fill the track up to the knob | `true` |
| `enabled` | Whether it responds | `true` |
