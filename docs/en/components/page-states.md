---
title: Page states
group: feedback
order: 2
---

# LoadingState, ErrorState, EmptyState, ClosedState

What to show when there is no content. Each of the four reasons has its own composable, with matching icons, colors and type.

<Demo id="page-states" :height="420" />

## Usage

```kotlin
when {
    error != null -> ErrorState(error, onRetry = { load() })
    photos == null -> LoadingState("Loading photos…")
    photos.isEmpty() -> EmptyState("No photos yet", "Photos you take will appear here")
    else -> PhotoGrid(photos)
}
```

| State | When to use it |
| --- | --- |
| `LoadingState` | Loading. It waits 150 ms before fading in, so fast requests do not flash |
| `ErrorState` | Something failed and can be retried |
| `EmptyState` | Loading worked, but there is nothing to show |
| `ClosedState` | Not open yet, or outside opening hours. It avoids red and does not push a retry |

For the first load of a list, a skeleton may fit better. See [Loading](/en/components/loading).

## While retrying

Set `retrying` to `true` once the retry is sent. The button becomes a spinner and cannot be tapped again, and the message stays until there is a result.

```kotlin
ErrorState(message, onRetry = { retry() }, retrying = retrying, title = "Photos did not load")
```

## Where to put it

- In sheets and cards, pass `compact = true` for a smaller icon and tighter spacing.
- When a whole page is empty but should still support pull to refresh, wrap the state in `FullPageState { … }`. It fills the screen and scrolls. Give the state `Modifier.align(Alignment.Center)` to center it.

When filters sit above the state and it cannot fill the screen, pass `Modifier.heightIn(min = 320.dp)` so that it does not stick to the top.

## Treating an error as closed

Some services report "not open yet" as an error. Provide `LocalClosedNotice`, and any message for which it returns `true` is shown as a `ClosedState`.

```kotlin
CompositionLocalProvider(LocalClosedNotice provides { message -> "not started" in message }) { App() }
```

## Parameters

`ErrorState`:

| Parameter | Description | Default |
| --- | --- | --- |
| `message` | The reason | required |
| `onRetry` | Retry. Without it there is no button | `null` |
| `retrying` | A retry is in progress | `false` |
| `title` | Which step failed | `null` |
| `secondaryAction` | More content below the button | `null` |

`EmptyState` and `ClosedState`:

| Parameter | Description | Default |
| --- | --- | --- |
| `title` (`message` on `ClosedState`) | One line of explanation | required |
| `subtitle` | Smaller text below | `""` |
| `action` | Content below the text, such as a button | `null` |
| `onRefresh` / `refreshing` | `ClosedState` only: refresh, and whether it is running | `null` / `false` |

`message` on `LoadingState` comes from `LocalUiWords`. Pass `null` for no text. All four take `modifier` and `compact`, and all except `LoadingState` accept another `icon`.
