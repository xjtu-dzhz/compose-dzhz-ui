---
title: Hold to talk
group: fields
order: 9
---

# HoldKey

Hold to start and release to finish. Slide up far enough and releasing cancels.

<Demo id="hold-key" :height="360" finger />

## Usage

```kotlin
var cancel by remember { mutableStateOf(false) }

HoldKey(
    phase, onStart = { record() },
    onEnd = { if (cancel) discard() else send(); cancel = false },
    onArm = { cancel = it },
)
```

`onEnd` runs once, on release or interruption. You set `phase`: `Listening` while recording and `Working` while processing.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `phase` | Current stage | required |
| `onStart` / `onEnd` | Start and end | required |
| `onArm` | Entering or leaving the cancel area | `{}` |
| `onTap` | A plain tap | `{}` |
| `icon` / `label` | Icon and spoken name | microphone |
