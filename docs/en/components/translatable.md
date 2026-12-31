---
title: Translatable content
group: controls
order: 33
---

# Translatable content <span class="api">TranslatableText and TranslatableBlock</span>

Let readers translate messages and notices on demand. Use `TranslatableText` for plain text and `TranslatableBlock` for headings, links or longer layouts.

<Demo id="translatable" :height="360" />

## Usage

This example supplies a translation from a local dictionary. Switching back to the original and then to the translation does not call `onTranslate` again.

```kotlin
var state by remember { mutableStateOf<TranslationState<String>>(TranslationState.Idle) }
TranslatableText(
    text = "在南门见。",
    state = state,
    onTranslate = { state = TranslationState.Translated("Meet at the south entrance.", source = "Offline dictionary") },
)
```

## Loading and retrying

The app handles requests and caching. Set `TranslationState.Translating` as soon as a request starts. The original stays visible while a progress message replaces the action. Pass `Translated(value, source)` on success or `Error(message)` on failure. Retry calls `onTranslate` again. Omit the error message to use the built-in wording.

Track each result by item ID, revision and target language. When the item changes, supply its own state and ignore late responses for the previous item. Give each list entry a stable `key`.

## Custom layouts

The translated value can contain structured data. This notice already has a translation and keeps the title and body separate in both languages.

```kotlin
TranslatableBlock(
    state = TranslationState.Translated("Platform change" to "Please go to platform 6."),
    onTranslate = {},
    original = {
        Text("站台变更", style = DzhzTheme.type.title)
        Text("请前往 6 号站台。")
    },
) { (title, body) ->
    Text(title, style = DzhzTheme.type.title)
    Text(body)
}
```

Only the visible version participates in layout and screen reader navigation. Reduced motion makes size changes immediate and keeps the progress message still. Customize labels with `translation` and `retry` in `LocalUiWords`. For a standalone action, use a [text link](/en/components/text-link).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `text` | Original text | Required for plain text |
| `state` | Current `TranslationState<T>`. Plain text uses `String`. | Required |
| `onTranslate` | Request a translation or retry | Required |
| `modifier` | Modifier for the entire block | `Modifier` |
| `style` | Plain text style for both versions | `DzhzTheme.type.body` |
| `original` | Original content | Required for blocks |
| `translated` | Renders the translated value of type `T` | Required for blocks |
