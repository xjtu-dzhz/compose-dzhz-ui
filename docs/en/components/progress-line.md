---
title: Progress line
group: feedback
order: 3
---

# ProgressLine

A rounded bar for downloads, uploads and usage. Progress that arrives in steps still moves smoothly on screen.

<Demo id="progress-line" :height="320" />

## Usage

```kotlin
ProgressLine(progress = downloaded / total)
```

It fills the width. Pass `null` while the total is unknown and a short segment moves back and forth. Once you have a value, the bar grows from that segment without jumping.

## Transferring and paused

```kotlin
ProgressLine(progress, flowing = true, paused = paused)
```

Use `flowing` for downloads and uploads: a faint light passes over the finished part from time to time. With `paused` the light stops and the bar turns gray. Static values such as storage usage need neither.

## When it is full

`whenDone` decides how it ends:

| Value | Effect |
| --- | --- |
| `LineEnd.Stay` | The full bar stays |
| `LineEnd.Tick` | Both ends draw in, and the bar folds into a check mark |
| `LineEnd.Leave` | It folds into a check mark, waits a moment, then collapses along with its height |

Folding raises the height from 6dp to 20dp. Put it in a `Box` with a fixed height if the content below should not move. The bar unfolds again when progress drops below 1.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `progress` | 0 to 1, or `null` if unknown | required |
| `height` | Thickness | `6.dp` |
| `color` | Color | accent color |
| `flowing` | A transfer is running | `false` |
| `paused` | The transfer is paused | `false` |
| `whenDone` | What happens when full | `LineEnd.Stay` |
