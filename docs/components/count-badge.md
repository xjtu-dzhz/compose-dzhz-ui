---
title: 数量角标
group: controls
order: 15
---

# 数量角标 CountBadge

图标角上的一枚小圆标，写着有几个。超过 99 显示 `99+`。

<Demo id="count-badge" :height="220" />

## 用法

用 `Box` 叠在图标的右上角：

```kotlin
Box(Modifier.size(48.dp), Alignment.Center) {
    Icon(SoftIcons.Mail.outline, contentDescription = "邮件")
    if (count > 0) CountBadge(count, Modifier.align(Alignment.TopEnd))
}
```

数量是 0 时也会画出一枚 `0`，不想显示就在外面判断。

## 颜色和材质

默认用主题色，`accent` 可以换成别的，例如 `Accents.Rose.color`。

放在玻璃顶栏、底栏里时，角标也是半透明的，透出底下的内容；别的地方用同色的实底。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `count` | 数量 | 必填 |
| `modifier` | 位置在这里给 | `Modifier` |
| `accent` | 颜色 | 主题色 |
