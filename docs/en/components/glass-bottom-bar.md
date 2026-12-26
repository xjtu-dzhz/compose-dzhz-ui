---
title: Glass bottom bar
group: glass
order: 1
---

# GlassBottomTabs

A glass capsule floating over the content. Tap a tab, or hold and slide sideways and release on the one you want. Only the selection changes shape; the bar itself stays steady.

<Demo id="glass-bottom-bar" :height="600" />

## Usage

Record the content first, then draw the bar outside it:

```kotlin
val source = rememberGlassBarBackdrop()
val surface = DzhzTheme.colors.page

Box(Modifier.fillMaxSize()) {
    Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(surface)) { Pages() }
    CompositionLocalProvider(LocalGlassBarBackdrop provides source) {
        GlassBottomTabs(
            tabs = tabs.map { tab -> GlassTab(tab) { selected -> TabIcon(tab, selected) } },
            selectedIndex = selected,
            onTabSelected = { selected = it },
            modifier = Modifier.align(Alignment.BottomCenter),
            maxWidth = 420.dp,
        )
    }
}
```

- Put `recordInto` before the background so the background is recorded too. Otherwise the glass samples transparent pixels.
- The bar must not be inside the recorded layer.
- Leave room for the bar at the bottom of lists so the last item is not covered.

## When glass is not available

On computers and browsers without hardware acceleration, `rememberGlassBarBackdrop()` returns `null` and `GlassBottomTabs` draws nothing. Provide a solid bar yourself:

```kotlin
if (source != null) GlassBottomTabs(…) else PlainBottomBar(…)
```

## Drawing less

If a page already has a glass top bar, register its content layer from inside the page. The bottom bar then samples the content only and skips the top bar:

```kotlin
PageScaffold("Photos") { padding ->
    SampleForGlassBar(padding.glass?.source, active = LocalPageVisible.current.value)
    …
}
```

`LocalGlassBarBackdrop` has to be provided around the pages for this to work.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `tabs` | The tabs. Content is laid out in a row; `selected` includes the preview while sliding | required |
| `selectedIndex` | Selected tab; -1 for none | required |
| `onTabSelected` | Called with the chosen tab | required |
| `maxWidth` | Maximum width of the capsule, centered | unlimited |
| `capsuleModifier` | Applied to the capsule itself, without its margins | `Modifier` |

See [Sinking dock](/en/components/sinking-dock) for moving the bar out and back, [Tab page host](/en/components/tab-page-host) for switching pages, and [Side dock](/en/components/side-dock) for wide screens.
