---
title: Scan frame
group: media
order: 19
---

# ScanFrame

Sits on top of a camera preview: a clear square in the middle, dimming around it, marks at the four corners, and an optional hint at the bottom. The camera and the decoding are up to the app.

<Demo id="scan-frame" :height="520" />

## Usage

```kotlin
Box(Modifier.fillMaxSize()) {
    CameraPreview(Modifier.fillMaxSize())
    ScanFrame(hint = "Put the code inside the frame")
}
```

It takes no touches, so taps reach the preview below. The hint stays clear of the system navigation bar.

## Decoding only what is inside

`scanFrameRect` returns the position of the square for the same proportions. Use it to crop the area to decode:

```kotlin
val frame = scanFrameRect(Size(previewWidth, previewHeight))
```

If you change `share`, pass the same value to both.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `hint` | Text at the bottom | `""` |
| `share` | Side of the square relative to the shorter edge | `0.62` |
