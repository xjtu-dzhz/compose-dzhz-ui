---
title: Option group
group: controls
order: 13
---

# AppOptionGroup

A set of options people can pick at a glance, on a page or inside a dialog or sheet. `AppOptionGroup` is a rounded card that holds rows of `AppCheckRow`.

<Demo id="option-group" :height="620" />

## Usage

```kotlin
AppOptionGroup {
    notices.forEach { notice ->
        AppCheckRow(notice.name, selected = notice in on) { toggle(notice) }
    }
}
```

A selected row turns to the accent color and shows a tick on the right. The card is one level lighter than the page or sheet behind it, so use the theme's `surface` as the background to tell them apart.

The card is not limited to `AppCheckRow`. You can put your own rows in it, such as text with a [radio](/en/components/radio) or a [switch](/en/components/switch).

When each option needs to be read in full, or people can write their own, use a [choice list](/en/components/choice-list).

## Picking one

Pass `multiple = false` and add `selectableGroup()` to the card, so that screen readers announce radio buttons. Each row can carry a line of description.

```kotlin
AppOptionGroup(Modifier.selectableGroup()) {
    calendars.forEach { calendar ->
        AppCheckRow(calendar.name, calendar == target, note = calendar.owner, multiple = false) { target = calendar }
    }
}
```

## A single line

For one statement to tick, such as "Also delete cached data" before deleting, use `AppCheckLine`. The checkbox comes first and there is no card behind it.

```kotlin
AppCheckLine("Also delete cached data", checked = wipe, onCheckedChange = { wipe = it })
```

## Parameters

`AppCheckRow`:

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | The text; wraps when long | required |
| `selected` | Whether it is selected | required |
| `note` | A line of description under the text | `""` |
| `multiple` | Whether several can be selected; `false` means only one | `true` |
| `enabled` | Whether it responds; faded when it does not | `true` |
| `onClick` | Runs on tap | required |
