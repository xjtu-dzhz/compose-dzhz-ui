---
title: Preview menu
group: overlay
order: 6
---

# PreviewMenu

Long-press a row and it lifts off the list with a menu next to it. Without raising the finger, slide to an item and release to choose it. With a mouse, right-click.

<Demo id="preview-menu" :height="620" />

## Usage

```kotlin
val menu = rememberPreviewMenu()

PreviewMenu(menu, containerColor = LayerColors.card) {
    option("Share", icon = SoftIcons.Share.outline) { share() }
    divider()
    option("Delete", icon = SoftIcons.Trash.outline, danger = true) { delete() }
}
Row(Modifier.previewMenuAnchor(menu).appCombinedClickable(onLongClick = menu::open) { openItem() }) { … }
```

- Each row has its own `rememberPreviewMenu()`.
- Put `previewMenuAnchor` before the click modifier.
- Use `appCombinedClickable` so that a right-click counts as a long press.

Items are written as in the [icon menu](/en/components/icon-menu), and the block is not `@Composable` here either. Every item closes this menu, so `check` is not a good fit.

Do not add this menu to a list where a long press already starts selection or reordering.

## Background

A list row usually has no background of its own, but it needs one once lifted. Set `containerColor` to the color of the card it sits in.

## A larger preview

With `preview`, the row expands into something bigger, such as the full text or a large image. The preview is for viewing only and ignores touches. Without it, the row lifts as it is, and a very tall row shows only the part that fits.

```kotlin
PreviewMenu(menu, preview = { LetterPreview(letter) }) { … }
```

## Closing

Tapping outside and system back close it, and so does `menu.close()`.

It is drawn in the `OverlayHost` of its window, which `GlassWindow` includes. In a window without one, it does not open.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `state` | From `rememberPreviewMenu()` | required |
| `cornerRadius` | Corners of the row itself | `Corners.Menu` |
| `containerColor` | Background once lifted. Card color if not given | `Color.Unspecified` |
| `sourceColor` | The row's own color, blended from when a preview opens | `Color.Unspecified` |
| `header` | A line at the top of the menu | `null` |
| `accessory` | A tappable strip above the row. Call `close()` yourself | `null` |
| `preview` | A larger preview | `null` |
| `items` | The items | required |
