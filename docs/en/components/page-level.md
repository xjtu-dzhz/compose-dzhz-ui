---
title: Page level
group: page
order: 9
---

# PageLevel

A second level that a page manages by itself, such as one group in a settings page. It slides in from the right and follows your finger during a back gesture, without adding anything to the page stack.

<Demo id="page-level" :height="560" finger />

## Usage

```kotlin
var open by remember { mutableStateOf(false) }
val level = rememberPageLevel(open)

Box(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxSize().underPageLevel(level)) { Groups(onOpen = { open = true }) }
    PageLevelContent(level, onBack = { open = false }) { GroupPage() }
}
```

`underPageLevel` moves the first level aside, fades it and blocks its touches. It accepts several `PageLevel`s at once.

When closing, the content stays until it has slid away. Do not clear its data at the moment `open` becomes false; keep track of which item was opened separately and leave it in place.

`onBack` may leave the level open, for example to ask whether to discard changes. If `open` stays true, the page slides back into place.

## When not to use it

Pages that make sense on their own, open from several places, or grow out of a card belong in a [page host](/en/components/page-host).

## Parameters

| Name | Description |
| --- | --- |
| `rememberPageLevel(open)` | Creates a level; `open` says whether it is showing |
| `PageLevel.cover` | How much is covered, 0 to 1. Changes every frame; read it while drawing |
| `PageLevelContent(level, onBack, content)` | The second level. Set `open` to false in `onBack` |
| `Modifier.underPageLevel(vararg levels)` | Goes on the level underneath |
