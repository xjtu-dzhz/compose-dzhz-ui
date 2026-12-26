---
title: Letter index
group: controls
order: 14
---

# LetterIndex

A strip of letters beside a long list. Hold and slide to jump to a group. Letters near the finger move aside and grow.

<Demo id="letter-index" :height="560" />

## Usage

It only picks a letter; scrolling is up to you. Place it over the list, aligned to the right:

```kotlin
Box {
    LazyColumn(state = list) { /* content grouped by letter */ }
    LetterIndex(
        available = groups.keys,
        current = currentLetter,
        onSelect = { letter -> scope.launch { list.scrollToItem(startOf(letter)) } },
        Modifier.align(Alignment.CenterEnd),
    )
}
```

It calls back for every letter the finger passes, so jump with `scrollToItem` instead of an animated scroll.

## Letters without content

Letters not in `available` are faded. When the finger rests on one, the nearest available letter is selected. `current` is the letter the list is at now, and is highlighted. It is usually derived from `firstVisibleItemIndex`.

If the strip is too short for every letter, some are replaced with dots. When the finger reaches a hidden letter, it is shown beside the finger.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `available` | Letters that have content | required |
| `current` | The letter the list is at, or `null` | required |
| `onSelect` | Receives the letter under the finger | required |
| `modifier` | 30dp wide, as tall as the space it is given | `Modifier` |
| `keys` | All letters, top to bottom | `LetterKeys`: A to Z and `#` |
