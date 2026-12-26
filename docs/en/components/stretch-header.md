---
title: Stretch header
group: page
order: 8
---

# StretchHeader

A large picture at the top of a list. Keep pulling past the top and it grows taller, then springs back when released. Scroll up and it moves slower than the list while fading.

<Demo id="stretch-header" :height="600" finger />

## Usage

The header is the first item of the list, and the list gets `stretchesHeader`:

```kotlin
val list = rememberLazyListState()
val header = rememberStretchHeaderState(list)

LazyColumn(Modifier.stretchesHeader(header), list) {
    item {
        StretchHeader(
            header, 280.dp,
            overlay = { Text("Sunset beach", Modifier.align(Alignment.BottomStart).padding(24.dp)) },
        ) { Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
    items(rows) { … }
}
```

Only `picture` is stretched. Text and buttons go in `overlay`, which keeps its size and stays aligned to the header's edges.

## Title in the bar

`titleProgress(barPx)` goes from 0 to 1 as the last of the picture scrolls away; use it to fade in a top bar. `barPx` is the bar's height in pixels. It changes every frame, so read it in `graphicsLayer`:

```kotlin
Modifier.graphicsLayer { alpha = header.titleProgress(barPx) }
```

Stretching follows finger drags. Lists cannot be dragged with a mouse. In the demo above, holding the left button acts as a finger.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `state` | State shared with the list | required |
| `height` | Normal height of the header | required |
| `overlay` | Content over the picture that is not stretched | empty |
| `picture` | The picture | required |
