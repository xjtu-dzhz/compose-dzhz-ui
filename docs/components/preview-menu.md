---
title: 长按预览菜单
group: overlay
order: 6
---

# 长按预览菜单 PreviewMenu

长按列表里的一条，它浮起来，旁边出菜单。手指不用抬，滑到选项上松手就选中；鼠标用右键打开。

<Demo id="preview-menu" :height="620" />

## 用法

```kotlin
val menu = rememberPreviewMenu()

PreviewMenu(menu, containerColor = LayerColors.card) {
    option("分享", icon = SoftIcons.Share.outline) { share() }
    divider()
    option("删除", icon = SoftIcons.Trash.outline, danger = true) { delete() }
}
Row(Modifier.previewMenuAnchor(menu).appCombinedClickable(onLongClick = menu::open) { openItem() }) { … }
```

- 每一条各有一份 `rememberPreviewMenu()`。
- `previewMenuAnchor` 排在点击修饰符前面。
- 点击用 `appCombinedClickable`，鼠标右键才会当成长按。

菜单项的写法和[按钮变菜单](/components/icon-menu)相同，内容也不是 `@Composable`。这里点任何一项都会收起菜单，多选的 `check` 不适合放进来。

长按已经用来多选或排序的列表，不要再加这个菜单。

## 底色

列表里的行本身没有底色，浮起来时要有一块底，`containerColor` 给所在卡片的颜色。

## 更大的预览

给了 `preview`，那一条会展开成预览，例如全文、一张大图。预览只看，不接触摸。不给时那一条原样抬起来，太高的只留放得下的一段。

```kotlin
PreviewMenu(menu, preview = { LetterPreview(letter) }) { … }
```

## 关闭

点外面、按系统返回都会收起，也可以调 `menu.close()`。

它画在所在窗口的 `OverlayHost` 里（`GlassWindow` 自带），窗口里没有时不会弹出。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `state` | `rememberPreviewMenu()` 建的那一份 | 必填 |
| `cornerRadius` | 那一条自己的圆角 | `Corners.Menu` |
| `containerColor` | 浮起来的底色，不给是卡片色 | `Color.Unspecified` |
| `sourceColor` | 那一条自己的底色，展开成预览时从它过渡 | `Color.Unspecified` |
| `header` | 菜单最上面的一行说明 | `null` |
| `accessory` | 浮在上面的一条，能点；点完自己调 `close()` | `null` |
| `preview` | 更大的预览 | `null` |
| `items` | 菜单项 | 必填 |
