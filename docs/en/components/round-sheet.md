---
title: Bottom sheet
group: overlay
order: 1
---

# RoundSheet

A sheet that slides up from the bottom with a margin around it. Its lower corners follow the corners of the screen. Use it for picking options, reading details or longer forms. For a yes-or-no question, use a [dialog](/en/components/round-dialog).

<Demo id="round-sheet" :height="600" finger />

## Usage

```kotlin
var show by remember { mutableStateOf(false) }

RoundSheet(show, onDismissRequest = { show = false }, title = "When to remind") {
    TimeOptions(onPick = { show = false })
}
```

When the sheet shows one item, pass the item itself. It opens when the item is set and closes when it becomes `null`; the title and content stay on that item until the sheet is gone, so it never shrinks to an empty strip.

```kotlin
var picked by remember { mutableStateOf<Service?>(null) }

RoundSheet(picked, onDismissRequest = { picked = null }, title = { it.name }) { service ->
    ServiceDetail(service)
}
```

Keep it in the composition and toggle `show`, otherwise there is no closing animation. `onClosed` runs once closing has finished.

## Tall content

Content that scrolls brings its own scroll container. A tall sheet first stops a little past half the screen; pull up to extend it to the top. Once the content is scrolled to its top, dragging down moves the sheet.

If there is a fixed button at the bottom, or the keyboard opens right away, set `halfFirst = false` to open fully.

```kotlin
RoundSheet(show, { show = false }, title = "Three-day itinerary") {
    Column(Modifier.verticalScroll(rememberScrollState())) { Stops() }
}
```

## Closing

Dragging down, flicking down, tapping outside and system back all call `onDismissRequest`. The sheet follows the back gesture and returns if the gesture is canceled. If you leave `show` true in `onDismissRequest`, the sheet goes back to its place, which lets you ask for confirmation first.

With `allowDismiss = false`, none of these close it. Back is still caught by the sheet, and only your code can close it.

The whole sheet moves up for the keyboard, so its content does not need `imePadding()`.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `show` | Whether it is open | required |
| `onDismissRequest` | The user wants to close it | required |
| `title` / `summary` | Title / text below it | `null` |
| `modifier` | Applied around the whole sheet | `Modifier` |
| `allowDismiss` | Whether the user can close it | `true` |
| `halfFirst` | Stop partway first when the content is tall | `true` |
| `backgroundColor` | Background | `LayerColors.sheet` |
| `sideMargin` | Side margins of the content. Use `0.dp` if the content has its own | `20.dp` |
| `dim` | Dim the page behind | `true` |
| `onClosed` | Closing has finished | does nothing |
| `content` | The content | required |
