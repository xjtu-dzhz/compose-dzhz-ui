---
title: Page header
group: board
order: 2
---

# HeadPicture

A picture at the top of a page. It fades into the page background and scrolls away with the content. A large glass card sits on it, samples its colors, and carries whatever matters most right now.

<Demo id="page-head" :height="640" />

## Usage

With a [card board](/en/components/board), pass `head` to `BoardScaffold` and put the content in `headContent`:

```kotlin
val scroll = rememberScrollState()
val board = rememberBoard(layout, onSave = { layout = it }, scroll = scroll)
val head = rememberHead(scroll, HeadImage.Solid(Color(0xFF2F6BFF)))

BoardScaffold(
    board, faces, look,
    head = head,
    headContent = { width ->
        HeadContent(head, width, Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(80.dp))
            Text("Good morning", color = head.ink)
            HeadCard(head) {
                HeadLead(head, "Ferry to the lighthouse", onClick = { openTrip() }, time = "9:40", eta = "in 25 min")
                HeadLine(head, "Showers later, take an umbrella", urgent = true)
            }
        }
    },
)
```

`rememberHead` and `rememberBoard` must share one scroll state. The picture extends as far as `HeadContent` is tall, so it needs no height of its own.

On other pages, stack the layers yourself: the background, then `HeadPicture(head)`, then the scrolling content with `HeadContent` first.

## Pictures

| Value | Look |
| --- | --- |
| `HeadImage.None` | No picture. The page background reaches the top |
| `HeadImage.Solid(color)` | One color |
| `HeadImage.Photo(data, blur, brightness)` | A photo, with `data` in Base64 |
| `HeadImage.Drawn(id, moving) { … }` | Your own drawing; pass `moving = true` when it keeps animating |
| `HeadImage.Skin(hero)` | A gradient, small pattern and subject drawn from a `SkinHero`. The subject stands on the top edge of the card |

Use `head.ink` for text on the picture and `head.muted` for secondary text. Both follow the picture's brightness. If a `SkinHero` is dark, set `lightText = true`: text turns white and a dark scrim is added behind it. See [Skins](/en/guide/skin) for how to write a `SkinHero`.

## Stretching on pull

The picture stretches with a pull. In a `BoardScaffold`, pass the pull container as `pull`. In your own layout, attach `rootModifier` outside the pull container and `pulledModifier` inside it.

```kotlin
BoardScaffold(
    board, faces, look,
    pull = { content -> DropRefresh(refreshing, { refresh() }, color = head.ink, content = content) },
    head = head,
)
```

## Rows in the card

`HeadLead` is the main row, with a large time on the left and a title and note on the right. `HeadLine` is a smaller item: `urgent` draws a warm bar at its left, and `more` shows how many items are left at its right. If neither fits, lay out your own content inside `HeadCard`.

## Parameters

`rememberHead`

| Parameter | Description | Default |
| --- | --- | --- |
| `scroll` | Scroll state for the page | required |
| `image` | The picture | required |
| `refraction` | Whether the card refracts still pictures | `true` |
| `page` | With no picture, the card samples this look's background | `null` |

`HeadLead`

| Parameter | Description | Default |
| --- | --- | --- |
| `title` / `onClick` | Title, and what a tap does | required |
| `time` / `timeNote` | Large time on the left and a small note below it | `null` |
| `detail` / `detailIcon` | Note, and the icon before it | `null` |
| `eta` | An emphasized phrase after the note | `null` |
| `arrow` | Arrow at the end | shown without `time` |

`HeadLine`

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | The text | required |
| `note` | A second line, which makes the row taller | `null` |
| `urgent` | Draws a warm bar at the left | `false` |
| `more` / `onMore` | Count of remaining items, and what tapping it does | `0` / empty |
| `moreText` | Replaces the remaining-count text, e.g. "2 overdue"; shown only when `more` is above 0 | `null` |
| `onClick` | Runs when the row is tapped | `null` |
