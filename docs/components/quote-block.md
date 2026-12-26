---
title: 引用块
group: lists
order: 16
---

# 引用块 QuoteBlock

引用的内容放在一块淡底上，文字、图片、另一层引用都能放。

<Demo id="quote-block" :height="360" />

## 用法

```kotlin
QuoteBlock {
    Text(original, style = DzhzTheme.type.small)
}
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `modifier` | 修饰符 | `Modifier` |
| `content` | 引用的内容 | 必填 |
