---
title: Welcome veil
group: overlay
order: 8
---

# WelcomeVeil

A full-screen moment for the first launch after a major update. Light spreads from the center, the app name, version and a few lines appear, and everything folds into a card on the page.

<Demo id="welcome-veil" :height="620" />

## Usage

```kotlin
var card by remember { mutableStateOf<Rect?>(null) }

NewsCard(Modifier.onGloballyPositioned { card = it.boundsInWindow() })

WelcomeVeil(
    show = firstOpen,
    title = "Journal",
    version = "3.0",
    lines = listOf("Photos and words on one page", "See every place you have been"),
    onEntered = { firstOpen = false },
    into = { card },
)
```

Your app decides whether this is the first launch and records it in `onEntered`. Keep it for major versions.

Use it inside `GlassWindow` or `OverlayHost`.

## Entering the page

Tapping anywhere or pressing system back enters right away, without waiting for the animation. Left alone, it enters after about 5 seconds.

`into` returns the position of the card in the window, and the light folds into it. If it returns `null` or the card is off screen, the veil fades in place.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `show` | Whether it is shown | required |
| `title` | Name of the app | required |
| `version` | Version, shown in large type | required |
| `lines` | A few lines below the version | required |
| `onEntered` | The page has been entered. Set `show` to `false` | required |
| `into` | The card to fold into, in window coordinates | returns `null` |
| `intoCorner` | Corner radius of that card | `24.dp` |
