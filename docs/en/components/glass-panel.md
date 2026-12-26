---
title: Glass panel
group: glass
order: 3
---

# GlassPanel

A rounded sheet of glass sized by its content. Use it for things that float over a page: an input bar, a bubble, a small set of tools.

<Demo id="glass-panel" :height="600" />

## Usage

```kotlin
val source = rememberGlassPageBackdrop()

Box(Modifier.fillMaxSize()) {
    Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(DzhzTheme.colors.page)) { Messages() }
    GlassPanel(source, Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
        Text("Write something", Modifier.padding(18.dp))
    }
}
```

The panel sits next to the recorded layer, not inside it. With a `PageScaffold`, record the scaffold and place the panel outside it:

```kotlin
Box(Modifier.fillMaxSize()) {
    PageScaffold("Messages", source?.recordInto(Modifier) ?: Modifier) { padding -> … }
    GlassPanel(source, Modifier.align(Alignment.BottomCenter).padding(16.dp)) { … }
}
```

Move the panel with `Modifier.offset`. To scale or fade it as a whole, use `ProvideGlassHostTransform`; see the [glass guide](/en/guide/glass).

## Color

`tint` is a color laid over the glass. The lower its alpha, the clearer the background. Keep it at 0.3 or above when there is text on the panel, or busy backgrounds will make it hard to read.

When the source is `null` the panel is solid: white in the light theme, black in the dark one. If your text is white, pass your own `fallbackColor`.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `pageBackdrop` | What the glass samples | required, may be `null` |
| `cornerRadius` | Corner radius | `Corners.Card`, 26dp |
| `tint` | Color over the glass, including alpha | white or black at 55% |
| `fallbackColor` | Background when glass is not available | white or black |
| `blurRadius` | Blur behind the panel, in pixels | `10f` |

The panel has no shadow. Add one yourself if you need it.
