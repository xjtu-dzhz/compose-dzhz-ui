---
title: Search morph
group: fields
order: 4
---

# SearchMorph

A round search button in the top bar that stretches into a full search field, with a Cancel button on the right. It shrinks back the same way. Use it when search should always be within reach but is not the main content of the page.

<Demo id="search-morph" :height="240" />

## Usage

There are three parts. `rememberSearchMorph` keeps the state, `SearchMorphButton` goes where the button should be, and `SearchMorphField` covers the same bar.

```kotlin
var open by remember { mutableStateOf(false) }
var query by remember { mutableStateOf("") }
val morph = rememberSearchMorph(open)

Box(Modifier.fillMaxWidth().height(64.dp)) {
    Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Photos", Modifier.weight(1f).yieldTo(morph))
        SearchMorphButton(morph, { open = true })
    }
    SearchMorphField(morph, open, query, { query = it }, onClose = { open = false; query = "" })
}
```

`SearchMorphField` must be inside a `Box` and takes the size of that box. The open field keeps 16dp on each side.

## Making room

Other items in the bar should move aside as the field opens:

- Add `Modifier.yieldTo(morph)` to text. It blurs and fades.
- Wrap glass buttons in `YieldTo(morph) { … }`. They shrink and fade.

## The back button

`onClose` runs only when the user taps Cancel. To let the back button close the search first, handle it yourself:

```kotlin
BackHandler(open) { open = false }
```

For a field that stays on the page, use [SearchField](/en/components/search-field).

## Parameters

`SearchMorphField`:

| Parameter | Description | Default |
| --- | --- | --- |
| `morph` | The result of `rememberSearchMorph` | required |
| `expanded` | Whether it is open. Use the same value you gave `rememberSearchMorph` | required |
| `query` / `onQueryChange` | The text and its callback | required |
| `onClose` | Runs when Cancel is tapped | required |
| `label` / `closeText` | The placeholder and the button label | from `LocalUiWords` |
| `onSearch` | Runs on the keyboard's search key | does nothing |

`morph.progress` goes from 0 to 1 as the field opens. It changes every frame, so read it in the draw phase.
