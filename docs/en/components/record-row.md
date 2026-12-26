---
title: Record rows
group: lists
order: 11
---

# RecordRows

Records to switch between, such as past chats or recent files. The open one sits on a raised block that slides to the next.

<Demo id="record-row" :height="360" />

## Usage

```kotlin
RecordRows(
    notes, current = notes.indexOfFirst { it.id == openId },
    title = { it.title }, note = { it.time }, onClick = { open(it) },
)
```

It brings its own background, so do not put it in a card. When grouping by date, write the headings yourself, place one per group, and pass -1 as `current` where the open record is not in that group.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `items` | The records | required |
| `current` | Index of the open one | required |
| `title` / `note` | Title and note of each | required |
| `onClick` | Switch to it | required |
| `onLongClick` | Long press | `null` |
| `leading` / `trailing` | Content at either end | `null` |
