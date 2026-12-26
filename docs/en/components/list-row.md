---
title: List row
group: lists
order: 1
---

# ListRow

A neutral row: an icon or avatar, a title with a note, and anything on the right. Use it for search results, files and directories.

<Demo id="list-row" :height="420" />

## Usage

```kotlin
SolidCard(padding = PaddingValues(vertical = 6.dp)) {
    files.forEach { file ->
        ListRow(file.name, note = file.time, leading = { IconTile(file.icon, Brights.of(file.kind)) }, chevron = true) { open(file) }
    }
}
```

It has no background of its own. Place it in a `SolidCard` or a grouped list, one after another, with no lines between. For rows with a specific meaning use the matching component: [settings](/en/components/settings), [message row](/en/components/message-row), [agenda row](/en/components/agenda-row) or [ranking](/en/components/rank-row).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `title` | Title | required |
| `note` | Note | `""` |
| `leading` / `trailing` | Content on the left and right | `null` |
| `below` | Content under the note | `null` |
| `chevron` | Shows an arrow on the right | `false` |
| `overline` | Small line above the title | `""` |
| `marker` | Coloured dot in front | `null` |
| `titleLines` / `noteLines` | Maximum lines | `2` |
| `onClick` / `onLongClick` | Tap and long press | `null` |
