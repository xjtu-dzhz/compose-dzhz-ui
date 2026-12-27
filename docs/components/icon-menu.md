---
title: 按钮变菜单
group: overlay
order: 4
---

# 按钮变菜单 GlassIconMenu

顶栏里的图标按钮，点开后按钮自己变成菜单，关掉时变回按钮。支持选中、多选、分隔线和一层子菜单。

<Demo id="icon-menu" :height="560" />

## 用法

```kotlin
var open by remember { mutableStateOf(false) }

PageScaffold("文件", actions = {
    GlassIconMenu(open, { open = it }, icon = { Icon(SoftIcons.MoreVertical.outline, "更多") }) {
        option("新建", icon = SoftIcons.Add.outline) { create() }
        submenu("排序方式", summary = sortName) {
            option("名称", selected = byName) { byName = true }
            option("大小", selected = !byName) { byName = false }
        }
        divider()
        option("清空", icon = SoftIcons.Trash.outline, danger = true) { clear() }
    }
}) { … }
```

菜单内容不是 `@Composable`，颜色、字符串资源这类要在外面取好再用。

不在顶栏里、挂在整行或普通按钮上的菜单用[下拉菜单](/components/dropdown-menu)。

## 菜单项

- `option`：点了先收起菜单，再执行。`selected` 表示当前选中的一项。
- `check`：多选，点了不收起，只放在第一层。
- `submenu`：子菜单，`summary` 接在标题后面，适合写当前的选择。
- `divider`：分隔线，画在下一项前面，放在末尾不显示。

最多两层。子菜单里再放 `submenu`，那一项会变成不能点的文字。

## 关闭

点菜单外面整个收起。按系统返回时，开着子菜单就先退回第一层，再按才收起；返回手势拖动时菜单跟着缩小，取消就弹回。

## 材质

按钮和菜单在支持的设备上是玻璃，其余设备是实色，功能一样。放在 `PageScaffold` 的 `actions` 里，按钮会自动取顶栏下面的画面。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `expanded` | 开没开 | 必填 |
| `onExpandedChange` | 要打开或收起 | 必填 |
| `icon` | 按钮上的图标 | 必填 |
| `content` | 菜单项 | 必填 |

`option`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 文字 | 必填 |
| `selected` | 当前选中 | `false` |
| `enabled` | 能不能点 | `true` |
| `icon` | 图标 | `null` |
| `note` | 接在后面的小字 | `null` |
| `danger` | 删除这类，字和图标用警示色 | `false` |
| `onClick` | 做什么 | 必填 |
