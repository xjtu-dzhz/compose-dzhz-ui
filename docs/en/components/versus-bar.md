---
title: Versus bar
group: controls
order: 29
---

# VersusBar

Two people or teams, with light on the side whose turn it is.

<Demo id="versus-bar" :height="360" />

## Usage

```kotlin
VersusBar(VersusSide("林晚", "先手", Brights.Blue) { Avatar("林晚") }, VersusSide("周野", "后手", Brights.Rose) { Avatar("周野") }, turn = VersusTurn.Left, middle = "2 : 1")
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `left` / `right` | Name, note, colour and figure of each side | required |
| `turn` | Whose turn it is; `null` before and after the game | required |
| `busy` | The current side is thinking | `false` |
| `middle` | Text in the middle | `"VS"` |
