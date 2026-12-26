---
title: 胶囊
group: controls
order: 5
---

# 胶囊 AppChipTabRow

一排胶囊，用来筛选和切换分类。一共三种：

- `AppChipTabRow`：一整行单选分类，放不下时横向滚动。
- `AppMultiChipTabRow`：同样的一行，可以多选。
- `AppFilterChip`：单独一颗，自己排位置。

<Demo id="chip" :height="340" />

## 用法

```kotlin
var kind by remember { mutableStateOf(Kind.All) }

AppChipTabRow(
    options = Kind.entries,
    selected = kind,
    onSelect = { kind = it },
    label = { it.title },
)
```

`options` 可以是任何类型，每项显示什么由 `label` 决定。点到的胶囊会自动滚进视野。

多选时 `selected` 是一个集合，点一项只回调 `onToggle`，加进去还是拿掉由外面决定：

```kotlin
AppMultiChipTabRow(days, picked, onToggle = { picked = if (it in picked) picked - it else picked + it }, label = { it.name })
```

## 边距和底色

整行自带左右 16dp、上下 8dp 的留白。放在有内边距的容器里时，用 `bleed` 写上那个内边距，整行会伸到容器边缘，滚动时在边缘渐隐。

胶囊的材质要知道底下是什么颜色，默认取页面底色。放在卡片里时传 `containerColor = LayerColors.card`。

## 单独一颗

```kotlin
AppFilterChip(selected = thisMonth, onClick = { thisMonth = !thisMonth }, label = "本月")
```

切换的是页面的几个并列视图、而且不超过五个，用[分段切换条](/components/segmented-tabs)。

## 参数

`AppChipTabRow`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `options` | 全部选项 | 必填 |
| `selected` | 选中的那项；不在 `options` 里时按第一项算 | 必填 |
| `onSelect` | 选了哪项 | 必填 |
| `label` | 每项显示的字 | 必填 |
| `containerColor` | 胶囊底下的颜色 | 页面底色 |
| `bleed` | 容器的左右内边距，整行伸出这么多 | `0.dp` |
| `reselectable` | 再点已选中的那项是否也回调 | `false` |

`AppFilterChip`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `selected` / `onClick` / `label` | 是否选中 / 点了做什么 / 文字 | 必填 |
| `leadingIcon` / `trailingIcon` | 文字前后的小图标 | `null` |
| `multi` | 几颗里能选多颗，读屏念成复选 | `false` |
| `opensMenu` | 点了弹菜单，右边多一个下拉箭头 | `false` |

点一下就执行、没有选中状态的用小号[按钮](/components/button)。
