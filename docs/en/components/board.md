---
title: Card board
group: board
order: 1
---

# BoardScaffold

A full page of cards people can rearrange. Cards sit in groups. Hold one to move it, or switch to edit mode to resize, add, remove and rename. Each card changes its own layout to suit its size. Use it for home screens, dashboards and launch pages.

<Demo id="board" :height="640" />

## Usage

Layout and content are separate. `BoardLayout` records where each card is and how big it is. `CardFace` holds what the card says. A shared key joins the two.

```kotlin
val default = BoardLayout(
    listOf(
        BoardGroup("today", "Today", tiles = listOf(
            BoardTile("today/weather", "weather", x = 0f, y = 0f, w = 2f, h = 2f),
            BoardTile("today/bill", "bill", x = 2f, y = 0f, w = 2f, h = 1f),
        )),
    ),
)
val faces = mapOf(
    "weather" to CardFace(
        "weather", SoftIcons.Sun.duo, "Weather",
        colors = CardColors.of(Color(0xFFE8912D)), onClick = { openWeather() }, art = SoftIcons.Sun,
        stat = "23°", statDetail = "Sunny", lines = listOf(CardLine("Tomorrow", detail = "19° / 26°")),
    ),
    "bill" to CardFace(
        "bill", SoftIcons.Wallet.duo, "Spending",
        colors = CardColors.of(Color(0xFF1F9D6B)), onClick = { openBill() }, stat = "$182", art = SoftIcons.Wallet,
    ),
)

var layout by remember { mutableStateOf(default) }
val board = rememberBoard(layout, onSave = { layout = it })

BoardScaffold(board, faces, remember { BoardLook() })
```

Every group has four columns. Positions and sizes are in cells, and a card spans 1 to 4 cells each way. `BoardTile.id` identifies one tile and must be unique on the page. `faceKey` picks the card to draw, so the same card can appear in several groups. Tiles with an unknown `faceKey` are not drawn.

When the content area is at least 760dp wide, groups split into two columns.

## Gestures

| Action | Result |
| --- | --- |
| Hold a card, or drag it with a mouse | Picks it up. Letting go saves, without entering edit mode |
| Pinch in, hold an empty area, or right-click a card | Enters edit mode |
| Drag the bottom right corner in edit mode | Resizes the card |
| Hold and drag a group header in edit mode | Reorders groups |
| Pinch out, go back, or call `saveAndQuitEdit()` | Saves and leaves edit mode |

You can also call `board.startEditing()` from a button. It is worth having one, because mouse and keyboard users are unlikely to find the pinch.

Changes made in edit mode stay in a draft and reach `onSave` when the user leaves. If nothing changed, `onSave` is not called.

## Light under the finger

The light is built in:

- On tap and press, only the pressed card darkens.
- On long press, that card lights up from the finger and is brightest along its edge. Neighbours catch a thin line of light on the side facing it. The light stays with the card while you drag it.
- Light is drawn inside cards only. The background, the page head and the gaps between cards stay as they are.

On phones with an HDR screen the lifted card can be brighter than white; see [Card light](/en/components/card-light#hdr).

## Saving the layout

`onSave` hands you the new `BoardLayout`. Store it and pass it back in. `BoardCodec` turns it into a string that reads the same on every platform. It returns `null` for text it cannot read, so fall back to your default.

```kotlin
val layout = BoardCodec.decode(saved) ?: default
val board = rememberBoard(layout, onSave = { saved = BoardCodec.encode(it) })
```

If some cards exist only on certain platforms or accounts, pass the available keys as `shown`. The rest are neither drawn nor given space, and saving keeps them intact.

## Adding and removing

In edit mode each group header has a plus button and a delete button. Deleting a group asks for confirmation first. Tapping plus sets `board.editing.addTo` to that group. You supply the menu:

```kotlin
BoardScaffold(
    board, faces, look,
    addMenu = { group ->
        AppDropdownMenu(board.editing.addTo?.id == group.id, { board.editing.addTo = null }) {
            for (face in faces.values) option(face.title) {
                board.update { it.addTile(group.id, face.key, it.nextTileId(group.id, face.key)) }
            }
        }
    },
    onLastTile = { banner.show("Keep at least one of each card") },
)
```

The last tile of a card cannot be removed. `onLastTile` runs instead so you can explain why.

## Top bar and material

Put `BoardTopBar` in the `bar` slot. Its background appears as the page scrolls, and in edit mode it switches to a title with settings and save buttons. The bar stays put when another page opens, so do not wrap it in `RecedingContent`; the greeting shown at the top recedes with the body by itself. Set `topInset` to the bottom edge of the bar, or cards scrolled under it will still receive presses.

If the page background is a picture, use `rememberBoardLook` instead of `BoardLook()` and the cards become glass that samples it. To put a picture at the top of the page, see [Page header](/en/components/page-head).

## Parameters

`rememberBoard`

| Parameter | Description | Default |
| --- | --- | --- |
| `layout` | The stored layout | required |
| `onSave` | Runs when the layout changes | required |
| `shown` | The `faceKey`s that can be shown, or `null` for all | `null` |
| `scroll` | Scroll state for the page | `rememberScrollState()` |
| `grid` | Snap to whole cells. Turn off to allow fractional sizes | `true` |
| `fit` | Fill gaps on screen without changing the stored layout. Only for a default layout | `false` |
| `visible` | Which groups to show | all |

`BoardScaffold`

| Parameter | Description | Default |
| --- | --- | --- |
| `board` / `faces` / `look` | State, card content, material | required |
| `topInset` | How far down the top bar reaches | `0.dp` |
| `sideInsets` | Room left for a side bar | `0.dp` |
| `enabled` | Set to `false` while a full-page layer covers the board | `true` |
| `page` | Source sampled by glass bars | `null` |
| `pull` | Wraps the scrolling content, for pull to refresh | no wrapper |
| `background` | Drawn behind everything | empty |
| `head` / `headContent` | Header picture, and the first section of the content | `null` / empty |
| `tail` / `bar` | End of the page, and the bar drawn on top | empty |
| `overlay` | A layer over cards of two by two cells or more | empty |
| `addMenu` / `onLastTile` | See above | empty |

`CardFace`

| Parameter | Description | Default |
| --- | --- | --- |
| `key` / `icon` / `title` | Identifier, icon, name | required |
| `subtitle` | Description used when there is no `stat` | `""` |
| `colors` | The card's colors. `CardColors.of(color)` derives light and dark from one color | required |
| `onClick` | Opens the card | required |
| `stat` / `statDetail` | Current status and a short note. A status of up to eight characters is set as a large figure | `null` |
| `lines` / `onLink` | Details listed on larger cards. Lines with a `link` can be tapped | empty / `null` |
| `statVeil` / `detailVeil` | Set these when the status or note holds a balance or similar content. It is covered according to the [privacy veil](./privacy-veil) switch. Use `CardLine.veil` for lines. Tapping covered text reveals the whole card and does not open it | `null` |
| `tone` | `NORMAL`, `ACCENT`, `ALERT` or `MUTED` | `NORMAL` |
| `art` | The `SoftIcon` behind `icon`, such as `SoftIcons.Sun`. With it, the front layer of the stacked corner icon is solid. Without it, both layers use `icon` | `null` |
| `sentence` | The status is a sentence and should never be set as a figure | `false` |
