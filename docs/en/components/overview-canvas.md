---
title: Overview canvas
group: media
order: 16
---

# OverviewCanvas

Explore a large custom drawing such as a seating plan or a gallery floor plan. For a single image with pan and zoom, use [ZoomableBox](/en/components/zoomable-box).

<Demo id="overview-canvas" :height="440" />

## Usage

```kotlin
OverviewCanvas(
    contentSize = Size(800f, 400f),
    modifier = Modifier.fillMaxWidth().height(240.dp),
    resetLabel = "Show full plan",
) {
    drawCircle(Color.Blue, radius = 40f, center = Offset(200f, 100f))
}
```

## Drawing coordinates

Give the canvas a bounded width and height. It centers the entire drawing at its original aspect ratio. Both drawing scopes report `contentSize` as their `size`. Taps use the same coordinates, so the center of the circle above stays at `(200, 100)` at any zoom level. Taps outside the drawing are ignored.

## Navigation

Pinch or rotate with two fingers, then drag with one finger to pan. With a mouse, hold Ctrl and scroll to zoom. Double-tap the full view to zoom in up to 2.5×. Double-tap again to reset.

The top-left overview stays upright and outlines the visible area. Tap it to reset before it fades out after two seconds of inactivity.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `contentSize` | Original dimensions, both positive and finite | required |
| `modifier` | Canvas bounds | `Modifier` |
| `key` | Change to reset the view for a new drawing | `Unit` |
| `maxZoom` | Maximum zoom relative to the full view, at least 1 | `6f` |
| `resetLabel` | Accessibility label for the overview | `LocalUiWords.current.resetOverview` |
| `onTap` | Receives a point in drawing coordinates | `null` |
| `drawOverview` | Optional simplified drawing for the overview. Falls back to `draw` | `null` |
| `draw` | Draws the main view | required |
