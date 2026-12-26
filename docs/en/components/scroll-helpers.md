---
title: Scroll helpers
group: lists
order: 10
---

# Scroll helpers

Four helpers for one kind of problem: when content changes, the part being read should not move.

<Demo id="scroll-helpers" :height="600" finger />

| Situation | Use |
| --- | --- |
| New entries at the top of a `LazyColumn` | `KeepTopOnInsert` |
| Content above changes height in a `verticalScroll` page | `KeptPlace` |
| Leaving a list and coming back | `rememberRetainedLazyListState` |
| Duplicate identifiers in the data | `stableLazyListKeys` |

## New entries at the top

Lazy lists hold on to the first visible item by `key`. That is right once you have scrolled down, but at the very top it hides new entries above the edge. `KeepTopOnInsert` keeps a list at the top when it was already there and changes nothing otherwise.

```kotlin
val state = rememberLazyListState()
KeepTopOnInsert(state, topKey = entries.firstOrNull()?.id)

LazyColumn(state = state) {
    items(entries, key = { it.id }) { EntryRow(it) }
}
```

`topKey` identifies the first entries, and the check runs only when it changes. Grid and staggered grid states work too.

## Content above changes height

A plain scrolling page has no such protection. `KeptPlace` pins one block: whatever happens above it, animated or not, it stays where it is.

```kotlin
val scroll = rememberScrollState()
val place = rememberKeptPlace(scroll)
SideEffect { place.arrange(listOf(sections.map { it.id })) }

Column(Modifier.verticalScroll(scroll).then(place.content)) {
    for (section in sections) key(section.id) {
        Box(place.block(section.id)) { Section(section) }
    }
}
```

- Put `place.content` right after `verticalScroll`, and `place.block(id)` on every block.
- `arrange` lists the blocks in each column from top to bottom. A single column is a single list.
- Call `place.hold(id)` before the content changes. When the user edits the content directly, call `place.release()` first so that later changes grow downward as usual.

## Leaving and coming back

The position survives the page being destroyed and rebuilt. It lasts only while the app is running; after a restart the list begins at the top.

```kotlin
val state = rememberRetainedLazyListState("journal/$albumId")
```

Use a different `key` for different content. When the whole data set is replaced, `ScrollMemory.clear("journal/")` drops every position with that prefix. For staggered grids, use `rememberRetainedLazyStaggeredGridState`.

## Duplicate identifiers

Duplicate keys crash a lazy list. `stableLazyListKeys` numbers repeated entries in order and keeps all of them.

```kotlin
val keys = remember(entries) { entries.stableLazyListKeys { it.id } }

items(entries.size, key = { keys[it] }) { EntryRow(entries[it]) }
```

## Parameters

| Function | Parameters | Description |
| --- | --- | --- |
| `KeepTopOnInsert` | `state`, `topKey` | The list state, and what identifies the first entry |
| `rememberKeptPlace` | `scroll` | The page's `ScrollState` |
| `KeptPlace.block` | `id`, `inset` | Identifies the block. `inset` is blank space at its top in pixels, `0` by default |
| `rememberRetainedLazyListState` | `key` | A name for this list |
| `stableLazyListKeys` | `keyOf` | How to read an entry's identifier |
