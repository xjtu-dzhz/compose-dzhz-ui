---
title: 侧栏
group: page
order: 5
---

# 侧栏 SideDock

宽屏上代替底栏的竖栏，停在左下角或右下角。`SideDock` 管位置和进出，里面的 `GlassSideBar` 是玻璃做的一排标签，`sideDockInsets` 给正文让位。

<Demo id="side-dock" :height="600" />

## 用法

```kotlin
val source = rememberGlassPageBackdrop()

Box(Modifier.fillMaxSize()) {
    Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(DzhzTheme.colors.page)) {
        Page(Modifier.padding(sideDockInsets(onRight, GlassSideBarWidth)))
    }
    SideDock(away = stack.size > 1, onRight = onRight) {
        GlassSideBar(tabs, selected, { selected = it }, pageBackdrop = source)
    }
}
```

`SideDock` 铺满整个窗口、盖在页面上面，空的地方不挡点击。侧栏要放在录下内容的那一层外面，原因见[玻璃指南](/guide/glass)。

## 换边和让位

改 `onRight` 就换到另一侧。`sideDockInsets` 的 `onRight`、`fold`、`insets` 要和 `SideDock` 给成一样的，正文才让得准。它按整个窗口算，不要用在只占半个窗口的地方。

折叠屏把折痕的位置给 `fold`，侧栏只停在折痕的一边。

## 选中

点一格切过去，按住上下拖也可以，松手停在最近的一格。材质、选中块和按压与[玻璃底栏](/components/glass-bottom-bar)相同。窗口太矮时格子跟着变矮。

`GlassSideBar` 自己带了每一格的进出动画，标签内容里不用再写 `dockItem`。没有采样源时它用实底。

## 参数

`SideDock`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `away` | 退出还是回来 | 必填 |
| `onRight` | 停在右侧 | 必填 |
| `state` | 同[底栏进出](/components/sinking-dock) | 自己建一份 |
| `fold` | 折痕，窗口坐标 | `null` |
| `insets` | 侧栏要避开的区域 | `sideDockSafeInsets()` |
| `peek` / `perch` | 返回时露出几成；贴在栏内侧的内容 | 空 |

`GlassSideBar`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `tabs` | 每一格，`GlassTab(key) { selected -> … }` | 必填 |
| `selectedIndex` | 选中第几格，-1 是都不选中 | 必填 |
| `onTabSelected` | 选了哪一格 | 必填 |
| `pageBackdrop` | 采样源 | `null` |

`sideDockInsets`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `onRight` / `width` | 哪一侧、栏多宽 | 必填 |
| `beside` | 栏边上另外要留的宽度 | `0.dp` |
| `content` | 没有侧栏时正文本来就要让开的 | 系统栏和挖孔 |
