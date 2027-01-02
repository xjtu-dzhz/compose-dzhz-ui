---
title: Date picker
group: controls
order: 10
---

# AppDatePickerDialog

Picks a day. `AppDatePickerDialog` is a dialog with OK and Cancel beside the title. `DayCalendar` is the month view on its own, to be placed in a page.

<Demo id="date-picker" :height="640" finger />

## Usage

```kotlin
var asking by remember { mutableStateOf(false) }

AppDatePickerDialog(
    show = asking,
    title = "Departure",
    date = date,
    minDate = LocalDate(2026, 1, 1),
    maxDate = LocalDate(2027, 12, 31),
    onDismiss = { asking = false },
    onConfirm = { date = it; asking = false },
)
```

`LocalDate` comes from `kotlinx.datetime`, which the library already exposes. Keep the dialog in the composition and change only `show`, so that the closing animation can finish. OK only calls `onConfirm`; closing the dialog is up to you.

## Browsing does not select

Swipe or tap the arrows to change the month. Tap the month and year to step back and see all twelve months. This is only browsing. A date is selected when you tap a day. A "Today" button appears on the line below the date when another day is selected or another month is shown, and selects today.

The dialog also works from the keyboard. Arrow keys move by a day or a week, Home and End go to the ends of the week, Page Up and Page Down change the month, or the year with Shift, and Enter confirms.

When a column is narrower than 44dp, the selected circle shrinks to fit it. With large system text, the day numbers grow only as far as their cells allow.

## In a page

```kotlin
DayCalendar(
    value = date,
    onValueChange = { date = it },
    minDate = first,
    maxDate = last,
    today = today,
    title = "Departure",
)
```

With `DayCalendar`, a tap takes effect immediately, and you pass `today` yourself. Date formats and weekday names follow `LocalUiWords`; see [Theme](/en/guide/theme#built-in-text).

## Parameters

`AppDatePickerDialog`:

| Parameter | Description | Default |
| --- | --- | --- |
| `show` | Whether it is shown | required |
| `title` | Text above the large date; "Pick a date" when blank | required |
| `date` | The day selected when it opens | required |
| `minDate` / `maxDate` | Earliest and latest selectable day | required |
| `onDismiss` | Cancel, tap outside or back | required |
| `onConfirm` | Receives the date on OK | required |
| `today` | Which day is today | from the system time zone |

`DayCalendar`:

| Parameter | Description | Default |
| --- | --- | --- |
| `value` / `onValueChange` | The selected date / receives the tapped day | required |
| `minDate` / `maxDate` | Earliest and latest selectable day | required |
| `today` | Which day is today; it is marked | required |
| `title` | Text above the large date | `""` |
