---
title: Theme
order: 2
---

# Theme

Colors, fonts and haptics are passed down from `DzhzTheme`. Wrap the app in it once, at the very outside.

Most names below are in `io.github.dzhz.ui.theme`. `LayerColors`, `OnSheet` and `ContinuousRoundedShape` are in `io.github.dzhz.ui.surface`, `SectionDivider` and `SettingsCard` in `io.github.dzhz.ui.lists`, and `LocalUiWords` and `UiWords` in `io.github.dzhz.ui`.

## DzhzTheme

```kotlin
DzhzTheme(dark = isSystemInDarkTheme(), seed = Color(0xFF3E7BD6)) {
    GlassWindow(glass = glassEffectsSupported) { App() }
}
```

| Parameter | Description | Default |
| --- | --- | --- |
| `dark` | Dark theme | follows the system |
| `dynamicColor` | Take colors from the system wallpaper | `false` |
| `seed` | Accent color chosen by the user | `null` |
| `wallpaperSeed` | Color taken from the app's own wallpaper, with [`dominantColor`](/en/components/dominant-color); ignored when `seed` is set | `null` |
| `skin` | A complete skin; with `seed`, only its accent color is replaced | `null` |
| `applySystemBars` | Match the status and navigation bar icons to light or dark | `true` |
| `inputProfile` | Behavior for touch, or for mouse and keyboard | by platform |

With `seed`, the accent is exactly that color, not a lighter or darker version of it. Text on top of it is black or white, whichever has enough contrast.

To change the theme at runtime, make the change inside `ThemeReveal.change`. The new look spreads from where the finger touched:

```kotlin
ThemeReveal.change { dark = !dark }
```

## Where colors come from

Do not hard-code colors. Pick them by purpose and they follow light and dark. These are all the colors there are, written as `DzhzTheme.colors.ink`.

| Name | Purpose |
| --- | --- |
| `ink` | Body text and icons |
| `muted` | Descriptions, times, units |
| `faint` | Text that is disabled |
| `accent`, `onAccent` | The accent color, and text on it |
| `danger`, `onDanger` | Deleting and errors, and text on red |
| `page` | Page background |
| `card` | Cards on a page or sheet |
| `sheet` | Background of sheets and dialogs |
| `fill`, `fillStrong` | Gray of secondary buttons and fields, and one level darker |
| `outline` | Borders and dividers |
| `scrim` | The dimming behind dialogs |

For success, warning, danger and info, use `SemanticColors.current.success` and so on, each with `foreground` and `container`.

`Text` and `Icon` use `LocalContentColor` when no color is given, which is `ink` by default. To swap the whole set for one area, use `ProvideColors`. A player that is always dark, for example, writes `ProvideColors(DzhzColors.Dark) { … }`.

In the dark theme, cards on a sheet have to be one level lighter than cards on a page. The sheets and dialogs of the library take care of this. If you draw your own, wrap the content in `OnSheet { … }`.

To check for the dark theme, read `LocalIsDarkTheme.current` rather than `isSystemInDarkTheme()`, because the app may have its own setting.

## Accents

`Accents` has nine colors for telling categories and icons apart: `Blue`, `Teal`, `Green`, `Purple`, `Rose`, `Amber`, `Slate`, `Cyan` and `Violet`. Each has a light and a dark version that stays readable as text or an icon.

```kotlin
Icon(SoftIcons.Meal.outline, contentDescription = null, tint = Accents.Amber.color)
```

`color` follows the current theme and works only in a `@Composable`. Elsewhere, use `on(dark)`. `Accents.all` lists all nine.

For states such as success or failure, use `SemanticColors` instead.

## Text sizes

`TextSizes` has six levels. Do not use sizes in between.

| Name | Size | Used for |
| --- | --- | --- |
| `Note` | 12sp | Secondary notes, times, counts |
| `Small` | 14sp | Small text in the body |
| `Body` | 16sp | Body, main text in lists, buttons |
| `Title` | 20sp | Section titles |
| `Large` | 28sp | Page titles |
| `Display` | 40sp | The largest number on a screen |

For text styles, use `DzhzTheme.type.body`, with the same six names. For bold text of the same size, write `DzhzTheme.type.small.strong`.

When you write a `TextStyle(…)` from scratch, add `fontFamily = AppFontFamily`. Without it, Chinese text on desktop falls back to a different font.

## Corners

`Corners` has five levels. Choose by the size of the element.

| Name | Size | Used for |
| --- | --- | --- |
| `Block` | 12dp | Blocks inside a card, small pictures |
| `Menu` | 18dp | Menus, text fields, selectable cells |
| `Card` | 26dp | Cards |
| `Dialog` | 36dp | Dialogs |
| `Sheet` | 38dp | The top edge of bottom sheets |

Use them with `ContinuousRoundedShape(Corners.Card)`. For fully rounded ends, use `ContinuousCapsule`.

When one block sits inside another, get the inner radius from `Corners.inside(outer, gap)`, where `gap` is the distance between the two edges. This keeps the arcs parallel.

## Dividers

`SectionDivider` is a line between two rows, one physical pixel thick.

- Draw it only between rows, never below a heading or after the last row.
- It starts where the text starts and does not run under leading icons. On the right it lines up with the padding of the card.
- Lists whose items take two or three lines are separated by space, not lines.

```kotlin
rows.forEachIndexed { i, row ->
    if (i > 0) SectionDivider()
    RowContent(row)
}
```

By default it leaves room for an icon on the left (56dp) and 16dp on the right. For rows without an icon, write `SectionDivider(startInset = 16.dp)`. Between a left and a right block, use `VerticalSectionDivider`.

`SettingsCard` draws the lines between its rows by itself, so do not add your own. For the parameters of the line, see [Section divider](/en/components/section-divider).

## Built-in text

Text such as "OK", "Cancel" and "Loading", including what only screen readers say, comes from `LocalUiWords`. It is Chinese by default. To switch to English:

```kotlin
CompositionLocalProvider(LocalUiWords provides UiWords.English) {
    App()
}
```

To change only a few entries, use `copy`:

```kotlin
LocalUiWords provides UiWords.English.copy(ok = "Got it", otherOption = "None of these")
```

To add another language or change how dates are written, see [Text, dates and settings](/en/guide/words).

If the language follows a setting in your app, provide it inside `DzhzTheme` and outside `GlassWindow`, so that dialogs and menus change with it.
