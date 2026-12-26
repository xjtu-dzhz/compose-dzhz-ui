---
title: Pictures
group: media
order: 6
---

# PictureBox, PictureViewer

A frame that handles loading, failure and reveal, and a full-screen viewer.

<Demo id="picture-box" :height="420" />

## Usage

```kotlin
PictureBox(state, Modifier.fillMaxWidth().height(200.dp), onRetry = ::load) {
    Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
}

if (viewing) PictureViewer({ viewing = false }, "海边日落") { zoom ->
    Image(bitmap, null, zoom, contentScale = ContentScale.Fit)
}
```

The library does not fetch pictures. Load them however you like and report progress through `state`.

In `PictureViewer`, apply the given modifier to the picture so pinch and double-tap work. A tap closes it. Pass `onSave` and `saveIcon` to add a save button.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `state` | `Loading`, `Ready` or `Failed` | required |
| `corner` | Corner radius | `Corners.Menu` |
| `onRetry` | Retry after a failure | `null` |
| `picture` | The picture | required |
