---
title: 二维码板
group: media
order: 11
---

# 二维码板 CodePlate

放二维码、条码的白底板，深色下也是白底，方便扫。

<Demo id="code-plate" :height="380" />

## 用法

```kotlin
CodePlate(code, onRefresh = { refresh() }) {
    CodePicture(dots, Modifier.size(200.dp))
}
```

`key` 是现在这张码的身份，换了就由糊变清地接上。`CodePicture` 只负责画点阵，编码用自己的库。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `key` | 现在是哪张码 | 必填 |
| `onRefresh` | 点一下换新的 | `null` |
| `content` | 码和下面的字 | 必填 |
