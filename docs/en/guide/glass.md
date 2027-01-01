---
title: Glass
order: 3
---

# Glass

A glass control draws whatever is behind it. The content is recorded into a layer, and the control takes the part it covers and adds blur, refraction and highlights. Every glass control therefore needs a source to sample. Without one it falls back to a solid surface.

## Setup

Wrap the app in `GlassWindow`. Menus, sheets and the glass top bars of your pages rely on it:

```kotlin
DzhzTheme {
    GlassWindow(glassEffectsSupported) { App() }
}
```

The first argument decides whether pages use a glass top bar. With `false` the bar is solid.

## Glass lighting

Provide `LocalGlassLightIntensity` outside `GlassWindow` to adjust highlights and glow on the bottom bar, floating toolbars and menus together. Blur, shadows, press feedback and page transitions stay the same.

```kotlin
import androidx.compose.runtime.CompositionLocalProvider
import io.github.dzhz.ui.glass.live.GlassLightIntensity
import io.github.dzhz.ui.glass.live.LocalGlassLightIntensity

CompositionLocalProvider(LocalGlassLightIntensity provides GlassLightIntensity.Weak) {
    GlassWindow(glassEffectsSupported) { App() }
}
```

| Intensity | Edge highlights | Inner glow and caustics |
| --- | ---: | ---: |
| `Weak` | 25% | 10% |
| `Balanced` | 60% | 45% |
| `Strong` | 100% | 100% |

Each percentage scales the control's original intensity in the current theme. The library defaults to `Strong`. The demo starts at `Weak` and lets you change it under **Me → Appearance → Glass lighting**. Turning off `LocalGlassContourGlowEnabled` or turning on `LocalReducedEffects` disables the highlights and glow while preserving the selected intensity.

## Where the source comes from

| Where | Source |
| --- | --- |
| Top bar and round buttons of a [page scaffold](/en/components/page-scaffold) | Recorded by the scaffold; nothing to do |
| Menus | `GlassWindow` records the whole window |
| [Bottom bar](/en/components/glass-bottom-bar) | `rememberGlassBarBackdrop()`, passed through `LocalGlassBarBackdrop` |
| [Side bar](/en/components/side-dock) and [glass panel](/en/components/glass-panel) | `rememberGlassPageBackdrop()`, passed as a parameter |
| Many cards on a still background | [Wallpaper glass](/en/components/wallpaper-glass) |

Bars and panels need you to record the content, always in the same way:

```kotlin
val source = rememberGlassPageBackdrop()

Box(Modifier.fillMaxSize()) {
    Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(surface)) { Content() }
    GlassPanel(source) { … }
}
```

- Attach a source to one node only.
- Put `recordInto` before `background` so the background is recorded. If the background is drawn further out, supply it with `source.setBase(color)`.

Page and bottom bar sources are separate layers by default, so call `setBase` on each when both need a background. `asPageBackdrop()` on the bar source shares its layer, and one call is enough.

## Glass must not record itself

Place a glass control **outside** the recorded layer, next to it. Inside, it would be sampling itself; nothing can be sampled in that case and the glass comes out empty.

Two common mistakes:

- Recording the whole page, top and bottom bars included. Record the content only.
- Putting a `GlassPanel` in the body of a `PageScaffold` and sampling `padding.glass?.source`. Place the panel outside the scaffold and record through the scaffold's `modifier`.

## No group effects around glass

Glass draws its shadow outside its own bounds. If a parent applies alpha, scale, blur or clipping, the shadow is cut into a rectangle, and scaling also makes the sampling lag by a frame. Do not put any of these around a glass control:

- `Modifier.alpha`, `scale`, `blur` or `clip`, or a `graphicsLayer` that sets those properties
- `fadeIn`, `scaleIn`, `Crossfade`, or `AnimatedVisibility` and `AnimatedContent` without explicit transitions

To fade or scale the control as a whole, let the glass do it through `ProvideGlassHostTransform`:

```kotlin
val shown by animateFloatAsState(if (visible) 1f else 0f)

ProvideGlassHostTransform(scale = { 0.6f + 0.4f * shown }, alpha = { shown }) {
    GlassToolbarActionButton({ add() }) { Icon(SoftIcons.Add.outline, "Add") }
}
```

Both values are read while drawing, so the animation does not recompose. It applies to glass controls such as round buttons and panels, not to ordinary content beside them. Moving glass is fine; use `Modifier.offset`. Page transitions are fine too, because the shadows stay within the screen.

The same applies to ordinary controls that draw their own shadow. Set alpha, scale and `shadowElevation` in one `graphicsLayer`; split across two layers, the shadow is clipped.

## When glass is not available

| Platform | Full effect | Otherwise |
| --- | --- | --- |
| Android | 15 and later | A simpler material; the top bar has an even blur with no fade |
| iOS | Always | |
| HarmonyOS | Always | |
| Desktop | The window is hardware accelerated and you set `DesktopGraphics.accelerated = true` | No source |
| Web | The browser has hardware-accelerated WebGL 2 | No source |

`glassEffectsSupported` tells you whether the full effect is available, and `glassBarSupported` whether anything can be sampled. When it cannot:

- Top bars, round buttons, menus, `GlassPanel` and the side bar become solid. Layout and gestures stay the same.
- `GlassBottomTabs` draws nothing, so provide a solid bar yourself.

Refraction in wallpaper glass is separate and works from Android 13; see `wallpaperGlassSupported`.

The fallback is solid rather than translucent so that text always stays readable.

## Battery

Glass is redrawn every time the content behind it changes.

- A source records nothing while no glass is sampling it, so keeping one around costs nothing.
- Avoid placing things that move all the time behind glass. If you must, start the animation with `VisiblePageEffect` so it stops when the page is hidden. With `pauseWhileSettling = true` it also stops during transitions.
- For a still background, call `source.setStaticSnapshot(true)` so several pieces of glass share one reduced image. Leave it off for content that scrolls.
- For many cards, use wallpaper glass rather than one `GlassPanel` each.
- Let the bottom bar sample only the current page's content with `SampleForGlassBar`; see [Glass bottom bar](/en/components/glass-bottom-bar).
