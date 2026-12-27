---
title: Dropdown menu
group: overlay
order: 5
---

# AppDropdownMenu

A menu attached to a row or a button. For an icon button in the top bar, use the [icon menu](/en/components/icon-menu). For a single choice on a settings page, use [AppDropdownPreference](/en/components/settings).

It holds options and short facts only. For grids, buttons or text fields, use a [dialog](/en/components/round-dialog) or a [bottom sheet](/en/components/round-sheet).

<Demo id="dropdown-menu" :height="560" />

## Usage

Put the menu in the same `Box` as the content that opens it. The menu is positioned relative to that `Box`.

```kotlin
var open by remember { mutableStateOf(false) }

Box {
    BillRow(onClick = { open = true })
    AppDropdownMenu(open, onDismissRequest = { open = false }) {
        ranges.forEachIndexed { i, name ->
            option(name, selected = i == range) { range = i }
        }
    }
}
```

Tapping an option closes the menu, then runs it. `check` is the exception: the menu stays open.

## What goes inside

- `option`: one option. `selected` makes it bold with a check mark, `note` adds a second line, `danger` marks destructive ones.
- `check`: a multi-select option.
- `submenu`: a row that expands a second level in place. There are only two levels.
- `divider`: a gap between two groups.
- `hint`: a short explanation, placed at the top.
- `fact`: a read-only row with a label and a value.
- `emojis`: a row of emoji.

```kotlin
AppDropdownMenu(open, { open = false }) {
    submenu("Group by", summary = groupName) {
        option("Category", selected = true) { groupBy(Category) }
    }
    option("Copy total", icon = Icons.Default.ContentCopy) { copy() }
}
```

System back and tapping outside leave the second level first, then close the menu.

## Where it opens from

`morph` has two values. `MenuMorph.FromRow` opens along the right side of the row and suits full-width rows. `MenuMorph.FromTab` opens centered below and suits small buttons and segments.

## Parameters

`AppDropdownMenu`:

| Parameter | Description | Default |
| --- | --- | --- |
| `expanded` | Whether it is open | required |
| `onDismissRequest` | The user wants to close it | required |
| `alignment` | The side used by `FromRow`. `TopStart` opens on the left | `Alignment.TopEnd` |
| `morph` | Where it opens from | `MenuMorph.FromRow` |
| `items` | What the menu contains | required |

`option`:

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | Label | required |
| `selected` | Whether it is the current one | `false` |
| `enabled` | Whether it responds | `true` |
| `icon` | Icon in front | `null` |
| `note` | Second line | `null` |
| `danger` | Destructive: label and icon in the warning color | `false` |
| `onClick` | What it does | required |
