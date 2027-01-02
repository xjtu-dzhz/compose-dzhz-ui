---
title: Banner
group: overlay
order: 7
---

# BannerHost

A short message after something has happened. Plain messages appear at the top and leave on their own. Messages that can be undone appear at the bottom with an Undo button.

<Demo id="banner" :height="560" />

## Usage

Place `BannerHost` on top of everything else and share one `BannerState` across the app.

```kotlin
val banner = remember { BannerState() }

Box {
    Page()
    BannerHost(banner)
}

banner.show("Photos synced", detail = "24 added", icon = SoftIcons.Done.outline)
```

It takes no touches while there is nothing to show. With a `GlassWindow` at the root, messages also appear above open sheets and dialogs.

## Failures

Use `fail` when something did not work. It has a red icon and stays longer.

```kotlin
banner.fail("Upload failed. Check your connection.")
```

## Undo

Do the work first, then call `undoable` and restore things in the callback.

```kotlin
remove(photo)
banner.undoable("Deleted") { restore(photo) }
```

Repeated actions with the same text merge into one message with a count, and Undo restores all of them, latest first. The line along the edge shows how much of the 5 seconds is left. There is no callback when it leaves without being undone.

## Countdown

Use `countdown` when the same action must be repeated within a time limit, such as pressing back twice to exit. It has no button and leaves when the line runs out, or at once when the window loses focus.

```kotlin
banner.countdown("Press again to exit", millis = 2000)
```

## Timing and dismissal

Plain messages stay for 2.2 to 5 seconds, longer for longer text. Failures stay half as long again. Holding a message pauses the timer. Flick the top one up or the bottom one down to dismiss it. A new message replaces the old one; there is no queue.

If you need an answer, use a [dialog](/en/components/round-dialog). For an explanation that should stay, use a [notice bar](/en/components/notice-bar).

## Parameters

`BannerHost`:

| Parameter | Description | Default |
| --- | --- | --- |
| `state` | Where messages come from | required |
| `bottomPadding` | Distance from the bottom edge of the screen to the lower message, including the system navigation bar | 20dp above the navigation bar |

`BannerState`:

| Method | Description |
| --- | --- |
| `show(text, detail, icon)` | A plain message. `detail` and `icon` are optional |
| `fail(text, detail)` | Something did not work |
| `undoable(done, action, onUndo)` | A message that can be undone. `done` says what happened, `action` is the button text, Undo by default |
| `countdown(text, millis)` | A timed message without a button |
