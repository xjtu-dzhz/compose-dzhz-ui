---
title: Speed blur
group: motion
order: 9
---

# speedBlur

Blurs a list slightly along the scroll direction when it is flung fast. The eye sees one continuous streak instead of repeated ghosts. Slow scrolling is unaffected, and the list is sharp again as soon as it stops.

<Demo id="speed-blur" :height="600" finger />

## Usage

Apply it to the list itself and pass the same scroll state:

```kotlin
val list = rememberLazyListState()

LazyColumn(Modifier.fillMaxSize().speedBlur(list), state = list) { … }
```

For a page with `verticalScroll`, pass its `ScrollState`. For a horizontal list, set `orientation` to `Orientation.Horizontal`.

## When to use it

[`PageList`](/en/components/page-list) and the adaptive grids include it by default. Add it yourself only to lists you build by hand, such as a horizontal photo strip. It does not suit lists that are read while scrolling, such as a chat.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `state` | The list's `LazyListState` or `ScrollState` | required |
| `orientation` | Scroll direction | `Orientation.Vertical` |
| `enabled` | Whether to blur | `true` |
