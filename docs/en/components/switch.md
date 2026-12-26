---
title: Switch
group: controls
order: 4
---

# Switch

Turns a setting on or off, effective immediately. Tap it or drag the thumb.

<Demo id="switch" :height="240" />

## Usage

```kotlin
import io.github.dzhz.ui.controls.Switch

var remind by remember { mutableStateOf(true) }

Switch(remind, onCheckedChange = { remind = it })
```

For a full settings row with a title, use `SwitchPreference` from the [settings rows](/en/components/settings), where the whole row is tappable.

## Waiting for a result

If the change has to go through a server, pass `loading` while waiting. The thumb shows a spinner and the switch does not respond. Update `checked` when the result arrives. If it failed, leave the value alone and the thumb returns to where it was.

```kotlin
Switch(backup, onCheckedChange = { waiting = true; submit(it) }, loading = waiting)
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `checked` | On or off | required |
| `onCheckedChange` | Receives the new value; display only when `null` | required |
| `enabled` | Whether it responds | `true` |
| `loading` | Waiting for a result | `false` |
