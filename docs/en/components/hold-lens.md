---
title: Hold lens
group: media
order: 2
---

# HoldLens

Hold the content and a magnifier appears above your finger, showing what is underneath it. Drag to look around and let go to select. Use it for small, dense content that a finger would cover, such as a seat map.

<Demo id="hold-lens" :height="420" />

## Usage

HoldLens only reports where the finger is. You decide which item that is, and highlight it in the content.

```kotlin
var under by remember { mutableStateOf<Seat?>(null) }

HoldLens(
    onMove = { under = seatAt(it) },
    onPick = { under?.let(::choose); under = null },
    onCancel = { under = null },
) {
    SeatMap(highlighted = under)
}
```

`onMove` runs from the moment the hold begins. Positions are in pixels from the top left corner of the content. If the gesture is interrupted, `onCancel` runs and nothing is selected.

## Other gestures

Until the hold begins, taps and swipes go to the content and the surrounding list as usual. The lens sits above the finger and moves to the side when there is no room.

To zoom and pan the whole content, use [ZoomableBox](/en/components/zoomable-box).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `onMove` | Where the finger is | required |
| `onPick` | Runs on release | required |
| `onCancel` | Runs if the gesture is interrupted | does nothing |
| `enabled` | Whether holding shows the lens | `true` |
| `lens` | Diameter of the lens | `132.dp` |
| `zoom` | Magnification | `2f` |
| `fill` | Background of the lens. Match it to what is behind the content | card color |
