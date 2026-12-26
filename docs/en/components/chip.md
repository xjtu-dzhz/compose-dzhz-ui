---
title: Chips
group: controls
order: 5
---

# AppChipTabRow

Rows of capsules for filtering and switching categories. There are three:

- `AppChipTabRow`: a full-width row with a single selection. It scrolls sideways when it does not fit.
- `AppMultiChipTabRow`: the same row with multiple selection.
- `AppFilterChip`: a single chip that you place yourself.

<Demo id="chip" :height="340" />

## Usage

```kotlin
var kind by remember { mutableStateOf(Kind.All) }

AppChipTabRow(
    options = Kind.entries,
    selected = kind,
    onSelect = { kind = it },
    label = { it.title },
)
```

`options` can be of any type, and `label` decides the text for each. The tapped chip scrolls into view.

With multiple selection, `selected` is a set. A tap only calls `onToggle`; adding or removing the item is up to you:

```kotlin
AppMultiChipTabRow(days, picked, onToggle = { picked = if (it in picked) picked - it else picked + it }, label = { it.name })
```

## Margins and background

The row has its own margins: 16dp on each side, 8dp above and below. Inside a padded container, pass that padding as `bleed`. The row then reaches the edges of the container and fades out there while scrolling.

The chip material needs to know the color behind it and assumes the page background. Inside a card, pass `containerColor = LayerColors.card`.

## Single chips

```kotlin
AppFilterChip(selected = thisMonth, onClick = { thisMonth = !thisMonth }, label = "This month")
```

To switch between up to five parallel views of a page, use [segmented tabs](/en/components/segmented-tabs).

## Parameters

`AppChipTabRow`:

| Parameter | Description | Default |
| --- | --- | --- |
| `options` | All options | required |
| `selected` | The selected one; the first is used if it is not in `options` | required |
| `onSelect` | Receives the tapped option | required |
| `label` | Text for each option | required |
| `containerColor` | The color behind the chips | page background |
| `bleed` | Side padding of the container, which the row extends over | `0.dp` |
| `reselectable` | Also call back when the selected chip is tapped again | `false` |

`AppFilterChip`:

| Parameter | Description | Default |
| --- | --- | --- |
| `selected` / `onClick` / `label` | State / action / text | required |
| `leadingIcon` / `trailingIcon` | Small icons before and after the text | `null` |
| `multi` | Several chips can be on at once | `false` |
| `opensMenu` | Opens a menu and shows a down arrow | `false` |

For an action with no selected state, use a small [button](/en/components/button).
