---
title: 下拉菜单
group: overlay
order: 5
---

# 下拉菜单 AppDropdownMenu

挂在一行或一颗按钮上的菜单。顶栏的图标按钮用[按钮变菜单](/components/icon-menu)，设置页里的单选用 [AppDropdownPreference](/components/settings)。

里面只放选项和几行说明。要摆格子、按钮或输入框，用[对话框](/components/round-dialog)或[底部面板](/components/round-sheet)。

<Demo id="dropdown-menu" :height="560" />

## 用法

菜单和触发它的内容放在同一个 `Box` 里，菜单按这个 `Box` 的位置展开。

```kotlin
var open by remember { mutableStateOf(false) }

Box {
    BillRow(onClick = { open = true })
    AppDropdownMenu(open, onDismissRequest = { open = false }) {
        ranges.forEachIndexed { i, name ->
            option(name, selected = i == range) { range = i }
        }
    }
}
```

点了选项先收起菜单，再执行；`check` 例外，点了留着菜单。

## 菜单里能放什么

- `option`：一个选项。`selected` 的加粗、打勾，`note` 是第二行小字，`danger` 给删除这类。
- `check`：多选项。
- `submenu`：带二级的一行，点开后在原处往下展开，只有两级。
- `divider`：两组之间空一截。
- `hint`：一段说明，放在最上面。
- `fact`：只看不点的一行，左边是什么，右边是多少。
- `emojis`：一排表情。

```kotlin
AppDropdownMenu(open, { open = false }) {
    submenu("分组方式", summary = groupName) {
        option("按类别", selected = true) { groupBy(Category) }
    }
    option("复制合计", icon = Icons.Default.ContentCopy) { copy() }
}
```

按系统返回或点菜单外面，先退出二级，再收起菜单。

## 从哪里展开

`morph` 有两种：`MenuMorph.FromRow` 贴着这一行的右侧展开，用于整行；`MenuMorph.FromTab` 在正下方居中展开，用于小按钮和切换条里的一格。

## 参数

`AppDropdownMenu`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `expanded` | 开没开 | 必填 |
| `onDismissRequest` | 用户想关掉它 | 必填 |
| `alignment` | `FromRow` 时靠哪一边，`TopStart` 靠左 | `Alignment.TopEnd` |
| `morph` | 从哪里展开 | `MenuMorph.FromRow` |
| `items` | 菜单里的内容 | 必填 |

`option`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 文字 | 必填 |
| `selected` | 是不是当前这一项 | `false` |
| `enabled` | 能不能点 | `true` |
| `icon` | 前面的图标 | `null` |
| `note` | 第二行小字 | `null` |
| `danger` | 删除这类，字和图标用警示色 | `false` |
| `onClick` | 做什么 | 必填 |
