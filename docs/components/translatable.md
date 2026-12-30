---
title: 内容翻译
group: controls
order: 33
---

# 内容翻译 TranslatableText · TranslatableBlock

给消息、公告等动态内容加上翻译入口。纯文本用 `TranslatableText`，有标题、链接或多段排版时用 `TranslatableBlock`。

<Demo id="translatable" :height="360" />

## 用法

下面直接读取一条本地译文。点「查看原文」再切回译文，不会再次调用 `onTranslate`。

```kotlin
var state by remember { mutableStateOf<TranslationState<String>>(TranslationState.Idle) }
TranslatableText(
    text = "Meet at the south entrance.",
    state = state,
    onTranslate = { state = TranslationState.Translated("在南门见。", source = "离线词典") },
)
```

## 加载与重试

应用负责请求和缓存。发起异步请求时立即传入 `TranslationState.Translating`，原文保留，翻译入口换成进度提示。成功后传入 `Translated(value, source)`。失败时传入 `Error(message)`，点击「重试」会再次调用 `onTranslate`。省略错误原因时使用词表中的提示。

按内容 ID、原文版本和目标语言区分结果。切换条目时传入对应状态，忽略上一条迟到的结果。列表中用稳定的条目 ID 作 `key`。

## 自定义排版

译文可以是结构化数据。下面的公告已有译文，两个版本都保留标题和正文。

```kotlin
TranslatableBlock(
    state = TranslationState.Translated("站台变更" to "请前往 6 号站台。"),
    onTranslate = {},
    original = {
        Text("Platform change", style = DzhzTheme.type.title)
        Text("Please go to platform 6.")
    },
) { (title, body) ->
    Text(title, style = DzhzTheme.type.title)
    Text(body)
}
```

只有当前版本进入布局和读屏树。开启减弱动画后，尺寸直接切换，加载时保留文字提示。通过 `LocalUiWords` 的 `translation` 和 `retry` 修改提示和操作文案。只需一个独立的文字操作时可用[文字按钮](/components/text-link)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 纯文本原文 | 纯文本必填 |
| `state` | 当前的 `TranslationState<T>`，纯文本用 `String` | 必填 |
| `onTranslate` | 请求翻译或重试 | 必填 |
| `modifier` | 整个内容块的修饰符 | `Modifier` |
| `style` | 原文和译文共用的纯文本样式 | `DzhzTheme.type.body` |
| `original` | 原文内容 | 内容块必填 |
| `translated` | 接收译文数据 `T` 并绘制内容 | 内容块必填 |
