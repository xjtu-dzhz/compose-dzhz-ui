---
title: Code plate
group: media
order: 11
---

# CodePlate

A white plate for QR codes and barcodes. It stays white in dark mode so it can be scanned.

<Demo id="code-plate" :height="380" />

## Usage

```kotlin
CodePlate(code, onRefresh = { refresh() }) {
    CodePicture(dots, Modifier.size(200.dp))
}
```

`key` identifies the current code; when it changes, the new one comes into focus. `CodePicture` only draws the dots; use your own encoder.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `key` | Identity of the current code | required |
| `onRefresh` | Tap for a new code | `null` |
| `content` | The code and any text | required |
