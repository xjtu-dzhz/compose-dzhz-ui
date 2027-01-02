---
title: 从元素长出来的面板
group: overlay
order: 2
---

# 从元素长出来的面板 ElementSheet

点一张卡片、一个日历格子，它自己长成底部面板；关掉时缩回原处。用来看这个元素的详情。和某个元素没有关系的内容用[底部面板](/components/round-sheet)。

<Demo id="element-sheet" :height="620" finger />

## 用法

元素和面板靠同一个 `ElementAnchor` 对上：

```kotlin
var open by remember { mutableStateOf(false) }
val anchor = rememberElementAnchor()

Box(
    Modifier.morphSource(anchor, cornerRadius = 22.dp, containerColor = pageColor)
        .clip(RoundedCornerShape(22.dp)).background(cardColor)
        .clickable { open = true },
) { CardContent() }

ElementSheet(open, onDismissRequest = { open = false }, onDismissed = {}, anchor = anchor, title = "湖边旅馆") {
    Text("周五入住，两晚。")
}
```

- `morphSource` 放在 `clip`、`background` 前面，把整个元素包进去。
- `cornerRadius` 要和屏幕上看到的圆角一致；用 `ContinuousRoundedShape` 这类平滑圆角时加 `smoothCorners = true`。
- `containerColor` 是元素所在那块底的颜色，面板从它过渡到自己的底色。元素没有自己的底、直接放在玻璃、图片或半透明的底上时给 `Color.Transparent`，面板的底会淡入淡出。

## 按压效果

按下时要缩放或压暗，改用 `rememberMorphSource`，由它接点击，长开时会从按着的样子起步。

```kotlin
val source = rememberMorphSource(anchor, pressedScale = 0.97f)
source.Publish(cornerRadius = 22.dp, containerColor = pageColor)

Column(Modifier.morphSource(source) { open = true }.clip(RoundedCornerShape(22.dp)).background(cardColor)) { … }
```

## 色块和共享的字

给了 `header`、`headerBackground`，元素长成面板顶上的那一块，白底从四周铺开；都不给时元素长成整张面板。`headerBackground` 要铺满并且不透明。

两头都有的那一行字用 `rememberMorphSharedText`，会从元素里的位置一路移到标题。元素里的那份传 `anchor`，`header` 里的那份不传。用 `title` 时面板这一头已经接好。

```kotlin
// 元素里
val name = rememberMorphSharedText(anchor)
Text("湖边旅馆", name.modifier, onTextLayout = name.onTextLayout)

// header 里
val title = rememberMorphSharedText()
Text("湖边旅馆", title.modifier, onTextLayout = title.onTextLayout)
```

## 关闭

往下拖、点外面、按系统返回都会调 `onDismissRequest`，返回手势跟手。正文自己会滚动，不要再套 `verticalScroll`。

`anchor` 为 `null`、元素没有挂 `morphSource`、或者打开时元素不在屏幕上，都从底部滑上来。展开期间元素消失了，关闭时往下滑出。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `visible` | 开没开 | 必填 |
| `onDismissRequest` | 用户想关掉它 | 必填 |
| `onDismissed` | 收起演完 | 必填 |
| `anchor` | 从哪个元素长出来 | 必填，可以为 `null` |
| `headerBackground` / `header` | 色块的底 / 色块上的内容 | `null` |
| `title` | 标题 | `null` |
| `allowDismiss` | 用户能不能关 | `true` |
| `backgroundColor` | 底色 | `LayerColors.sheet` |
| `contentPadding` | 正文的边距 | `ElementSheetDefaults.ContentPadding`；有色块、没有标题时是 `HeaderContentPadding` |
| `content` | 正文 | 必填 |
