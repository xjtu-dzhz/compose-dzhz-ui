---
title: Selection bar
group: lists
order: 8
---

# AppSelectionBarHost

A wrapper for pages with multiple selection. While selecting, a capsule appears at the bottom with the number selected and the actions for them.

<Demo id="selection-bar" :height="600" />

## Usage

```kotlin
enum class Pick { Share, Delete }

AppSelectionBarHost(
    selecting = selecting,
    status = "${picked.size} selected",
    actions = listOf(
        SelectionAction(Pick.Share, "Share", SoftIcons.Share.outline, enabled = picked.isNotEmpty()),
        SelectionAction(Pick.Delete, "Delete", SoftIcons.Trash.outline, enabled = picked.isNotEmpty()),
    ),
    onAction = { action -> run(action) },
) {
    LazyColumn(contentPadding = tabContentPadding()) { … }
}
```

It only provides the bar. Your page keeps track of what is selected and how selection starts and ends. It does not handle system back either; if back should leave selection, handle it in the page.

## Bottom padding

Use `tabContentPadding()` as the list's `contentPadding`. It grows while the bar is visible so the last entry is never covered. If the list has its own padding, pass it in: `tabContentPadding(PaddingValues(16.dp))`.

## Actions

- Each action needs a unique `value`.
- For an action that is unavailable right now, set `enabled = false` instead of removing it.
- Actions that do not fit on a narrow screen move into a More menu.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `selecting` | Whether selection is on | required |
| `status` | Text at the start, such as the count. `null` hides it | required |
| `actions` | The actions | required |
| `onAction` | Called with the `value` of the tapped action | required |
| `content` | The page | required |

`SelectionAction`:

| Parameter | Description | Default |
| --- | --- | --- |
| `value` | Identifies the action | required |
| `label` | Name for screen readers and the More menu | required |
| `icon` | Icon | required |
| `enabled` | Whether it responds | `true` |
| `danger` | Destructive: the icon uses the warning color | `false` |
