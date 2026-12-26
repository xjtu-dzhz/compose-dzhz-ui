---
title: 分隔线
group: lists
order: 3
---

# 分隔线 SectionDivider

两行之间的细线，一个物理像素宽，从文字起点开始，不穿过行首的图标。竖着的 `VerticalSectionDivider` 隔开左右两块。

<Demo id="section-divider" :height="480" />

## 用法

```kotlin
items.forEachIndexed { i, item ->
    if (i > 0) SectionDivider()
    ItemRow(item)
}
```

默认的起点按 16dp 边距、24dp 图标、16dp 间距算。行首没有图标时，两边给同样的边距：

```kotlin
SectionDivider(startInset = 20.dp, endInset = 20.dp)
```

竖线占满所在行的高度，外面的 `Row` 要有确定的高度：

```kotlin
Row(Modifier.height(IntrinsicSize.Min)) {
    Figure("笔数", Modifier.weight(1f))
    VerticalSectionDivider(Modifier.padding(vertical = 16.dp))
    Figure("合计", Modifier.weight(1f))
}
```

## 什么时候不画线

- 标题下面、第一行上面、最后一行下面。
- 一条占两三行的列表。靠留白分开，见[分组列表](/components/grouped-list)。
- 卡片与卡片之间。
- [设置卡片](/components/settings)里。它自己会画。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `startInset` | 左边空多少 | `56.dp` |
| `endInset` | 右边空多少 | `16.dp` |
| `modifier` | 挂在最外层 | `Modifier` |

`VerticalSectionDivider` 只有 `modifier`。
