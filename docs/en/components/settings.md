---
title: Settings rows
group: lists
order: 1
---

# SettingsCard

A rounded card with one setting per row: switches, links and single-choice dropdowns. Row height and the position of titles, summaries and icons are taken care of.

<Demo id="settings" :height="440" />

## Usage

```kotlin
SmallTitle("Reminders")
SettingsCard {
    SwitchPreference("Due reminders", checked = remind, onCheckedChange = { remind = it }, summary = "One hour before")
    AppDropdownPreference("Sort by", items = names, selectedIndex = sort, onSelectedIndexChange = { sort = it })
    ArrowPreference("Profile", onClick = { openProfile() })
}
```

`SmallTitle` is the group title above a card. `SettingsCard` has its own 16dp side margins, so place it in a full-width column.

## Dividers

`SettingsCard` treats each direct child as a row and draws a line between rows, starting where the text starts. Do not add dividers yourself. Rows wrapped together in a `Column` count as one row and get no line between them.

## Leading icons

Pass the icon through `startAction`. `SettingsIcon` has the size and spacing that line up with the dividers.

```kotlin
ArrowPreference("Profile", { openProfile() }, startAction = { SettingsIcon(Icons.Default.Person, color) })
```

## Switches that wait for a result

If a switch depends on a server response, set `loading`. The row and the switch stop responding until you have the result and update `checked`.

```kotlin
SwitchPreference("Automatic backup", backup, { requestBackup(it) }, loading = saving)
```

## Parameters

Shared by all three rows:

| Parameter | Description | Default |
| --- | --- | --- |
| `title` | The title, one line | required |
| `summary` | Text below the title, up to two lines | `null` |
| `startAction` | The leading icon | `null` |
| `enabled` | Whether it responds | `true` |

Specific to each:

| Parameter | Description | Default |
| --- | --- | --- |
| `onClick` on `ArrowPreference` | Runs when the row is tapped | required |
| `checked` / `onCheckedChange` on `SwitchPreference` | The state, and what to do when it changes | required |
| `loading` on `SwitchPreference` | Waiting for a result | `false` |
| `items` / `selectedIndex` on `AppDropdownPreference` | The options and the selected one | required |
| `onSelectedIndexChange` on `AppDropdownPreference` | Called with the new index. The menu closes itself | required |

For other trailing content, use `PreferenceItem`. It adds `value`, `showChevron` and `trailing`, and is not tappable without `onClick`.
