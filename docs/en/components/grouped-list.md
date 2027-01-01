---
title: Grouped list
group: lists
order: 2
---

# rowGroup

A small title and one large rounded card per group, with one entry per row. Use it for content grouped by date, such as notifications, messages or transactions. Each row is still its own `LazyColumn` item, so long groups only lay out what is visible.

<Demo id="grouped-list" :height="560" />

## Usage

```kotlin
LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp)) {
    rowGroup("Today", today, key = { it.id }) { item, _ ->
        NewsRow(item.title, item.note, onClick = { open(item) }, unread = !item.read)
    }
    rowGroup("Earlier", earlier, key = { it.id }) { item, _ ->
        NewsRow(item.title, item.note, onClick = { open(item) }, unread = !item.read)
    }
}
```

An empty group shows nothing, not even its title. Titles and keys both identify list items: within one list, group titles must be unique, and so must keys across all groups.

## Unread

With `unread`, the title is heavier and a small dot appears on the left. Once read, the dot shrinks away and the text gets lighter. Titles take up to two lines and `note` takes one; an empty `note` leaves no blank line. Screen readers announce unread rows, and group titles are headings, so users can jump from group to group.

## Shape

The second argument of `row` is the shape of that row: rounded at the top for the first, rounded at the bottom for the last, straight in between. Background and clipping are already applied. You only need the shape when the row turns into something else: pass it to `rememberZoomOrigin`, and the first, last and only rows grow from rounded corners while the middle ones grow from square corners.

Rows are separated by space, not lines. For short lists with one line per row, use a [divider](/en/components/section-divider).

## Parameters

`rowGroup`:

| Parameter | Description | Default |
| --- | --- | --- |
| `title` | The group title | required |
| `rows` | The entries in this group | required |
| `key` | Identifies each entry | required |
| `row` | Draws one entry, given the entry and its shape | required |

`NewsRow`:

| Parameter | Description | Default |
| --- | --- | --- |
| `title` / `note` | The title / source or time below it, may be empty | required |
| `onClick` | Runs on tap | required |
| `unread` | Not read yet | `false` |
| `onLongClick` | Runs on long press | `null` |
