---
title: Swipe to reveal
group: lists
order: 4
---

# SwipeRow

Swipe left a little to reveal a few capsule buttons, then tap one. Swipe all the way and release to run the outermost action directly.

<Demo id="swipe-row" :height="380" finger />

## Usage

```kotlin
val rows = rememberSwipeRowsState()

for (todo in todos) key(todo.id) {
    SwipeRow(
        actions = listOf(
            SwipeAction("Delete", SoftIcons.Trash.outline, danger = true) { remove(todo) },
            SwipeAction("Pin", SoftIcons.Pushpin.outline) { pin(todo) },
        ),
        state = rows,
    ) { TodoRow(todo) }
}
```

Share one `rememberSwipeRowsState()` across the list so that only one row is open at a time. Tapping the open row or touching another row closes it, and so does `rows.close()`.

## SwipeRow or SwipeActionRow

- Two or three actions, or actions people should read before tapping: `SwipeRow`.
- One frequent action per side, done in a single swipe: [SwipeActionRow](/en/components/swipe-action-row).

## Full swipe

The first entry in `actions` sits at the outer edge and is the one a full swipe runs. There is a haptic tick when the swipe passes the line, and moving back cancels it. Set `fullSwipe = false` if a full swipe should not run anything.

## Mouse

The row cannot be dragged with a mouse in a real app; the demo above treats a held left button as a finger. On desktop and the web, offer another way in, such as a right-click menu; see [Preview menu](/en/components/preview-menu). Screen readers can call the actions directly.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `actions` | The revealed actions, outermost first | required |
| `state` | Shared by the whole list | required |
| `rowColor` | Background of the row. Match the card it is in | `LayerColors.card` |
| `fullSwipe` | A full swipe runs the first action | `true` |

`SwipeAction`:

| Parameter | Description | Default |
| --- | --- | --- |
| `label` / `icon` | Text and icon | required |
| `color` | Button color. Accent if not given | `Color.Unspecified` |
| `danger` | Red | `false` |
| `run` | What it does | required |
