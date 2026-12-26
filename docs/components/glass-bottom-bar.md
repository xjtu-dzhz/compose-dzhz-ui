---
title: 玻璃底栏
group: glass
order: 1
---

# 玻璃底栏 GlassBottomTabs

悬浮在内容上的玻璃胶囊。点一格切过去，也可以按住左右滑，松手选中手指所在的那一格；只有选中块变形，整条不晃。

<Demo id="glass-bottom-bar" :height="600" />

## 用法

先把内容录下来，再把底栏画在它外面：

```kotlin
val source = rememberGlassBarBackdrop()
val surface = DzhzTheme.colors.page

Box(Modifier.fillMaxSize()) {
    Box((source?.recordInto(Modifier) ?: Modifier).fillMaxSize().background(surface)) { Pages() }
    CompositionLocalProvider(LocalGlassBarBackdrop provides source) {
        GlassBottomTabs(
            tabs = tabs.map { tab -> GlassTab(tab) { selected -> TabIcon(tab, selected) } },
            selectedIndex = selected,
            onTabSelected = { selected = it },
            modifier = Modifier.align(Alignment.BottomCenter),
            maxWidth = 420.dp,
        )
    }
}
```

- `recordInto` 写在底色前面，底色才会一起录进去，否则玻璃取到的是透明。
- 底栏不能放在录下的那一层里面。
- 列表底部留出底栏的高度，最后一项才不会被挡住。

## 画不出玻璃时

没有显卡加速的电脑和浏览器上，`rememberGlassBarBackdrop()` 返回 `null`，`GlassBottomTabs` 什么都不画。这时要自己换一条实底的底栏：

```kotlin
if (source != null) GlassBottomTabs(…) else PlainBottomBar(…)
```

## 减少重画

页面自己已经有玻璃顶栏时，在页面里登记它的正文层，底栏就只取正文，不把顶栏也带上：

```kotlin
PageScaffold("照片") { padding ->
    SampleForGlassBar(padding.glass?.source, active = LocalPageVisible.current.value)
    …
}
```

`LocalGlassBarBackdrop` 要提供到页面外面，页面里才读得到。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `tabs` | 每一格，内容横排，`selected` 含拖动时的预选 | 必填 |
| `selectedIndex` | 选中第几格，-1 是都不选中 | 必填 |
| `onTabSelected` | 选了哪一格 | 必填 |
| `maxWidth` | 胶囊最多多宽，居中 | 不限 |
| `capsuleModifier` | 挂在胶囊本体上，不含四周边距 | `Modifier` |

底栏的进出用[底栏进出](/components/sinking-dock)，换页用[底栏换页](/components/tab-page-host)，宽屏用[侧栏](/components/side-dock)。
