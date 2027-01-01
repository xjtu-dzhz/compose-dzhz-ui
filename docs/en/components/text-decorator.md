---
title: Text decoration
group: controls
order: 32
---

# TextDecorator

Apply a display rule to a group of `Text` elements. In this itinerary, a dotted underline and a question mark identify tentative stops. The rest of the sentence keeps its original styling.

<Demo id="text-decorator" :height="360" />

## Usage

Provide `LocalTextDecorator` around the text to format. This example replaces a leading asterisk and space with bold styling.

```kotlin
val decorator = remember {
    object : TextDecorator {
        override fun decorate(text: String): DecoratedText? {
            if (!text.startsWith("* ")) return null
            return DecoratedText(buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.drop(2)) }
            })
        }
    }
}
CompositionLocalProvider(LocalTextDecorator provides decorator) {
    Text("* Lakeside Gardens")
}
```

Import `TextDecorator`, `LocalTextDecorator`, and `DecoratedText` from `io.github.dzhz.ui.controls`. With no decorator, or when it returns `null`, the text renders as supplied. Compose caches the result by decorator and input text.

## Mark a phrase within a sentence

The demo’s [DraftTerms](https://github.com/xjtu-dzhz/compose-dzhz-ui/blob/main/demo/src/commonMain/kotlin/io/github/dzhz/ui/demo/DraftTerms.kt) marks both stops in `Visit [?Lakeside Gardens?] and [?Old Town Market?] on Saturday.` Drag the slider to change the line breaks or limit the sentence to one line to see truncation.

- Append slices of the original `AnnotatedString` to retain styles and links. Record the offsets of each stop in the new text.
- Reserve space for each badge with `inlineContent`. The decorative icon has no spoken label, and the markers are removed from the accessible text. A separate sentence explains which stops are tentative.
- In `drawOverlay`, intersect each range with the visible part of each line. Clip the dotted underline to the selection path from `getPathForRange` so adjacent words in bidirectional text stay clear.

## Scope

Plain text calls `decorate(String)`. Rich text calls `decorate(AnnotatedString)`, which returns `null` by default. Implement both to handle both input types. Segmented tabs, menus, page titles, and search placeholders are decorated too, and are sized to the decorated text. If an inline content ID appears in both maps, the caller’s entry wins.

`drawOverlay` receives the measured layout and text color. A `ColorProducer` supplies the color at draw time. The decorator leaves taps and the caller’s `onTextLayout` callback intact. For a standalone text action, use a [text link](/en/components/text-link).

## Parameters

| Name | Purpose | Default |
| --- | --- | --- |
| `LocalTextDecorator` | Decorator for the current scope | `null` |
| `DecoratedText.text` | Rich text to lay out | required |
| `DecoratedText.inlineContent` | Inline elements such as badges | `emptyMap()` |
| `DecoratedText.drawOverlay` | Drawing callback after the text renders | `null` |
