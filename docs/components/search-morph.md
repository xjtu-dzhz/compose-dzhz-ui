---
title: 圆钮拉开成搜索框
group: fields
order: 4
---

# 圆钮拉开成搜索框 SearchMorph

顶栏里的一颗搜索圆钮，点开后拉长成整条搜索框，右侧出现「取消」，收起时原路缩回。搜索不是页面主要内容、又想随时能用时用它。

<Demo id="search-morph" :height="240" />

## 用法

一共三样：`rememberSearchMorph` 记住状态，`SearchMorphButton` 放在圆钮的位置，`SearchMorphField` 盖在同一栏上。

```kotlin
var open by remember { mutableStateOf(false) }
var query by remember { mutableStateOf("") }
val morph = rememberSearchMorph(open)

Box(Modifier.fillMaxWidth().height(64.dp)) {
    Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("照片", Modifier.weight(1f).yieldTo(morph))
        SearchMorphButton(morph, { open = true })
    }
    SearchMorphField(morph, open, query, { query = it }, onClose = { open = false; query = "" })
}
```

`SearchMorphField` 要放在 `Box` 里，和那一栏一样大。搜索框左右各留 16dp。

## 给搜索框让位置

拉开的过程中，栏里其他东西要让开：

- 文字加 `Modifier.yieldTo(morph)`，会变模糊并淡出。
- 玻璃圆钮放进 `YieldTo(morph) { … }`，会缩小并淡出。

## 返回键

`onClose` 只在点「取消」时调用。需要返回键先收起搜索时，自己接上：

```kotlin
BackHandler(open) { open = false }
```

一直显示在页面里的搜索框用 [SearchField](/components/search-field)。

## 参数

`SearchMorphField`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `morph` | `rememberSearchMorph` 的结果 | 必填 |
| `expanded` | 是否展开，和传给 `rememberSearchMorph` 的是同一个值 | 必填 |
| `query` / `onQueryChange` | 内容和修改 | 必填 |
| `onClose` | 点了「取消」 | 必填 |
| `label` / `closeText` | 提示和右侧按钮的文字 | 跟随 `LocalUiWords` |
| `onSearch` | 按下键盘的搜索键 | 不做事 |

`morph.progress` 是拉开了多少，0 到 1，每帧都在变，应在绘制阶段读取。
