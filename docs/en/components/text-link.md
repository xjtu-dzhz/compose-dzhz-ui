---
title: Text link
group: controls
order: 17
---

# TextLink

A secondary action without a background, such as "See all" beside a heading or "Show more" at the end of a list.

<Demo id="text-link" :height="320" />

## Usage

```kotlin
TextLink("See all", onClick = { openAll() }, chevron = true)
```

`chevron` adds a small arrow after the text, meaning that it leads to another page.

Inside a coloured notice, set `color` to the text colour of the notice instead of the accent.

## Touch area

The default padding fits in a heading row without making it taller. When the link stands on its own, such as for "Retry" or "Show more", use the larger one:

```kotlin
TextLink("Show more", { showMore() }, Modifier.fillMaxWidth(), contentPadding = TextLinkDefaults.TouchPadding)
```

The text is centered when a width is given. For the main action on a screen, use a [button](/en/components/button).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | The text | required |
| `onClick` | Runs on tap | required |
| `enabled` | Whether it responds; faded when it does not | `true` |
| `chevron` | Show a small arrow after the text | `false` |
| `color` | Text color | accent color of the theme |
| `contentPadding` | Padding around the text, all of it tappable | `TextLinkDefaults.InlinePadding` |
