---
title: Icon menu
group: overlay
order: 4
---

# GlassIconMenu

An icon button for the top bar that turns into its own menu, then back into a button. Items can be selected or checked, separated by lines, and grouped into one level of submenus.

<Demo id="icon-menu" :height="560" />

## Usage

```kotlin
var open by remember { mutableStateOf(false) }

PageScaffold("Files", actions = {
    GlassIconMenu(open, { open = it }, icon = { Icon(SoftIcons.MoreVertical.outline, "More") }) {
        option("New", icon = SoftIcons.Add.outline) { create() }
        submenu("Sort by", summary = sortName) {
            option("Name", selected = byName) { byName = true }
            option("Size", selected = !byName) { byName = false }
        }
        divider()
        option("Clear", icon = SoftIcons.Trash.outline, danger = true) { clear() }
    }
}) { … }
```

The menu block is not `@Composable`. Read colors and string resources outside it.

For menus attached to a row or an ordinary button, use a [dropdown menu](/en/components/dropdown-menu).

## Items

- `option` closes the menu, then runs. `selected` marks the current choice.
- `check` toggles without closing the menu. Use it on the first level only.
- `submenu` opens a second level. `summary` follows the title and is a good place for the current choice.
- `divider` draws a line before the next item. A trailing one is not shown.

Two levels is the limit. A `submenu` inside a submenu becomes text that cannot be tapped.

## Closing

Tapping outside closes the whole menu. System back leaves an open submenu first and closes the menu the next time. The menu shrinks along with the back gesture and returns if the gesture is canceled.

## Material

The button and the menu are glass on devices that support it and solid elsewhere, with the same behavior. Inside `actions` of a `PageScaffold`, the button picks up what is behind the top bar automatically.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `expanded` | Whether it is open | required |
| `onExpandedChange` | Asks to open or close | required |
| `icon` | The icon on the button | required |
| `content` | The items | required |

`option`:

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | Label | required |
| `selected` | Currently chosen | `false` |
| `enabled` | Whether it responds | `true` |
| `icon` | Icon | `null` |
| `note` | Small text after the label | `null` |
| `danger` | Destructive: label and icon in the warning color | `false` |
| `onClick` | What it does | required |
