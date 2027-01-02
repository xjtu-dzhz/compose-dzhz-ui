---
title: Markdown
group: media
order: 4
---

# MarkdownText

Renders Markdown as body text, with formulas, tables, task lists and images. It suits notes, documentation and text that arrives as it is generated.

<Demo id="markdown" :height="640" />

## Usage

It lives in the separate `markdown` module, in the package `io.github.dzhz.ui.markdown`. The formula fonts are large, so apps that do not need them can leave the module out.

```kotlin
MarkdownText(note, color = DzhzTheme.colors.ink, onLink = { uriHandler.openUri(it) })
```

It does not scroll by itself, so put long text in a scrolling container. `onLink` does nothing by default. Provide it to open links.

## What it supports

- Six levels of headings, bold, italic, strikethrough, inline code and links.
- Ordered, unordered and task lists, nested with two spaces per level. Quotes, rules and tables. Beyond four columns, each column is at least 72dp wide and the table scrolls sideways when it does not fit.
- Code blocks in a monospaced font, colored by the language written after the fence, that scroll sideways when long. Use `CodeBlock` to draw one on its own.
- Formulas: `$…$` or `\(…\)` inline, and `$$…$$` or `\[…\]` on their own line.

A formula that cannot be parsed is shown as source. Pass `typesetMath = false` if you do not need formulas, which also keeps dollar amounts from being mistaken for them.

Links may use `http`, `https`, `mailto`, `tel` or a relative address. Anything else is marked as blocked and cannot be tapped. Bare `http` and `https` addresses are links too, without trailing punctuation.

## Images

For an `https` image on its own line, provide a target width in pixels and a suspending function that returns encoded bytes. The host checks URLs and redirects, limits response sizes and handles network access. Use a stable fetch function per account and data source.

```kotlin
val images = rememberMarkdownImageLoader(widthPx, fetchBytes)
MarkdownText(text, color, images = images, onLink = onLink)
```

The loader decodes off the UI thread. On HarmonyOS, eligible large JPEG files use Image Kit for downsampling. You can also implement `MarkdownImageLoader` to reuse your own image pipeline.

The built-in loader clears and pauses its bitmap cache when `LocalMemoryPressure` becomes `true`. The default is `false`, so the host must forward memory warnings. On HarmonyOS, create the loader inside `ProvideOhosWindow`. Call `setOhosLowMemory(true)` on the UI thread on a warning and `setOhosLowMemory(false)` when pressure subsides. On other platforms, wrap the loader in `CompositionLocalProvider(LocalMemoryPressure provides lowMemory)`. Once the value returns to `false`, newly loaded images are cached again.

An image that `cached` does not return is never downloaded automatically. Its description and site name are shown first, and `load` runs when the user taps them, so an image address in the text cannot send a request without the user knowing. Return `null` from `load` on failure. Tapping a displayed image passes its address to `onLink`.

Without `images`, an image becomes a line of text that can be tapped as a link. Images in the middle of a sentence are always shown as links.

## Text that is still arriving

Pass all the text received so far each time, and set `reveal = true` while it is being generated. New characters go from blurred to clear, and existing ones stay put.

```kotlin
MarkdownText(answer.text, color, reveal = answer.generating)
```

On HarmonyOS, documents of 4,096 or more UTF-16 code units use a background block parser. While appending, the last completed prefix can stay visible. Replacing the source discards unrelated results. Each document has bounded caches for formula measurements and syntax highlighting.

Formulas are typeset once the text has been still for 0.6 seconds. Until then their source is shown.

## Built-in text

Labels such as "Tap to load" come from `LocalMarkdownWords`, which is separate from the `LocalUiWords` used by other components. See [Text, dates and settings](/en/guide/words).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | The Markdown source | required |
| `color` | Text color | required |
| `modifier` | Modifier | `Modifier` |
| `onLink` | Runs when a link or image is tapped | does nothing |
| `images` | Where images come from | `MarkdownImageLoader.None` |
| `typesetMath` | Recognize formulas | `true` |
| `bodyStyle` | Body text style. With a size below the default, headings are bold but not larger | `body1` |
| `reveal` | Text is still being generated | `false` |
