---
title: 功能格
group: controls
order: 19
---

# 功能格 AppTile

上面图标、下面名字的一格，几格排成一行就是功能入口。

<Demo id="app-tile" :height="300" />

## 用法

```kotlin
Row {
    AppTile(Icons.Default.Photo, "相册", { openAlbums() }, Modifier.weight(1f))
    AppTile(Icons.Default.Email, "收件箱", { openInbox() }, Modifier.weight(1f), badge = unread)
    AppTile(Icons.Default.Folder, "更多", { openMore() }, Modifier.weight(1f), inside = folder.map { MiniIcon(it.icon, it.color) })
}
```

`badge` 只写未读数。里面装着几样东西时给 `inside`，格子里画前四个的小图标。要放自己的图片用 `art`。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `icon` | 图标 | 必填 |
| `title` | 名字，最多两行 | 必填 |
| `onClick` | 点开 | 必填 |
| `color` | 图标颜色 | 主色 |
| `badge` | 未读数 | `0` |
| `inside` | 里面有哪些，画成小图标 | 空 |
| `art` | 自己画的内容，代替图标 | `null` |
| `onLongClick` | 长按 | `null` |
