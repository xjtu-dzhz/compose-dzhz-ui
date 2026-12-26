---
title: Search field
group: fields
order: 3
---

# SearchField

A capsule search field for use inside a page. It lifts slightly when focused. Place it above a list and filter as the user types.

<Demo id="search-field" :height="400" />

## Usage

```kotlin
var query by remember { mutableStateOf("") }

SearchField(query, { query = it }, label = "Search trips")
```

It fills the width and is 48dp tall. A clear button appears once there is text, and clearing keeps the focus.

## The keyboard's search key

`onSearch` runs when the user presses Search on the keyboard, after the keyboard closes. Pages that filter while typing can leave it out. Use it when searching sends a request.

```kotlin
SearchField(query, { query = it }, onSearch = { search(it) })
```

## Related

- If the top bar only has room for a round button, use [SearchMorph](/en/components/search-morph).

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `query` / `onQueryChange` | The text and its callback | required |
| `modifier` | Modifier | `Modifier` |
| `label` | Placeholder, also read by screen readers | from `LocalUiWords` |
| `onSearch` | Runs on the keyboard's search key | does nothing |
