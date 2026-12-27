---
title: Swipe to act
group: lists
order: 5
---

# SwipeActionRow

One action per side. Drag past 35% of the row width and release to run it; release earlier and the row springs back. Passing the line gives a haptic tick and turns the background solid, so you can tell what will happen before letting go.

<Demo id="swipe-action-row" :height="440" finger />

## Usage

```kotlin
SwipeActionRow(
    swipeLeft = SwipeSpec("Archive", SoftIcons.Archive.outline, green) { archive(mail) },
    swipeRight = SwipeSpec("Mark read", SoftIcons.DoneAll.outline, blue, removesRow = false) { markRead(mail) },
) { MailRow(mail) }
```

`swipeLeft` runs when the finger moves left, `swipeRight` when it moves right. A side set to `null` does not move. Give each row in the list a stable `key`.

## Whether the row stays

`removesRow` is true by default: the row slides out, then `run` is called. Remove the entry from your data there, or an empty gap is left behind. For actions that keep the row, such as marking as read, pass `false` and it springs back.

Because one swipe is enough to delete something, pair destructive actions with an undo [banner](/en/components/banner).

## SwipeActionRow or SwipeRow

Use this for one frequent action per side that is easy to correct. With more actions, or ones that should be read first, use [SwipeRow](/en/components/swipe-row).

## Mouse

Hovering shows the same actions as buttons on the right, and the row does not follow a mouse drag. If the row already has buttons at its end, set `hoverActions = false` to keep them uncovered.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `swipeLeft` / `swipeRight` | Actions for each direction, or `null` | required |
| `hoverActions` | Show buttons on mouse hover | `true` |

`SwipeSpec`:

| Parameter | Description | Default |
| --- | --- | --- |
| `label` / `icon` / `color` | Text, icon and background | required |
| `removesRow` | The row goes away after running | `true` |
| `run` | What it does | required |
