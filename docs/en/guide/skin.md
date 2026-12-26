---
title: Skins
order: 8
---

# Skins

An `AppSkin` is a complete look: colors, icons, header picture, background and a few small illustrations. It is data only, with no code. Apart from the light and dark colors, anything you leave out keeps the library's own look, so you can start with colors and add the rest over time.

If you only want another accent color, `DzhzTheme(seed = …)` is enough.

## Applying a skin

```kotlin
DzhzTheme(dark = dark, skin = Seaside) { App() }
```

With `skin = null` you get the library's own look. If you also pass `seed`, it replaces the skin's accent, and the other colors are derived again from it. Use [ThemeReveal](/en/components/theme-reveal) to animate the switch.

## Writing a skin

The minimum is one accent and one background for each of light and dark:

```kotlin
val Seaside = AppSkin(
    id = "seaside",
    name = "Seaside",
    light = SkinSeed(accent = Color(0xFF2E7FC1), background = Color(0xFFF3F8FC)),
    dark = SkinSeed(accent = Color(0xFF7FB8E6), background = Color(0xFF10181F)),
)
```

Text, secondary text, cards, outlines and button labels are all derived from these two colors, with enough contrast to read. An accent that is too light is darkened wherever it is used as text. The red for errors and deletion is not part of a skin.

## Drawing illustrations

Illustrations are `SkinArt` made of SVG path data, so they look the same everywhere. `box` is the canvas, like an SVG `viewBox`:

```kotlin
val Boat = SkinArt(
    Rect(0f, 0f, 80f, 80f),
    listOf(
        SkinShape("M42 10 L66 50 H42 Z", fill = Color(0xFFFFF4E0)),
        SkinShape("M40 8 V56", stroke = Color(0xFF6B4A3A), width = 2.4f),
        SkinShape("M8 56 H72 L61 74 H20 Z", fill = Color(0xFF8C4A3C)),
    ),
)
```

To reuse a group of shapes in another picture, move it with `placed(dx, dy, scale)`. For 24 by 24 line icons, use `skinIcon(name, line)`. The place that shows the icon decides its color.

## Used by the components

These take effect as soon as they are set:

| Part | Where it appears |
| --- | --- |
| `loader` / `loadingText` | Loading: a still picture with another rolling back and forth, and the line below |
| `empty` / `error` / `closed` | Nothing here, something went wrong, not open yet. `closed` falls back to `empty` |
| `progressTip` | Stands at the end of a progress bar |
| `switchThumb` | Pictures on the switch thumb, one for on and one for off |
| `perch` | On top of the selected tab in the bottom bar and of an active search field |
| `card` | Card outline width and chip corner radius |

## Connected by your app

These depend on your content, so the library cannot place them. Take them from `LocalAppSkin`:

| Part | How to use it |
| --- | --- |
| `hero` | `rememberHead(scroll, HeadImage.Skin(hero))`, see [Page header](/en/components/page-head) |
| `wallpaper` | Behind the whole page: `SkinWallpaperPicture(wallpaper, Modifier.fillMaxSize())` |
| `icons` | Look up icons by your own keys and fall back to your defaults |
| `tiles` | Icon colors for light and dark, picked by your own categories |
| `scenes` | A picture for each card, passed to the [card board](/en/components/board) as `CardFace(scene = …)` |

```kotlin
val skin = LocalAppSkin.current
val icon = skin?.icons?.get("bill") ?: Icons.Default.AccountBalanceWallet
```

`LocalSkinTone` holds the derived colors for anything you draw yourself. Both are `null` when no skin is set, so keep a default to fall back to.

## Header and background

A `SkinHero` is a gradient with a small repeating pattern and a subject that stands on the top edge of the header card. It can also be a single full picture. A `SkinWallpaper` fills the screen with text directly on top of it, so keep it faint. The dark versions default to the light ones. In most cases you will want a separate `skyDark`:

```kotlin
hero = SkinHero(
    sky = listOf(Color(0xFF2B3A67), Color(0xFFF2A65A)),
    skyDark = listOf(Color(0xFF141B33), Color(0xFF8A5A34)),
    subject = Boat,
    lightText = true,
),
wallpaper = SkinWallpaper(
    sky = listOf(Color(0xFFF3F8FC), Color(0xFFE3EFF8)),
    skyDark = listOf(Color(0xFF10181F), Color(0xFF15212B)),
),
```

## Card scenes

A `SkinScene` has a background color, a ground color and one figure. Draw the figure in a square with its feet on the bottom edge. The board works out where the picture goes and how the text makes room, at any card size and while resizing. `alert` is a figure to show when something is wrong, and `layers` adds scenery behind, such as hills or shelves.

```kotlin
scenes = mapOf(
    "trip" to SkinScene(back = Color(0xFFE4F1FA), ground = Color(0xFFB9D8EC), figure = Boat),
)
```

## Checking your work

- Look at both light and dark. Illustrations are dimmed slightly in dark mode.
- Look at the smallest cards. Too much detail turns to mush, and `minSide` on a `SkinLayer` leaves that layer out of small cards.
- Look at empty pages, loading, errors and switches. They are the easiest to miss.
