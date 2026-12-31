---
title: Dialog
group: overlay
order: 3
---

# RoundDialog

A small dialog in the middle of the screen for a yes-or-no question or one or two fields. For reading, picking options or longer forms, use a [bottom sheet](/en/components/round-sheet).

<Demo id="round-dialog" :height="680" />

## Usage

```kotlin
RoundDialog(show, onDismissRequest = { show = false }, title = "Delete album", summary = "This cannot be undone.") {
    DialogButtons(
        confirm = "Delete", onConfirm = { delete(); show = false },
        cancel = "Cancel", onCancel = { show = false },
        danger = true,
    )
}
```

When the dialog shows one item, pass the item itself. It opens when the item is set and closes when it becomes `null`; the title and content stay on that item until the dialog is gone, so it never shrinks to an empty strip.

```kotlin
var picked by remember { mutableStateOf<Service?>(null) }

RoundDialog(picked, onDismissRequest = { picked = null }, title = { it.name }) { service ->
    ServiceDetail(service)
}
```

Keep it in the composition and toggle `show`. `DialogButtons` does not close the dialog; change `show` in the callbacks. Without `cancel` there is a single button.

`content` can also hold a text field. The dialog moves up for the keyboard, and a long summary scrolls on its own so the buttons stay visible.

## Growing out of the button

There is nothing to write. When a tap on a library button, [icon button](/en/components/icon-button), [text link](/en/components/text-link) or tappable card opens a dialog right away, the dialog grows out of it and shrinks back when closed. The button text flies into the title. This needs a `GlassWindow` at the root.

Dialogs that open later, such as after a network request, still appear in the centre. To opt out, pass `anchor = ElementAnchor.None`.

To grow from something else, such as a cell you drew yourself, put `morphSource` on it and pass its anchor as `anchor`. See [element sheet](/en/components/element-sheet).

## Closing

Tapping outside and system back call `onDismissRequest`, and the dialog shrinks along with the back gesture. For a question that must be answered, set `allowDismiss = false`. Back is then caught by the dialog and does not reach the page below.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `show` | Whether it is open | required |
| `onDismissRequest` | The user wants to close it | required |
| `title` / `summary` | Title / explanation | `null` |
| `allowDismiss` | Whether the user can close it | `true` |
| `backgroundColor` | Background | `LayerColors.sheet` |
| `anchor` | The element it grows from | `null` |
| `zIndex` | Higher values are drawn on top | `0f` |
| `onClosed` | Closing has finished | does nothing |
| `content` | Content below the summary | required |

`DialogButtons`:

| Parameter | Description | Default |
| --- | --- | --- |
| `confirm` / `onConfirm` | Label and action of the right button | required |
| `cancel` / `onCancel` | The left button, hidden when `cancel` is `null` | `null` / does nothing |
| `danger` | Red confirm button | `false` |
| `enabled` | Whether confirm responds | `true` |
