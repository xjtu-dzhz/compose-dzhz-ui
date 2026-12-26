---
title: Loading
group: feedback
order: 1
---

# LoadingArc, MorphingLoader, SkeletonList

Three ways to show that something is loading: a spinner for small spots, a morphing shape for whole pages, and a skeleton for the first load of a list.

<Demo id="loading" :height="500" />

## Which one to use

| Situation | Use |
| --- | --- |
| Next to a line of text, or in the corner of a card | `LoadingArc` |
| A whole page or block | [LoadingState](/en/components/page-states), which contains `MorphingLoader` |
| The first load of a list whose layout you know | `SkeletonList` |
| Inside a button | `phase` on [PillButton](/en/components/button) |
| Long downloads and uploads | [ProgressLine](/en/components/progress-line) |

## LoadingArc

```kotlin
LoadingArc(size = 20.dp)
LoadingArc(progress = { downloaded / total })
```

With `progress`, the arc shows how much is done and stops spinning. The color follows the surrounding text unless you set one.

## MorphingLoader

```kotlin
MorphingLoader(size = 48.dp)
```

The shape moves between a triangle, a square and a circle, resting at each. It stops while its page is not visible.

A skin may bring its own loading animation. `ThemedLoader()` uses the skin's animation when there is one and `MorphingLoader` otherwise.

## SkeletonList and SkeletonBlock

```kotlin
if (trips == null) SkeletonList(rows = 5, rowHeight = 72.dp, slowMessage = "Loading trips…")
else TripList(trips)
```

Set `rowHeight` to the height of a real row so the layout does not jump when data arrives. If nothing has arrived after 1.5 seconds, the blocks give way to a loading animation with a line of text, and the height stays the same.

For your own layout, use `SkeletonBlock` and size it with `modifier`. Both are in the `io.github.dzhz.ui.motion` package.

## Parameters

`LoadingArc`:

| Parameter | Description | Default |
| --- | --- | --- |
| `size` | Diameter | `24.dp` |
| `strokeWidth` | Line width | from `size`, 1.5 to 3dp |
| `color` | Color | the surrounding text color |
| `progress` | 0 to 1, or null to spin | `null` |

`MorphingLoader`:

| Parameter | Description | Default |
| --- | --- | --- |
| `size` | Size | `48.dp` |
| `color` | Color | accent color |
| `morphDurationMs` / `pauseDurationMs` | Milliseconds per change and per rest | `280` / `520` |

`SkeletonList`:

| Parameter | Description | Default |
| --- | --- | --- |
| `rows` / `rowHeight` | Number of blocks and their height | `6` / `72.dp` |
| `slowMessage` | Text shown when loading takes long | from `LocalUiWords` |

`SkeletonBlock`:

| Parameter | Description | Default |
| --- | --- | --- |
| `cornerRadius` | Corner radius | `12.dp` |
