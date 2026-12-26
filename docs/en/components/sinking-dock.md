---
title: Sinking dock
group: page
order: 4
---

# SinkingDock

Moves a bottom bar out and back. When another page opens, the bar narrows and sinks. When you return, it rises from the edge and its icons appear from the center outward. It does not draw the bar itself; it usually holds a [glass bottom bar](/en/components/glass-bottom-bar).

<Demo id="sinking-dock" :height="600" />

## Usage

```kotlin
SinkingDock(away = stack.size > 1, Modifier.align(Alignment.BottomCenter)) {
    GlassBottomTabs(
        tabs = tabs.mapIndexed { i, tab ->
            GlassTab(i) { selected -> TabIcon(tab, selected, Modifier.dockItem(i, tabs.size)) }
        },
        selectedIndex = selected,
        onTabSelected = { selected = it },
        capsuleModifier = Modifier.dockBody(),
    )
}
```

- `dockBody()` marks the bar itself; positions are measured from it.
- `dockItem(index, count)` goes on each tab's content so the icons arrive one after another.

The bar belongs to the layer above all the tabs. Do not place it inside one of the pages.

## Where the bar is

`DockState.restBounds` is where the bar sits at rest, in window coordinates. It stays the same while the bar moves and after it has gone, so use it for anything that flies to the bar or grows from it. `DockState.sunk` goes from 0 (at rest) to 1 (gone) and changes every frame; read it in `graphicsLayer`.

## Standing on the bar

`perch` content sits on the bar's top edge, as wide as the bar, and takes no height. It does not sink with the bar. Use `sunk` to make it leave.

```kotlin
val dock = rememberDockState()

SinkingDock(away, state = dock, perch = {
    Text("3 stops today", Modifier.align(Alignment.Center).graphicsLayer { alpha = 1f - dock.sunk })
}) { … }
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `away` | Whether the bar leaves or returns | required |
| `state` | Position and progress, from `rememberDockState()` | its own |
| `peek` | How much shows while a back gesture is held; 0 means none | `{ 0f }` |
| `perch` | Content standing on the bar | empty |
| `content` | The bar | required |

On wide screens, use a [side dock](/en/components/side-dock) instead.
