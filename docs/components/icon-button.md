---
title: 图标按钮
group: controls
order: 2
---

# 图标按钮 AppIconButton

页面里的小图标按钮，用在行尾的删除、收藏、展开。平时没有底，按下时沉一点。

<Demo id="icon-button" :height="340" />

## 用法

```kotlin
AppIconButton({ remove(photo) }) { Icon(SoftIcons.Trash.outline, "删除", Modifier.size(22.dp)) }
```

点按区至少 40dp，图标再小也按得准。图标要写 `contentDescription`：读屏念它，鼠标停半秒、手指长按时也会把它写在按钮旁边。长按看过说明，抬手不算点击。里面放的不是 `Icon` 时取不到说明，用 `HoverTip` 包一层。

顶栏上的用 `GlassToolbarActionButton`，几个并在一起的用[浮动工具栏](/components/floating-tools)。点它当场打开的[对话框](/components/round-dialog)会从它这里长出来。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `onClick` | 点了做什么 | 必填 |
| `enabled` | 能不能点，不能点时变淡 | `true` |
| `content` | 图标 | 必填 |
