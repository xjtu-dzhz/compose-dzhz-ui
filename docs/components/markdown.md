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
- 有序、无序和任务列表，缩进两格为一级；引用、分隔线、表格。表格超过四列时每列至少 72dp，放不下可以横着滑。
- 代码块。内容用等宽字体，围栏后面写了语言就按语言上色，太长可以横着滑。单独画一块用 `CodeBlock`。
- 公式：行内 `$…$` 或 `\(…\)`，单独成行 `$$…$$` 或 `\[…\]`。

公式无法识别时显示源码。不需要公式时给 `typesetMath = false`，钱数里的 `$` 也不会被误认。

链接只接受 `http`、`https`、`mailto`、`tel` 和相对地址，其他的显示为「链接已拦截」，不能点。直接写出来的 `http`、`https` 网址也能点，末尾的标点和紧跟的中文不算在内。

## 图片

独占一行的 `https` 图片可以交给内置加载器。传入目标像素宽度和返回图片字节的挂起函数。宿主负责校验地址和重定向、限制响应大小并异步取图。同一账号和数据源复用稳定的取图函数。

```kotlin
val images = rememberMarkdownImageLoader(widthPx, fetchBytes)
MarkdownText(text, color, images = images, onLink = onLink)
```

加载器在后台解码。鸿蒙上符合条件的大尺寸 JPEG 由 Image Kit 降采样。已有图片管线的应用也可以自行实现 `MarkdownImageLoader`。

内置加载器根据 `LocalMemoryPressure` 清空并暂停位图缓存。它默认为 `false`，需要宿主转发系统内存警告。鸿蒙端将加载器放在 `ProvideOhosWindow` 内，收到警告时在 UI 线程调用 `setOhosLowMemory(true)`，压力解除后调用 `setOhosLowMemory(false)`。其他平台在加载器外层使用 `CompositionLocalProvider(LocalMemoryPressure provides lowMemory)`。状态恢复为 `false` 后，新加载的图片会重新进入缓存。

`cached` 里没有的图不会自动下载，先显示说明和网站名，点一下才调用 `load`。这样内容里的图片地址不会在用户不知情时发出请求。`load` 失败时返回 `null`。图片显示以后再点，会把地址交给 `onLink`。

没有给 `images` 时，图片显示为一行可以点的链接。夹在文字中间的图片始终显示为链接。

## 一边生成一边显示

每次都传目前收到的全部文字，并在生成期间给 `reveal = true`，新到的字由模糊变清晰，已有的不动。

```kotlin
MarkdownText(answer.text, color, reveal = answer.generating)
```

鸿蒙端从 4096 个 UTF-16 代码单元起在后台解析块结构。追加时可继续显示已完成的前缀，替换内容后会丢弃不相关的旧结果。公式测量和代码高亮使用文档内的有界缓存。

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
