---
title: Wallpaper glass
group: glass
order: 4
---

# Wallpaper glass

Glass cards over a still background. The background is captured once and each card takes its own part of that image, so a screen full of cards stays light. For backgrounds that scroll or change, use a [glass panel](/en/components/glass-panel).

<Demo id="wallpaper-glass" :height="600" />

## A page with a wallpaper

`PageWallpaperHost` draws the background, captures it and provides the result as `LocalWallpaperGlass`:

```kotlin
PageWallpaperHost(PageWallpaper(image = base64, blur = 0), frostCards = true) {
    val glass = LocalWallpaperGlass.current
    …
}
```

`image` is a Base64-encoded picture. Nothing is captured unless `frostCards` is true. From a `blur` of 5 the background is already too soft for glass to show, so there is no capture, `LocalWallpaperGlass` is `null`, and cards should use a plain fill.

A `PageScaffold` inside it stops drawing its own background and lets the wallpaper show.

## Your own background

For a gradient or a pattern you draw yourself, connect the parts by hand:

```kotlin
val layer = rememberGraphicsLayer()
val glass = rememberWallpaperGlass(layer, enabled = true, frostRadius = LiquidGlassBlur)
val source = rememberGlassLayer(layer, onDraw = glass.recordBackground).also { it.onRecorded = glass::markDirty }

Canvas(
    Modifier.fillMaxSize()
        .graphicsLayer()
        .recordGlass(source)
        .onGloballyPositioned { glass.coordinates = it },
) { drawPattern() }
```

`graphicsLayer()` gives the background its own layer so moving cards do not redraw it. When the background changes it is captured again automatically, after about 0.1 seconds. It does not suit a background that never stops moving.

## Ready-made parts

With a wallpaper in place, these let it through, and fall back to a solid fill without one. There is nothing to check yourself:

```kotlin
WallpaperCard(hue = DzhzTheme.colors.accent, onClick = { open() }) {
    ListRow("Ferry to the lighthouse", note = "Leaves at 9:40")
}
```

- `WallpaperCard` is a card. `hue` adds a light tint and `strength` sets how much. Secondary text inside it darkens when the wallpaper shows.
- [`WallpaperPanel`](/en/components/wallpaper-panel) is the strip at the top of a page.
- The cells of a [`WeekGrid`](/en/components/week-grid) do it on their own.

For other shapes, use `wallpaperGlass`. It returns a modifier, or `null` without a wallpaper, in which case you draw a solid fill:

```kotlin
val glass = wallpaperGlass(corner = 26.dp, fill = DzhzTheme.colors.card.copy(alpha = 0.68f))
Box {
    Spacer(Modifier.matchParentSize().then(glass ?: Modifier.clip(shape).background(DzhzTheme.colors.card)))
    Content()
}
```

Call it once for each element. Do not share one modifier between two.

## Choosing the glass yourself

Keep the glass in its own node behind the text, so the text is not redrawn when the card moves:

```kotlin
Box {
    Spacer(Modifier.matchParentSize().liquidGlass(glass, 26.dp, tint = liquidGlassFill(dark), rimAlpha = wallpaperGlassRimAlpha(dark)))
    CardText()
}
```

- `liquidGlass` refracts at the edges and has a thin highlight. The background must be fairly clear for this to show, so use `LiquidGlassBlur` as the `frostRadius`.
- `softGlass` is blur and a soft light, with no shader. It reads the capture from `LocalWallpaperGlass`; without a `frost` layer, set `sampled` to `glass.ready`. Use `WallpaperGlassBlur` as the `frostRadius`.

Where `wallpaperGlassSupported` is false (Android 12 and below), `liquidGlass` is reduced to a translucent fill. Use `softGlass` there.

## Parameters

| Name | Parameter | Default |
| --- | --- | --- |
| `WallpaperCard` | `hue`, the tint | none |
| | `strength`, how much of it | `1f` |
| | `onClick`, `onLongPress`, `corner`, `padding` | same as `SolidCard` |
| `wallpaperGlass` | `corner`, `fill` for when nothing can be sampled | required |
| `rememberWallpaperGlass` | `backgroundLayer`, the background's layer | required |
| | `enabled`, whether to capture | required |
| | `frostRadius`, how much to blur | required |
| `liquidGlass` | `glass`, `radius`, `tint` over the glass, `rimAlpha` for the highlight | required |
| `softGlass` | `frost`, a blurred layer used until the capture is ready; may be `null` | required |
| | `radius`, `fill`, `softLight`, `dark` | required |
| | `sampled`, whether the background shows through | `frost != null` |
| `PageWallpaper` | `blur` in dp | required |
| | `imageOpacity`, 0 to 100 | `100` |
| | `cardRefraction`, cards refract, so the capture is blurred less | `false` |
