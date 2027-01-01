---
title: Floating tools
group: controls
order: 16
---

# FloatingTools

A bar of tools floating over a piece of content. Place it vertically at the edge of a map or picture, or horizontally at the bottom during multiple selection, with a line saying how many are selected.

<Demo id="floating-tools" :height="500" />

## Usage

```kotlin
FloatingTools(
    listOf(
        FloatingTool(SoftIcons.Layers.outline, "Layers", on = layers) { layers = !layers },
        FloatingTool(SoftIcons.Locate.outline, "Locate", busy = locating) { locate() },
    ),
    Modifier.align(Alignment.CenterEnd),
    vertical = true,
)
```

Tap a tool, or hold, slide to the one you want and release. Releasing outside the bar selects nothing. From the keyboard, Tab moves between tools and Enter or Space activates one.

## Adding and removing tools

When `tools` changes, icons pop in and out and the bar resizes with them. `label` is the identity of a tool and is also read by screen readers, so it must be unique within a bar. Do not change it when the state changes, or it is treated as a different tool.

## During multiple selection

Control the bar with `visible` instead of removing it with `if`, so that the closing animation can finish. `title` is shown only on horizontal bars, and its digits roll when they change.

```kotlin
FloatingTools(tools, visible = picked.isNotEmpty(), title = "${picked.size} selected")
```

## Parameters

`FloatingTools`:

| Parameter | Description | Default |
| --- | --- | --- |
| `tools` | The tools | required |
| `modifier` | Set the position here | `Modifier` |
| `vertical` | Stack the tools vertically | `false` |
| `visible` | Whether it is shown | `true` |
| `title` | Text before the icons, horizontal only | `null` |

`FloatingTool`:

| Parameter | Description | Default |
| --- | --- | --- |
| `icon` / `label` / `onClick` | Icon / name / action | required |
| `on` | Turned on: the icon takes `tint` and gets a light background | `false` |
| `busy` | In progress: shows a spinner and ignores taps | `false` |
| `enabled` | Whether it responds | `true` |
| `dot` | A red dot at the top right | `false` |
| `tint` | Color when turned on | accent color of the theme |
