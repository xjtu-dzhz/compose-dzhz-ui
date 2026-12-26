---
title: Slide track
group: controls
order: 28
---

# SlideTrack

Drag the handle across, for puzzle checks or slide to confirm.

<Demo id="slide-track" :height="360" finger />

## Usage

```kotlin
SlideTrack({ offset }, "向右拖动滑块", onStart = { }, onDrag = { offset = (offset + it.x).coerceIn(0f, far) }, onEnd = { check() }, onCancel = { offset = 0f })
```

The position is yours to keep; every finger movement is reported as is. To pick a value use a [slider](/en/components/slider).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `offset` | Handle position in pixels | required |
| `hint` | Text on the track | required |
| `onStart` / `onDrag` / `onEnd` | Press, move and release | required |
| `onCancel` | Interrupted | required |
| `height` | Height | `48.dp` |
