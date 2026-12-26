---
title: Zoomable box
group: media
order: 3
---

# ZoomableBox

Adds zooming and panning to an image. Pinch to zoom, double-tap to switch between 1x and 2.5x, and drag to look around while zoomed in. Use it on a full-screen image page.

<Demo id="zoomable-box" :height="400" />

## Usage

Apply the `Modifier` you receive to the image. It carries the zoom and the offset.

```kotlin
ZoomableBox(Modifier.fillMaxSize(), key = photo.id, onTap = { close() }) { transform ->
    Image(photo.bitmap, null, transform, contentScale = ContentScale.Fit)
}
```

Change `key` with the image to reset the zoom. `onTap` runs only when the image is not zoomed in, and is often used to close the page.

## Limits

The zoom goes from 1x to 6x, and panning stops at the edges of the enlarged image. Zoomed content is drawn outside the box, so add `Modifier.clip(…)` when the box does not fill the screen.

## Not for lists

ZoomableBox takes over dragging even at 1x, so a surrounding list cannot scroll from it. Show plain thumbnails in the list and open this on its own page.

## Mouse

On desktop and the web, hold Ctrl (Command on macOS) and scroll to zoom around the pointer. Drag to pan while zoomed in.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `modifier` | The outer box | `Modifier` |
| `key` | Resets the zoom when it changes | `Unit` |
| `onTap` | A single tap while not zoomed in | `null` |
| `content` | The image. It receives the `Modifier` with the zoom and offset | required |
