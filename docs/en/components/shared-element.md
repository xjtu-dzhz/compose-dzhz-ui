---
title: Shared element
group: motion
order: 5
---

# SharedAnimatedContent

A card in a list grows into a full page. Its cover and title travel to their new places, and everything shrinks back on return. Use it between a list and its details within one screen.

<Demo id="shared-element" :height="620" finger />

## Usage

Switch content with `SharedAnimatedContent` and give matching parts the same `key`:

```kotlin
var open by remember { mutableStateOf<Trip?>(null) }

SharedAnimatedContent(open, Modifier.fillMaxSize(), onBack = if (open == null) null else ({ open = null })) { trip ->
    if (trip == null) Column {
        for (each in trips) Box(
            Modifier.fillMaxWidth().sharedContainer(each.id, shape, Alignment.TopCenter)
                .clip(shape).background(LayerColors.card).clickable { open = each },
        ) { Text(each.title, Modifier.sharedText("${each.id}/title")) }
    } else Column(Modifier.fillMaxSize().sharedPage(trip.id, 26.dp).background(DzhzTheme.colors.page)) {
        Text(trip.title, Modifier.sharedText("${trip.id}/title"), fontSize = 28.sp)
    }
}
```

The card takes `sharedContainer` and the root of the page takes `sharedPage`, with the same key. Place these modifiers before `clip` and `background`.

Remember the list's scroll state outside `SharedAnimatedContent` so the list is where the user left it.

## Which modifier

| Modifier | Use it for |
| --- | --- |
| `sharedContainer` | A frame that changes size while its content cross-fades: cards, color blocks, covers |
| `sharedPage` | The root of the page the card grows into |
| `sharedText` | Titles. They scale and never rewrap on the way |
| `sharedElementOf` | Things identical on both sides except for place and size, such as avatars and icons |
| `sharedReveal` | A two-line summary opening into full text. The text keeps its size and only the visible height changes |
| `sharedBottomBar` | A fixed bar on the detail page. Nothing covers it during the transition |

Outside `SharedAnimatedContent` these modifiers do nothing, so a component that carries them can be reused elsewhere.

## Going back

Pass the back action as `onBack` when there is somewhere to go back to, and `null` otherwise. During a back gesture the page shrinks a little with the finger, and it returns only on release.

This works only within one `SharedAnimatedContent`, not across navigation destinations.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `targetState` | What to show | required |
| `transitionSpec` | How everything else changes | `sharedFade()` |
| `contentAlignment` | How the two versions line up | `Alignment.TopStart` |
| `contentKey` | States with equal keys do not animate | the state itself |
| `onBack` | Handles going back, or `null` to leave it alone | `null` |
