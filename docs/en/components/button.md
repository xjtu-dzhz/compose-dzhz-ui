---
title: Button
group: controls
order: 1
---

# PillButton

A full-width capsule. It gives a little when pressed, stretches as your finger moves across it, and a soft light follows the touch.

<Demo id="button" :height="380" />

## Usage

```kotlin
PillButton("Save", onClick = { save() }, Modifier.fillMaxWidth(), primary = true)
```

`primary` uses the accent color and `danger` uses red. With neither, the button is light gray. Add `tonal` for a quieter version. Keep one primary button per screen.

## Busy and done

Drive `phase` from real progress. The width never changes, and actions that finish quickly do not flash a loading state.

```kotlin
var phase by remember { mutableStateOf(ButtonPhase.Idle) }

PillButton("Submit", { phase = ButtonPhase.Busy; send() }, primary = true, phase = phase)
```

If you know how far along the work is, pass `progress` and the button fills from left to right.

When several buttons share a row, set `Busy` only on the one that was tapped and pass `enabled = false` to the others.

## Hold to confirm

Use this for actions that cannot be undone. The button fills while held and runs only when full. Say "Hold" in the label.

```kotlin
PillButton("Hold to delete", { delete() }, danger = true, holdToConfirm = true)
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | The label. Use the `content` overload to lay out icons yourself | required |
| `onClick` | Runs on tap, or when full with `holdToConfirm` | required |
| `primary` / `danger` / `tonal` | Accent / red / quieter | `false` |
| `enabled` | Whether it responds | `true` |
| `phase` | `Idle`, `Busy` or `Done` | `Idle` |
| `progress` | 0 to 1, read only while `Busy` | `null` |
| `busyText` / `doneText` | Labels for those phases | from `LocalUiWords` |
| `holdToConfirm` | Run only after a full hold | `false` |
