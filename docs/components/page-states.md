---
title: 页面状态
group: feedback
order: 2
---

# 页面状态 LoadingState、ErrorState、EmptyState、ClosedState

一块地方没有内容可看时放什么。四种原因各有一个，图标、颜色和字号都已统一。

<Demo id="page-states" :height="420" />

## 用法

```kotlin
when {
    error != null -> ErrorState(error, onRetry = { load() })
    photos == null -> LoadingState("正在载入照片…")
    photos.isEmpty() -> EmptyState("还没有照片", "拍下的照片会出现在这里")
    else -> PhotoGrid(photos)
}
```

| 状态 | 什么时候用 |
| --- | --- |
| `LoadingState` | 正在加载。等 150 毫秒才淡入，很快完成的请求不会闪一下 |
| `ErrorState` | 出错了，可以重试 |
| `EmptyState` | 加载成功，但没有内容 |
| `ClosedState` | 还没开放、不在时间内。不用红色，也不催人重试 |

列表第一次加载可以改用骨架，见[加载](/components/loading)。

## 重试中

重试发出以后把 `retrying` 设为 `true`，按钮换成转圈，不会重复点。错误说明仍然留着，有结果再换掉。

```kotlin
ErrorState(message, onRetry = { retry() }, retrying = retrying, title = "照片没有载入")
```

## 放在哪里

- 放在面板、卡片里时给 `compact = true`，图标小一号，留白收紧。
- 整页都没有内容、又要能下拉刷新时，外面用 `FullPageState { … }`。它占满一屏并且能滚动；要让状态居中，给它 `Modifier.align(Alignment.Center)`。

上面还有筛选条、占不满一屏时，给 `Modifier.heightIn(min = 320.dp)`，不会贴着上沿。

## 把错误认成「未开放」

有些接口用报错表示还没开放。在外面提供 `LocalClosedNotice`，返回 `true` 的错误会自动改用 `ClosedState` 显示。

```kotlin
CompositionLocalProvider(LocalClosedNotice provides { message -> "尚未开始" in message }) { App() }
```

## 参数

`ErrorState`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `message` | 原因 | 必填 |
| `onRetry` | 重试；空则没有按钮 | `null` |
| `retrying` | 正在重试 | `false` |
| `title` | 哪一步失败了 | `null` |
| `secondaryAction` | 按钮下面的其他内容 | `null` |

`EmptyState` 和 `ClosedState`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title`（`ClosedState` 为 `message`） | 一句话说明 | 必填 |
| `subtitle` | 下面一行小字 | `""` |
| `action` | 文字下面的内容，例如按钮 | `null` |
| `onRefresh` / `refreshing` | 只有 `ClosedState` 有：刷新、正在刷新 | `null` / `false` |

`LoadingState` 的 `message` 默认跟随 `LocalUiWords`，传 `null` 则不显示文字。四个都有 `modifier` 和 `compact`，除了 `LoadingState` 都可以换 `icon`。
