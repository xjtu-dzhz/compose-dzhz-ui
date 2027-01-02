---
title: 页内二级
group: page
order: 9
---

# 页内二级 PageLevel

一页里自己管的下一级，例如设置里的某个分类。下一级从右侧滑进来，返回手势拉着时跟着手指走，不用往页面栈里加东西。

<Demo id="page-level" :height="560" finger />

## 用法

```kotlin
var open by remember { mutableStateOf(false) }
val level = rememberPageLevel(open)

Box(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxSize().underPageLevel(level)) { Groups(onOpen = { open = true }) }
    PageLevelContent(level, onBack = { open = false }) { GroupPage() }
}
```

`underPageLevel` 让上一级往旁边让开并淡掉，同时不接触摸。它可以一次给好几个 `PageLevel`。

关上时内容要等滑完才离开，所以不要在 `open` 变为假的同时清掉要显示的数据。单独记住「打开的是哪一项」，关上后保留即可。

`onBack` 可以先不关，例如先问要不要放弃修改。`open` 没有变时，页面会自己滑回去盖满。

## 什么时候不用它

单独有意义、会从别处打开、或要从卡片长大的页面，登记到[页面转场](/components/page-host)里。

## 参数

| 名称 | 说明 |
| --- | --- |
| `rememberPageLevel(open)` | 建一级，`open` 是开没开 |
| `PageLevel.cover` | 盖住了多少，0 到 1，逐帧变化，绘制时读 |
| `PageLevelContent(level, onBack, content)` | 下一级的内容，`onBack` 里把 `open` 改为假 |
| `Modifier.underPageLevel(vararg levels)` | 挂在上一级上 |
