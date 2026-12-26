---
title: Agenda row
group: lists
order: 15
---

# AgendaRow

One line of a schedule: a time capsule on the left, the name and a note on the right. For the current item the colour grows out of the capsule and fills the row up to its progress.

<Demo id="agenda-row" :height="360" />

## Usage

```kotlin
AgendaRow("Collect the frame", "14:30", Accents.Rose.color, note = "18 East Street", hint = "in 20 min") { open(it) }
```

Pass `progress` from 0 to 1 for the item in progress, and `past = true` to fade one that is over. The app decides the wording and which item is current.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `title` | Name | required |
| `time` | Time | required |
| `color` | Category colour | required |
| `note` | Text under the name | `""` |
| `progress` | How far along the current item is | `null` |
| `hint` | A few words on the right | `""` |
| `past` | It is over | `false` |
| `onClick` | Called on tap; not tappable without it | `null` |
