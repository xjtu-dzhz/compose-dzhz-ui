---
title: Theme reveal
group: motion
order: 12
---

# ThemeReveal

When the theme changes between light and dark, or to another accent, the old picture stays for a moment while the new one spreads from the point you pressed until it fills the window.

<Demo id="theme-reveal" :height="600" />

The demo changes only its own theme and leaves the rest of this site alone. In an app you change the outermost `DzhzTheme` in the same way.

## Usage

Put the change itself inside `ThemeReveal.change`:

```kotlin
var dark by remember { mutableStateOf(false) }

DzhzTheme(dark = dark) {
    GlassWindow(glass = true) {
        PillButton("Switch theme", { ThemeReveal.change { dark = !dark } })
    }
}
```

`GlassWindow` hosts the reveal. If you do not use it, wrap the window in `ThemeRevealHost`. With neither, the theme simply changes with no transition.

You can call it from anywhere without passing state around. It also works for other changes that affect the whole window, such as switching [skins](/en/guide/skin).

## When it does not play

- The setting changes but the picture does not, for example from "Light" to "Follow system" while the system is light. Pass `animate = false`.
- The system has animations turned off. The change is immediate.
- The device cannot run the shader, or reduced effects are on. The old picture fades out instead of opening from the finger.

For changes nobody tapped for, such as a schedule, pass `fromTouch = false` to spread from the center of the window.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `fromTouch` | Spread from the latest press, or from the center when `false` | `true` |
| `animate` | `false` changes at once | `true` |
| `change` | The code that changes the theme | required |
