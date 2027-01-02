---
title: Switch content
group: motion
order: 3
---

# AppSwitchContent and AppDrillContent

`AppSwitchContent` replaces the block below a set of tabs. `AppDrillContent` walks into folders or nested categories. Both animate the height along with the content.

<Demo id="switch-content" :height="380" />

## Usage

```kotlin
AppSegmentedTabs(listOf("Today", "Later"), tab, { tab = it })
AppSwitchContent(tab, indexOf = { it }) { shown -> TaskList(shown) }
```

`indexOf` returns a state's position among the tabs and decides which way the content slides. Without it, the content only fades.

## Drilling down

```kotlin
AppDrillContent(path, depthOf = { it.size }) { here -> Folder(here) }
```

`depthOf` returns the level, with 0 as the root. Going deeper pushes the new level in from the right, going up slides back, and staying on the same level fades. A new level covers the old one, so each level needs its own background.

Back buttons are up to you. Just change `targetState`. For the back gesture and the back key, pass `onBack`, and pass `null` at the root so the page outside handles them:

```kotlin
AppDrillContent(path, depthOf = { it.size }, onBack = if (path.isEmpty()) null else { { path = path.dropLast(1) } }) { here -> Folder(here) }
```

The level shrinks while the gesture is held, goes back on release and springs back if the gesture is cancelled.

## Which one to use

- A sentence or a small piece changes: [SoftSwap](/en/components/soft-swap).
- A card opens into a full page: [Shared element](/en/components/shared-element).
- One list shows different items: use `Modifier.animateItem()` on the items.

## Parameters

`AppSwitchContent`

| Parameter | Description | Default |
| --- | --- | --- |
| `targetState` | The current state | required |
| `indexOf` | Position among the tabs, which sets the direction | `null` |
| `contentAlignment` | How the two versions line up | `Alignment.TopStart` |

`AppDrillContent`

| Parameter | Description | Default |
| --- | --- | --- |
| `targetState` | The current level | required |
| `depthOf` | Level number, 0 at the root | required |
| `contentKey` | States with equal keys do not animate | the state itself |
| `onBack` | Goes up one level; `null` at the root. Handles the back gesture when given | `null` |
