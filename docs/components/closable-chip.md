---
title: 带叉的胶囊
group: controls
order: 22
---

# 带叉的胶囊 ClosableChip

附带的内容、正在使用的条件。点叉去掉，点文字可以做别的。

<Demo id="closable-chip" :height="240" />

## 用法

```kotlin
ClosableChip("只看周末", { weekendOnly = false })
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 文字 | 必填 |
| `onClose` | 点叉 | 必填 |
| `icon` | 前面的图标 | `null` |
| `floating` | 浮在内容上面，带影子 | `false` |
| `closeLabel` | 读屏念的叉，例如「移除图片」 | 关闭 |
| `onClick` | 点文字 | `null` |
