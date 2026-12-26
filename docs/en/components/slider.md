---
title: Slider
group: controls
order: 7
---

# AppSlider

Drag to pick a value. While held, the track swells, a light follows the finger and the whole bar leans slightly with it. `AppRangeSlider` has a knob at each end.

<Demo id="slider" :height="440" />

## Usage

```kotlin
var volume by remember { mutableFloatStateOf(0.6f) }

AppSlider(volume, onValueChange = { volume = it })
```

Tap anywhere on the track and the knob slides there. `onValueChange` runs continuously during a drag. Put saving and network requests in `onValueChangeFinished`.

## Fixed stops

`steps` is the number of stops between the two ends, not counting the ends. From 1 to 6 there are six values, so four in between:

```kotlin
AppSlider(people, { people = it }, valueRange = 1f..6f, steps = 4)
```

The knob follows the finger and settles on the nearest stop when released, with a light tick at each stop it passes. If the stops have names, use a [step slider](/en/components/step-slider).

## Precise positioning

For playback progress or paging, pass `precise = true`. The track swells less, does not lean and has no light, and the knob stays exactly under the finger.

## Picking a range

```kotlin
var price by remember { mutableStateOf(200f..600f) }

AppRangeSlider(price, { price = it }, valueRange = 0f..1000f)
```

A touch grabs whichever knob is closer. The two never cross.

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
