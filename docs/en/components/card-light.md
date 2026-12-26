---
title: Card light
group: motion
order: 8
---

# SolidCard and GlowField

How cards respond to a press. For a single card, use `SolidCard`, which darkens and sinks a little. For a set of cards that can be held and moved, use `GlowField`: the held card lights up from the finger, and its neighbors catch a thin line of light on the edges that face it.

<Demo id="card-light" :height="760" finger />

## A single card

```kotlin
SolidCard(Modifier.fillMaxWidth(), onClick = { open() }, padding = PaddingValues(18.dp)) {
    Text("Spending")
}
```

With neither `onClick` nor `onLongPress`, it is a plain panel. With a mouse, the card changes color instead of sinking, and a right-click counts as a long press.

## A set of cards

Wrap the cards in `GlowField` and add `fingertipGlow` to each, before `clip` and `background`:

```kotlin
GlowField {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (item in items) Box(
            Modifier.weight(1f).fingertipGlow(shape, corner = 26.dp).clip(shape).background(LayerColors.card).padding(16.dp),
        ) { Text(item) }
    }
}
```

It only watches touches and does not block taps, long presses or scrolling. The light goes out once the finger starts to scroll. Cards the finger passes over do not light up.

If the lifted card is drawn outside the `GlowField`, create the light with `rememberCardLight()`. Give it to `GlowField(light = …)` and to `Modifier.liftedGlow` on the lifted card. The [card board](/en/components/board) already does all of this.

## HDR {#hdr}

A white card is already the whitest colour a normal screen shows, so in light mode the glow has to be subtle. On an HDR screen, provide a `LocalBrightLight` and the lifted card becomes brighter than white while black text stays black. The [card board](/en/components/board) uses it too. It is off by default.

`times` is how much brighter the brightest edge gets. Keep it at 1.6 or below; more is harsh at night. `ask` receives `true` when a card is lifted and `false` once the light has faded, so you can request headroom from the system and give it back. On Android 15 and later:

```kotlin
val activity = LocalActivity.current
val usable = Build.VERSION.SDK_INT >= 35 && activity?.display?.isHdr == true
val bright = remember(activity) {
    if (!usable) null
    else BrightLight(1.6f) { on -> activity?.window?.desiredHdrHeadroom = if (on) 1.6f else 1f }
}
DisposableEffect(activity) {
    val window = activity?.window
    val before = window?.colorMode ?: ActivityInfo.COLOR_MODE_DEFAULT
    if (usable) {
        window?.colorMode = ActivityInfo.COLOR_MODE_HDR
        window?.desiredHdrHeadroom = 1f
    }
    onDispose {
        if (usable) {
            window?.desiredHdrHeadroom = 0f
            window?.colorMode = before
        }
    }
}
CompositionLocalProvider(LocalBrightLight provides bright) { Page() }
```

The system decides whether to grant headroom and how much. In sunlight, with brightness already at maximum, there is none, and the light looks like the normal one. HDR does not show in screenshots, recordings or the web demo above.

## A row in a list

For clickable elements of your own, use `SinkGlowFeedback` as the indication, after `clip`. For a row inside a card, set `sink` to `false`. Otherwise sinking opens a gap between rows:

```kotlin
val feedback = remember(dark) { SinkGlowFeedback(dark, sink = false) }
Modifier.clickable(remember { MutableInteractionSource() }, feedback) { open() }
```

## Parameters

`SolidCard`

| Parameter | Description | Default |
| --- | --- | --- |
| `onClick` / `onLongPress` | Run on tap and on long press | `null` |
| `color` | Background | `LayerColors.card` |
| `corner` | Corner radius | `Corners.Card` |
| `padding` | Inner padding | none |

`GlowField`

| Parameter | Description | Default |
| --- | --- | --- |
| `enabled` | Turns the light on or off | `true` |
| `light` | The light shared by the cards | `rememberCardLight()` |

`Modifier.fingertipGlow` takes the card's `shape` and `corner` (`24.dp` by default). Both should match the card.
