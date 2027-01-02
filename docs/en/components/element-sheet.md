---
title: Element sheet
group: overlay
order: 2
---

# ElementSheet

Tap a card or a calendar cell and it grows into a bottom sheet, then shrinks back when closed. Use it to show the details of that element. For content that does not belong to an element, use a [bottom sheet](/en/components/round-sheet).

<Demo id="element-sheet" :height="620" finger />

## Usage

The element and the sheet share one `ElementAnchor`:

```kotlin
var open by remember { mutableStateOf(false) }
val anchor = rememberElementAnchor()

Box(
    Modifier.morphSource(anchor, cornerRadius = 22.dp, containerColor = pageColor)
        .clip(RoundedCornerShape(22.dp)).background(cardColor)
        .clickable { open = true },
) { CardContent() }

ElementSheet(open, onDismissRequest = { open = false }, onDismissed = {}, anchor = anchor, title = "Lakeside inn") {
    Text("Check in Friday, two nights.")
}
```

- Put `morphSource` before `clip` and `background` so it covers the whole element.
- `cornerRadius` must match the corners on screen. Add `smoothCorners = true` for smooth shapes such as `ContinuousRoundedShape`.
- `containerColor` is the color of the surface the element sits on; the sheet blends from it to its own color. For an element with no background of its own, placed directly on glass, a picture or a translucent surface, pass `Color.Transparent` and the sheet background fades in and out.

## Press feedback

To scale or darken the element while pressed, use `rememberMorphSource` and let it handle the tap. The sheet then starts growing from the pressed state.

```kotlin
val source = rememberMorphSource(anchor, pressedScale = 0.97f)
source.Publish(cornerRadius = 22.dp, containerColor = pageColor)

Column(Modifier.morphSource(source) { open = true }.clip(RoundedCornerShape(22.dp)).background(cardColor)) { … }
```

## Header and shared text

With `header` or `headerBackground`, the element becomes the block at the top of the sheet and the sheet spreads out around it. With neither, the element becomes the whole sheet. `headerBackground` must fill its space and be opaque.

For a line of text that appears at both ends, use `rememberMorphSharedText` and it moves from the element to the title. Pass `anchor` for the copy in the element, and nothing for the copy in `header`. If you use `title`, the sheet's end is already connected.

```kotlin
// in the element
val name = rememberMorphSharedText(anchor)
Text("Lakeside inn", name.modifier, onTextLayout = name.onTextLayout)

// in header
val title = rememberMorphSharedText()
Text("Lakeside inn", title.modifier, onTextLayout = title.onTextLayout)
```

## Closing

Dragging down, tapping outside and system back all call `onDismissRequest`, and the sheet follows the back gesture. The body scrolls by itself, so do not add `verticalScroll`.

If `anchor` is `null`, the element has no `morphSource`, or it is off screen when opening, the sheet slides up from the bottom instead. If the element disappears while the sheet is open, the sheet slides down on closing.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `visible` | Whether it is open | required |
| `onDismissRequest` | The user wants to close it | required |
| `onDismissed` | Closing has finished | required |
| `anchor` | The element it grows from | required, may be `null` |
| `headerBackground` / `header` | Background / content of the header block | `null` |
| `title` | Title | `null` |
| `allowDismiss` | Whether the user can close it | `true` |
| `backgroundColor` | Background | `LayerColors.sheet` |
| `contentPadding` | Padding around the body | `ElementSheetDefaults.ContentPadding`, or `HeaderContentPadding` with a header and no title |
| `content` | The body | required |
