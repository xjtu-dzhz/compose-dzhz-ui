---
title: Silk light
group: motion
order: 11
---

# SilkLight

A full-screen moving background. A few soft lights drift, tint one another and fold like silk.

<Demo id="silk-light" :height="600" />

## Usage

```kotlin
Box(Modifier.fillMaxSize()) {
    SilkLight(if (LocalIsDarkTheme.current) SilkPalettes.Dusk else SilkPalettes.Dawn)
    Text("Your year", Modifier.align(Alignment.Center))
}
```

Keep it for rare moments, such as the first launch after an update or the opening of a yearly review. It never stops moving, which competes with content and uses power, so do not put it behind everyday pages. For the background of a card, use [MeshBackground](/en/components/mesh-background).

## Opening

`bloom` says how far the light has spread from the center: 0 is the plain base color and 1 is full. It is read while drawing, so you can pass an animated value:

```kotlin
val bloom = remember { Animatable(0f) }
LaunchedEffect(Unit) { bloom.animateTo(1f, tween(2600, easing = AppDecelerate)) }

SilkLight(SilkPalettes.Dawn, bloom = { bloom.value })
```

## Pausing and fallback

The picture freezes when the page is hidden, when the app is in the background, or when the system or the app asks for reduced motion. Devices that cannot run the shader show a still gradient.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `colors` | `SilkColors`: `base`, four lights `a` to `d`, and `sheen` for the strength of the highlight | required |
| `speed` | Speed, where 1 is normal | `1f` |
| `bloom` | How far the light has spread | full |
