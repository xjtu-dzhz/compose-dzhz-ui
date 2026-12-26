---
title: Markdown 正文
group: media
order: 4
---

# Markdown 正文 MarkdownText

把 Markdown 排成正文，支持公式、表格、任务列表和图片，适合笔记、说明和一段段生成出来的文字。

<Demo id="markdown" :height="640" />

## 用法

它在单独的 `markdown` 模块里，包名 `io.github.dzhz.ui.markdown`。公式的字体较大，用不到的应用不必引用。

```kotlin
MarkdownText(note, color = DzhzTheme.colors.ink, onLink = { uriHandler.openUri(it) })
```

它不带滚动，长文放进能滚动的容器里。`onLink` 默认不做事，要打开链接必须自己给。

## 支持的写法

- 一到六级标题、粗体、斜体、删除线、行内代码、链接。
- 有序、无序和任务列表，缩进两格为一级；引用、分隔线、表格。
- 代码块。内容用等宽字体，围栏后面写了语言就按语言上色，太长可以横着滑。单独画一块用 `CodeBlock`。
- 公式：行内 `$…$` 或 `\(…\)`，单独成行 `$$…$$` 或 `\[…\]`。

公式无法识别时显示源码。不需要公式时给 `typesetMath = false`，钱数里的 `$` 也不会被误认。

链接只接受 `http`、`https`、`mailto`、`tel` 和相对地址，其他的显示为「链接已拦截」，不能点。

## 图片

独占一行的 `https` 图片会显示出来，由 `MarkdownImageLoader` 负责下载和缓存。

```kotlin
class NoteImages(private val http: ImageClient) : MarkdownImageLoader {
    private val memory = mutableMapOf<String, ImageBitmap>()
    private val failed = mutableSetOf<String>()

    override fun cached(url: String) = memory[url]
    override fun hasFailed(url: String) = url in failed
    override suspend fun load(url: String): ImageBitmap? =
        http.fetch(url)?.also { memory[url] = it } ?: null.also { failed += url }
}
```

`cached` 里没有的图不会自动下载，先显示说明和网站名，点一下才调用 `load`。这样内容里的图片地址不会在用户不知情时发出请求。`load` 失败时返回 `null`。图片显示以后再点，会把地址交给 `onLink`。

没有给 `images` 时，图片显示为一行可以点的链接。夹在文字中间的图片始终显示为链接。

## 一边生成一边显示

每次都传目前收到的全部文字，并在生成期间给 `reveal = true`，新到的字由模糊变清晰，已有的不动。

```kotlin
MarkdownText(answer.text, color, reveal = answer.generating)
```

开着公式时，文字停止变化 0.6 秒后才开始排版公式，之前显示源码。

## 自带的文字

「点一下加载」这类文字在 `LocalMarkdownWords`，和其他控件的 `LocalUiWords` 是分开的，见[文字、日期与设置](/guide/words)。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | Markdown 原文 | 必填 |
| `color` | 正文颜色 | 必填 |
| `modifier` | 修饰 | `Modifier` |
| `onLink` | 点了链接或图片 | 不做事 |
| `images` | 图片从哪里来 | `MarkdownImageLoader.None` |
| `typesetMath` | 识别公式 | `true` |
| `bodyStyle` | 正文字号；比默认小时标题不放大，只加粗 | `body1` |
| `reveal` | 正在生成 | `false` |
