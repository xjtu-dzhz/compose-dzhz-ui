---
title: Page host
group: page
order: 3
---

# PageHost

Runs the pages of your app. A page opened from a card grows out of that card and shrinks back into it. Any other page slides in from the right.

<Demo id="page-host" :height="620" finger />

## Usage

Each page implements `PageRoute`. The `id` links the card you tapped to the page it opens, so it must stay the same for the same page.

```kotlin
sealed class Screen(override val id: String) : PageRoute {
    data object Album : Screen("album")
    data class Place(val index: Int) : Screen("place/$index")
}

val stack = remember { navBackStackOf(Screen.Album) }

fun open(to: Screen) {
    ExpandOrigins.onPush(to, aboveRoot = stack.size == 1)
    stack.add(to)
}
fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }

PageHost(stack, ::back) { expand ->
    rootPage<Screen.Album>(stack) { Album(::open) }
    page<Screen.Place>(expand(Screen.Place::class)) { route -> Place(route.index, ::back) }
}
```

Register the bottom page with `rootPage` and the rest with `page`. Call `ExpandOrigins.onPush` before every push; it decides whether this page starts from a card.

## Growing out of a card

```kotlin
val zoom = rememberZoomOrigin(26.dp)

Box(
    Modifier
        .then(zoom.modifier)
        .clip(RoundedCornerShape(26.dp))
        .clickable { zoom.open(route) { open(route) } },
) { … }
```

- Put `zoom.modifier` before the clip and background, with the same corner radius as the card.
- Pass `round = true` for circular buttons.
- On the way back the page lands where the card is now, even if the list has scrolled.
- Origins are stored per page type, one at a time. If a page opens another of the same type, the first one slides away on return instead.

## Going back

Swipe right anywhere on the page. It follows your finger and springs back if you stop short. Content that scrolls sideways gets the gesture first, and mouse drags are ignored. If a page needs horizontal swipes for itself, turn this off with `canSwipeBack`.

See the [navigation guide](/en/guide/navigation) for page signals and the order in which back is handled.

## Parameters

`PageHost`:

| Parameter | Description | Default |
| --- | --- | --- |
| `backStack` | The page stack, from `navBackStackOf` | required |
| `onBack` | Pops one page | required |
| `screenCornerPx` | Screen corner radius in pixels | `0f` |
| `canSwipeBack` | Whether the current page can be swiped away | `{ true }` |
| `pages` | Registers the pages | required |

`page`:

| Parameter | Description | Default |
| --- | --- | --- |
| `transition` | Use `expand(Page::class)` | required |
| `behind` | Color revealed when a page without a scaffold recedes; pages with one reveal the scaffold's own background | the theme's `surface` |
| `background` | Full-screen background that does not recede | empty |

`rememberZoomOrigin`:

| Parameter | Description | Default |
| --- | --- | --- |
| `corner` / `shape` | Corner radius, or a full shape | rectangle |
| `round` | Whether it is a circular button | `false` |
| `face` | What to draw during the transition; otherwise the card as it looks now | `null` |
