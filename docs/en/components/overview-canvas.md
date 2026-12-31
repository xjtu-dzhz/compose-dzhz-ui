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

Pinch or rotate with two fingers, then drag with one finger to pan. With a mouse, hold Ctrl (Command on macOS) and scroll to zoom. Until you reach a pan limit, the same point stays under the midpoint of your fingers or the pointer as you zoom. Double-tap the full view to zoom in up to 2.5×. Double-tap again to reset.

The top-left overview stays upright and outlines the visible area. Tap it to reset before it fades out after two seconds of inactivity. If the visible area is too small for the reset target, the overview hides. You can still double-tap to reset.

## Make room for a panel

When a bottom sheet overlaps the canvas, pass the height it covers to `viewportPadding`. The canvas fits the drawing into the remaining area. Gestures, taps and the overview outline all use that same area.

```kotlin
OverviewCanvas(
    contentSize = Size(1000f, 1000f),
    viewportPadding = PaddingValues(bottom = 320.dp),
    modifier = Modifier.fillMaxSize(),
    allowEdgeCentering = true,
) {
    drawRect(Color.LightGray)
    drawCircle(Color.Blue, radius = 16f, center = Offset(20f, 980f))
}
```

On a 400 × 800 dp canvas, the visible area is centered 200 dp from the left and 240 dp from the top. With `allowEdgeCentering` enabled, zoom in or rotate, then drag the blue dot near the bottom-left corner to that center. The center stays within the drawing. At full view, a one-finger drag still scrolls the surrounding list.

Pass `PaddingValues(0.dp)` when the sheet closes. For a landscape sidebar, try `PaddingValues(end = 280.dp)`. Both `start` and `end` follow the layout direction. Resizing the visible area preserves the zoom level and rotation and keeps the same point centered as far as the pan limits allow. A fully covered canvas stops drawing and accepting taps until the view is restored.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `contentSize` | Original dimensions, both positive and finite | required |
| `viewportPadding` | Insets on all four sides. Omit to use the full canvas | required for the panel overload |
| `modifier` | Canvas bounds | `Modifier` |
| `key` | Change to reset the view for a new drawing | `Unit` |
| `maxZoom` | Maximum zoom relative to the full view, at least 1 | `6f` |
| `resetLabel` | Accessibility label for the overview | `LocalUiWords.current.resetOverview` |
| `onTap` | Receives a point in drawing coordinates | `null` |
| `drawOverview` | Optional simplified drawing for the overview. Falls back to `draw` | `null` |
| `allowEdgeCentering` | Allow panning the drawing's edges to the visible center in the panel overload | `false` |
| `draw` | Draws the main view | required |
