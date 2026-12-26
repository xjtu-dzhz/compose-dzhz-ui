---
title: Motion
order: 7
---

# Motion

Follow these rules when you write your own components and pages. They keep your timing in step with the library and avoid needless redrawing.

## Read animated values only while drawing

Read them inside `graphicsLayer { }` or `drawBehind { }`. Each frame then redraws that one area without recomposing. Pass them down as `State<Float>` or `() -> Float`, and do not unwrap them with `by` in composition.

```kotlin
val shown = animateFloatAsState(if (open) 1f else 0f)

Box(Modifier.graphicsLayer { alpha = shown.value })
```

This is why library parameters such as `progress` on `PillButton` and `bloom` on `SilkLight` take a `() -> Float`.

## Springs

Use springs for anything that follows a finger or can be interrupted, and hand over the finger's velocity on release. `responseSpring` is written as a damping ratio and a period in seconds:

```kotlin
offset.animateTo(0f, responseSpring(damping = 1f, response = 0.35f), initialVelocity = velocity)
```

With `damping` at 1 there is no overshoot. A smaller `response` is faster. When the value is in pixels, raise the third parameter, `threshold`, to about `0.5f` so the spring does not keep working on differences nobody can see.

## Curves

Use these to turn progress into opacity, blur or size, not to control time:

| Function | What it does |
| --- | --- |
| `smooth(t)` | Eases at both ends and clamps out-of-range input |
| `smoother(t)` | Eases more gently at both ends |
| `ramp(t, from, to)` | Goes from 0 to 1 while progress moves from `from` to `to` |

`ramp` staggers several properties within one animation, and `from` may be larger than `to`:

```kotlin
Modifier.graphicsLayer {
    val t = progress.value
    alpha = ramp(t, 0.2f, 0.7f)
    scaleX = 0.96f + 0.04f * smooth(t)
}
```

For animations with a fixed duration, use `AppDecelerate` for things that pop up or expand. For slides inside a page, use the duration and easing in `AppPageMotion`.

## Entrances

`Modifier.enterOnce()` fades a block in from slightly below, one time only:

```kotlin
SolidCard(Modifier.enterOnce().fillMaxWidth()) { … }
```

The order comes from each block's height on screen, so there is no index to pass. Only the first screenful animates. Items that scroll in later are simply there, and returning to the page does not replay anything. During page transitions `LocalEnterAnimations` turns entrances off so that content and page do not move separately.

For charts and progress bars that are revealed, use `rememberRevealProgress(key)`. It replays only when `key` changes.

## System animation settings

People can slow animations down or turn them off, and Apple platforms and the web also have a reduced motion setting. `tween`, `spring` and `Animatable` already respect this.

If you advance an animation by real time, convert it yourself:

| | |
| --- | --- |
| `SystemMotion.scale` | 1 is normal, 2 is twice as slow, 0 is off |
| `SystemMotion.scaled(seconds)` | For transitions: converts real seconds to animation time |
| `SystemMotion.loopRate` | For loops: seconds to advance per second, 0 when animations are off |
| `SystemMotion.reduced` | The system asks for reduced motion |

If your app has its own switch for simpler effects, provide `LocalReducedEffects` outside `DzhzTheme`. When it is on, decorative background motion stops, and [streaming text](/en/components/streaming-text), [theme reveal](/en/components/theme-reveal) and the [privacy veil](/en/components/privacy-veil) do without blur and shaders. It is `true` automatically when the system asks for reduced motion.

```kotlin
CompositionLocalProvider(LocalReducedEffects provides simple) {
    DzhzTheme { … }
}
```

## When ambient animation stops

For anything that moves all the time, take the time from `rememberAmbientSeconds` rather than an infinite transition. It advances about 30 times a second. It pauses in these cases and continues afterwards:

- the page is covered, or is not the current tab;
- a page transition is running;
- the app is not in the foreground;
- the system has animations turned off;
- reduced effects are on and `decorative` is `true`.

`LocalPageVisible` says whether a page can be seen. `PageHost` and `TabPageHost` provide it. If you write your own page container, provide it too.

Keep moving backgrounds for rare moments. Everyday pages should be still, or stop after a few seconds as `HeroMesh` does. This matters most behind glass bars, because any movement there makes the glass sample again.

Components that use these rules: [Soft swap](/en/components/soft-swap), [Mesh background](/en/components/mesh-background), [Silk light](/en/components/silk-light).
