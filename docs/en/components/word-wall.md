---
title: Word wall
group: lists
order: 17
---

# WordWall

A cloud of names, larger for those that weigh more.

<Demo id="word-wall" :height="320" />

## Usage

```kotlin
WordWall(people.map { it.name to it.share }, picked = at, onPick = { at = it })
```

Good for credits and tag clouds. It does not scroll by itself, so place a long one in a scrolling page.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `words` | Names with weights from 0 to 1 | required |
| `picked` | Index of the picked name | `-1` |
| `onPick` | Called with the index, or -1 | `null` |
