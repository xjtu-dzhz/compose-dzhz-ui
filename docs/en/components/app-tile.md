---
title: App tile
group: controls
order: 19
---

# AppTile

An icon with a name below it. Put a few in a row to make a launcher.

<Demo id="app-tile" :height="300" />

## Usage

```kotlin
Row {
    AppTile(Icons.Default.Photo, "相册", { openAlbums() }, Modifier.weight(1f))
    AppTile(Icons.Default.Email, "收件箱", { openInbox() }, Modifier.weight(1f), badge = unread)
    AppTile(Icons.Default.Folder, "更多", { openMore() }, Modifier.weight(1f), inside = folder.map { MiniIcon(it.icon, it.color) })
}
```

`badge` is for unread counts only. When a tile holds several things, pass `inside` to show small icons of the first four. Use `art` to draw your own picture.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `icon` | The icon | required |
| `title` | Name, up to two lines | required |
| `onClick` | Called on tap | required |
| `color` | Icon colour | primary |
| `badge` | Unread count | `0` |
| `inside` | What it holds, drawn as small icons | empty |
| `art` | Your own drawing instead of the icon | `null` |
| `onLongClick` | Called on long press | `null` |
