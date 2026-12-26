---
title: 底部面板
group: overlay
order: 1
---

# 底部面板 RoundSheet

从底部滑上来的面板，四周留一道边，下面两角跟着屏幕的圆角。挑选项、看详情、填长表单用它；只问一句是或否用[对话框](/components/round-dialog)。

<Demo id="round-sheet" :height="600" finger />

## 用法

```kotlin
var show by remember { mutableStateOf(false) }

RoundSheet(show, onDismissRequest = { show = false }, title = "什么时候提醒") {
    TimeOptions(onPick = { show = false })
}
```

看的是“某一项”时，直接把这一项交给它：给了就打开，变成 `null` 就收起，收完之前标题和内容一直是刚才那一项，不会缩成空的一条。

```kotlin
var picked by remember { mutableStateOf<Service?>(null) }

RoundSheet(picked, onDismissRequest = { picked = null }, title = { it.name }) { service ->
    ServiceDetail(service)
}
```

一直把它留在组合里，用 `show` 控制开关，才看得到收起的过程。收起演完以后调 `onClosed`。

## 长内容

内容要滚动时自己带滚动容器。内容高的面板先停在大半屏，往上拉再铺到顶；内容滚到顶以后继续往下拖，就是在拖面板。

底部有固定按钮，或者一打开就要打字的，给 `halfFirst = false`，直接完全展开。

```kotlin
RoundSheet(show, { show = false }, title = "三天行程") {
    Column(Modifier.verticalScroll(rememberScrollState())) { Stops() }
}
```

## 关闭

往下拖、快速下甩、点面板外面、按系统返回，都会调 `onDismissRequest`。返回手势拖动时面板跟着手走，取消就弹回。`onDismissRequest` 里没有把 `show` 改成 `false`，面板会回到原位，适合先问一句再关。

`allowDismiss = false` 时以上几种都关不掉，返回键也由面板拦下，只能由代码关闭。

键盘弹出时整张面板上移让开，里面的内容不用再加 `imePadding()`。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `show` | 开没开 | 必填 |
| `onDismissRequest` | 用户想关掉它 | 必填 |
| `title` / `summary` | 标题 / 标题下的说明 | `null` |
| `modifier` | 挂在整张面板外面 | `Modifier` |
| `allowDismiss` | 用户能不能关 | `true` |
| `halfFirst` | 内容高时先停在大半屏 | `true` |
| `backgroundColor` | 底色 | `LayerColors.sheet` |
| `sideMargin` | 内容离左右边多远；内容自己带边距时给 `0.dp` | `20.dp` |
| `dim` | 背后要不要压暗 | `true` |
| `onClosed` | 收起演完 | 什么都不做 |
| `content` | 内容 | 必填 |
