---
title: Mouse and keyboard
order: 5
---

# Mouse and keyboard

Components come with two input profiles, touch and pointer. Desktop and the web use the pointer profile by default, Android, iOS and HarmonyOS the touch profile. The pointer profile adds mouse and keyboard controls and shortens animations. Touch keeps working, so a laptop with a touchscreen can use both.

The HarmonyOS sample tracks mice, touchpads and full keyboards. The [host](./getting-started.md) passes their availability through `OhosWindowEnvironment.pointer`. An explicit `inputProfile` on `DzhzTheme` takes precedence.

## Choosing a profile

`DzhzTheme` picks one for the platform. You can set it yourself:

```kotlin
DzhzTheme(inputProfile = InputProfile.Pointer) { App() }
```

Read the current profile in your own components:

```kotlin
val profile = LocalInputProfile.current

if (profile.isPointer) RefreshButton()
tween<Float>(profile.motionMs(320))
```

`motionMs` takes the duration for touch and returns half of it for a pointer.

## Right-click is a long press

Where something can be long-pressed, use `appCombinedClickable` instead of `combinedClickable`. The parameters are the same. With the pointer profile, a right-click runs `onLongClick`, and in nested items the innermost one receives it.

```kotlin
Row(Modifier.appCombinedClickable(onClick = { open() }, onLongClick = { showMenu() }))
```

If you only need the right-click, or its position, use `onSecondaryClick`:

```kotlin
Box(Modifier.onSecondaryClick { position -> showMenuAt(position) })
```

It runs when the button is released, and never with the touch profile.

## Keyboard shortcuts

| Keys | Action | Provided by |
| --- | --- | --- |
| F5, Ctrl+R, Command+R | Refresh | [DropRefresh](/en/components/drop-refresh) |
| ← → | Switch tabs | `AppTabPager` |
| Arrow keys, Home, End, Page Up, Page Down, Enter | Choose a date | [AppDatePickerDialog](/en/components/date-picker) |

While a text field has focus, it sees the keys first. Pages that are not visible do not respond. The refresh and tab shortcuts need a surrounding `DzhzTheme` with the pointer profile.

If you use `HorizontalPager` directly, connect the left and right arrow keys with `HorizontalArrowKeys`. Return `false` if the key was not used, and it is passed further out:

```kotlin
HorizontalArrowKeys { step ->
    val target = page + step
    (target in 0 until count).also { if (it) scope.launch { pager.animateScrollToPage(target) } }
}
```

## Refreshing

A mouse cannot drag a list. When a page puts `DropRefresh` inside a `PageScaffold`, a refresh button therefore appears in the top bar. Outside a scaffold, provide your own.

## Zooming with the wheel

Holding Ctrl (Command on macOS) while scrolling works like a pinch. [ZoomableBox](/en/components/zoomable-box) already supports it. For your own content, use `onWheelZoom`:

```kotlin
Modifier.onWheelZoom { center, factor -> zoomAround(center, factor) }
```

`center` is the position of the pointer, and `factor` is the change in scale, above 1 to zoom in. Scrolling without Ctrl is left to the page.

## Hovering

Rows and cards that can be tapped are tinted slightly under the pointer. Your own components get this from `clickable`. `pressScale` and `pressHighlight` also react to hovering, provided that their `MutableInteractionSource` is connected to a `clickable` or `hoverable`.

[SwipeActionRow](/en/components/swipe-action-row) shows its swipe actions as buttons on the right while the pointer is over the row.

## Dragging

- Dragging with a mouse does not swipe back or switch bottom-bar pages, so give pages a back button.
- For reordering lists, use `detectReorderDragGestures`. A finger has to hold first, while a mouse starts dragging after moving 4dp. Pass `LocalInputProfile.current.isPointer` as `pointer`.
