---
title: Message row
group: lists
order: 14
---

# MessageRow

One entry in an inbox, with source, time, title and note.

<Demo id="message-row" :height="460" />

## Usage

```kotlin
MessageRow(
    title = "周六的船票已出票", source = "行程", time = "刚刚",
    icon = SoftIcons.Map.outline, color = Accents.Teal.color,
    onClick = { open(message) }, unread = !message.read, done = message.done,
)
```

Unread entries carry a dot and finished ones a tick, each cut out of the icon tile so any background works behind it. Once read, the dot shrinks away and the text steps back.

To open it into a detail sheet, put `morphSource` on it and pass the same anchor as `anchor`; the title flies across. The row can show a shorter title than the detail: the words they share fly to their new places and the rest fade in. See [element sheet](/en/components/element-sheet).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `title` | Title | required |
| `source / time` | Source and time | required |
| `icon / color` | Icon and its colour | required |
| `onClick` | Called on tap | required |
| `note` | Text under the title | `""` |
| `unread / done` | Unread, finished | `false` |
| `urgent` | Time in red | `false` |
| `faded` | Dim the whole row | `false` |
| `tag` | Tag after the source | `null` |
| `onLongClick` | Called on long press | `null` |
