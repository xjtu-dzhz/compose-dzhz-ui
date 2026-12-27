---
title: Glass top bar
group: glass
order: 2
---

# Glass top bar

Clear while the page is at the top, frosting over as content scrolls beneath it. The round buttons are glass as well: they give a little when pressed and move with your finger.

<Demo id="glass-top-bar" :height="600" finger />

## Usage

[PageScaffold](/en/components/page-scaffold) already includes the glass bar with its sampling and padding in place, so there is nothing to assemble. Put buttons in `actions`:

```kotlin
PageScaffold("Scenery", scrollBehavior = bar, actions = {
    GlassToolbarActionButton({ like() }) { Icon(SoftIcons.Heart.solid, "Like") }
    GlassToolbarTextButton("Save", { save() })
}) { padding -> … }
```

`GlassToolbarActionButton` is a 40dp circle with a 48dp touch area. `GlassToolbarTextButton` is a capsule for text actions such as Save or Post.

## Button with a menu

The menu of a [`GlassIconMenu`](/en/components/icon-menu) grows out of its button and shrinks back into it:

```kotlin
GlassIconMenu(open, { open = it }, icon = { Icon(SoftIcons.MoreVertical.outline, "More") }) {
    option("By date", selected = byDate) { byDate = true }
    divider()
    option("Delete", danger = true) { delete() }
}
```

Choosing an option closes the menu. The builder is not a composable function, so read translated strings before it.

## Without the scaffold

If you lay out the page yourself, use `GlassTopAppBar` and connect the source and padding:

```kotlin
val glass = rememberPageGlass()
val bar = rememberGlassTopAppBarScrollBehavior()

AppPageScaffold(topBar = { GlassTopAppBar("Scenery", glass, bar, onBack = { back() }) }) { padding ->
    val top = padding.glassTop(glass)
    Box(
        Modifier.fillMaxSize()
            .padding(padding.withoutTop(glass))
            .glassSource(glass)
            .nestedScroll(bar.nestedScrollConnection),
    ) { LazyColumn(state = rememberReportedLazyListState(bar), contentPadding = PaddingValues(top = top)) { … } }
}
```

Apply `glassSource` to the content only. It must not wrap the bar.

For a bar that is not a title bar, `FadingBarSurface` provides the same glass and round buttons inside it sample from it automatically. A button that is not on any glass surface is solid.

## Parameters

`GlassToolbarActionButton`:

| Parameter | Description | Default |
| --- | --- | --- |
| `onClick` | Runs on tap | required |
| `enabled` | The icon fades when disabled | `true` |
| `content` | The icon | required |

`GlassIconMenu`:

| Parameter | Description | Default |
| --- | --- | --- |
| `expanded` / `onExpandedChange` | Whether it is open; request to open or close | required |
| `icon` | The icon in the button | required |
| `content` | Items: `option`, `check`, `submenu`, `divider` | required |
