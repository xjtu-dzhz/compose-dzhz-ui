---
title: 文字装饰
group: controls
order: 32
---

# 文字装饰 TextDecorator

让一组 `Text` 按同一规则显示文字。行程里的待定地点可以加点状下划线和问号角标，周围的文字保留原样。

<Demo id="text-decorator" :height="360" />

## 用法

在要处理的文字外提供 `LocalTextDecorator`。下面把带星号的条目改成粗体，去掉开头的星号。

```kotlin
val decorator = remember {
    object : TextDecorator {
        override fun decorate(text: String): DecoratedText? {
            if (!text.startsWith("* ")) return null
            return DecoratedText(buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.drop(2)) }
            })
        }
    }
}
CompositionLocalProvider(LocalTextDecorator provides decorator) {
    Text("* 湖畔花园")
}
```

`TextDecorator`、`LocalTextDecorator` 和 `DecoratedText` 在 `io.github.dzhz.ui.controls` 下。没有提供装饰器或返回 `null` 时，文字按原样显示。装饰结果按装饰器和输入文字缓存。

## 只装饰句中的词

演示里的 [DraftTerms](https://github.com/xjtu-dzhz/compose-dzhz-ui/blob/main/demo/src/commonMain/kotlin/io/github/dzhz/ui/demo/DraftTerms.kt) 把「周六先去[?湖畔花园?]，再到[?旧城集市?]。」里的两处地点标为待定。拖动滑杆可看换行，勾选「只显示一行」可看省略。

- 解析标记时，按原文片段追加到 `AnnotatedString`，保留样式和链接。记录每个地点在新文字中的起止位置。
- 用 `inlineContent` 给角标留位，让它参与排版。装饰性的问号不设朗读标签，标记符也不进入朗读文字。待定状态另用正文说明。
- 在 `drawOverlay` 里逐行取词条的可见部分，按 `getPathForRange` 返回的选区裁切点线。双向文字中相邻的其他词不会被画上点线。

## 作用范围

普通文字和富文本分别调用 `decorate(String)` 和 `decorate(AnnotatedString)`。富文本重载默认返回 `null`。需要同时处理两种输入时，实现两个重载。分段标签、菜单、页面标题和搜索占位文字也会装饰，并按装饰后的文字计算宽度。调用方的内联内容与装饰器同名时，保留调用方的内容。

`drawOverlay` 接收实际排版结果和字色。使用 `ColorProducer` 时，在绘制阶段读取字色。装饰器不接管点击，原有的 `onTextLayout` 仍会收到排版结果。只需要一个可点的文字操作时，用[文字按钮](/components/text-link)。

## 参数

| 名称 | 作用 | 默认值 |
| --- | --- | --- |
| `LocalTextDecorator` | 当前范围的文字装饰器 | `null` |
| `DecoratedText.text` | 参与排版的富文本 | 必填 |
| `DecoratedText.inlineContent` | 文字中的图标等内容 | `emptyMap()` |
| `DecoratedText.drawOverlay` | 文字绘制后的附加绘制 | `null` |
