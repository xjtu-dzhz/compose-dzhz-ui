---
title: 底栏进出
group: page
order: 4
---

# 底栏进出 SinkingDock

管底栏的退出和回来。打开下一页时底栏先收短再沉下去，回来时从底边浮上来，图标从中间往两边依次出现。它不画底栏本身，里面通常放[玻璃底栏](/components/glass-bottom-bar)。

<Demo id="sinking-dock" :height="600" />

## 用法

```kotlin
SinkingDock(away = stack.size > 1, Modifier.align(Alignment.BottomCenter)) {
    GlassBottomTabs(
        tabs = tabs.mapIndexed { i, tab ->
            GlassTab(i) { selected -> TabIcon(tab, selected, Modifier.dockItem(i, tabs.size)) }
        },
        selectedIndex = selected,
        onTabSelected = { selected = it },
        capsuleModifier = Modifier.dockBody(),
    )
}
```

- `dockBody()` 挂在栏的本体上，位置按它算。
- `dockItem(第几格, 共几格)` 挂在每一格的内容上，图标才会依次出现。

底栏属于几个标签页共同的上一层，不要放进某一页里。

## 栏的位置

`DockState.restBounds` 是底栏停稳后在窗口里的位置，进出途中不变，退走以后也还在。要飞向底栏或从它长出来的东西都用它。`DockState.sunk` 是退出的程度，0 是停在原处，1 是完全退出，逐帧变化，在 `graphicsLayer` 里读。

## 站在栏上的东西

`perch` 里的内容贴着栏的上沿，和栏一样宽，不占高度。它不会跟着沉下去，要退场时按 `sunk` 自己处理。

```kotlin
val dock = rememberDockState()

SinkingDock(away, state = dock, perch = {
    Text("今天 3 处", Modifier.align(Alignment.Center).graphicsLayer { alpha = 1f - dock.sunk })
}) { … }
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `away` | 退出还是回来 | 必填 |
| `state` | 位置和进度，用 `rememberDockState()` 建 | 自己建一份 |
| `peek` | 返回手势拖着时露出几成，0 是没拖 | `{ 0f }` |
| `perch` | 站在栏上的内容 | 空 |
| `content` | 底栏 | 必填 |

宽屏把底栏换成[侧栏](/components/side-dock)。
