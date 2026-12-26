---
title: Side dock
group: page
order: 5
---

# SideDock

A vertical bar that replaces the bottom bar on wide screens, resting in the bottom left or right corner. `SideDock` handles position and motion, `GlassSideBar` draws the tabs in glass, and `sideDockInsets` makes room in the page.

<Demo id="side-dock" :height="600" />

## Usage

```kotlin
val source = rememberGlassPageBackdrop()

Box(Modifier.fillMaxSize()) {
    Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(DzhzTheme.colors.page)) {
        Page(Modifier.padding(sideDockInsets(onRight, GlassSideBarWidth)))
    }
    SideDock(away = stack.size > 1, onRight = onRight) {
        GlassSideBar(tabs, selected, { selected = it }, pageBackdrop = source)
    }
}
```

`SideDock` fills the window and sits above the page; empty areas let touches through. Keep it outside the layer that is recorded. The [glass guide](/en/guide/glass) explains why.

## Switching sides

Change `onRight` to move the bar. Give `sideDockInsets` the same `onRight`, `fold` and `insets` as `SideDock` so the page makes the right amount of room. It measures the whole window, so do not use it in a pane that covers only part of it.

On foldables, pass the hinge bounds as `fold` and the bar stays on one side of it.

## Selecting

Tap a tab, or hold and drag up and down; it settles on the nearest one. The material, the selection and the press feedback are the same as in the [bottom bar](/en/components/glass-bottom-bar). In a short window the tabs get shorter.

`GlassSideBar` already animates each tab in and out, so leave `dockItem` out of the tab content. Without a source it uses a solid background.

## Parameters

`SideDock`:

| Parameter | Description | Default |
| --- | --- | --- |
| `away` | Whether the bar leaves or returns | required |
| `onRight` | Rest on the right | required |
| `state` | Same as in [Sinking dock](/en/components/sinking-dock) | its own |
| `fold` | Hinge bounds in window coordinates | `null` |
| `insets` | Areas the bar avoids | `sideDockSafeInsets()` |
| `peek` / `perch` | Amount shown during a back gesture; content on the bar's inner edge | empty |

`GlassSideBar`:

| Parameter | Description | Default |
| --- | --- | --- |
| `tabs` | The tabs, `GlassTab(key) { selected -> … }` | required |
| `selectedIndex` | Selected tab; -1 for none | required |
| `onTabSelected` | Called with the chosen tab | required |
| `pageBackdrop` | What the glass samples | `null` |

`sideDockInsets`:

| Parameter | Description | Default |
| --- | --- | --- |
| `onRight` / `width` | Which side, and the bar's width | required |
| `beside` | Extra room next to the bar | `0.dp` |
| `content` | What the page avoids without a bar | system bars and cutout |
