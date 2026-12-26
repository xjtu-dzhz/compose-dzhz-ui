---
title: Quote
group: lists
order: 16
---

# QuoteBlock

Quoted content on a light block. It can hold text, pictures or another quote.

<Demo id="quote-block" :height="360" />

## Usage

```kotlin
QuoteBlock {
    Text(original, style = DzhzTheme.type.small)
}
```

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `modifier` | Modifier | `Modifier` |
| `content` | The quoted content | required |
