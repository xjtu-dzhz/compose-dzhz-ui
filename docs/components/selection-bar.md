---
title: 多选操作条
group: lists
order: 8
---

# 多选操作条 AppSelectionBarHost

多选页面的外壳。进入多选时，底部弹出一条胶囊，放已选数量和对选中内容的操作。

<Demo id="selection-bar" :height="600" />

## 用法

```kotlin
enum class Pick { Share, Delete }

AppSelectionBarHost(
    selecting = selecting,
    status = "已选 ${picked.size} 张",
    actions = listOf(
        SelectionAction(Pick.Share, "分享", SoftIcons.Share.outline, enabled = picked.isNotEmpty()),
        SelectionAction(Pick.Delete, "删除", SoftIcons.Trash.outline, enabled = picked.isNotEmpty()),
    ),
    onAction = { action -> run(action) },
) {
    LazyColumn(contentPadding = tabContentPadding()) { … }
}
```

它只负责操作条。哪些被选中、怎么进入和退出多选，由页面管理；它也不处理系统返回，需要返回键退出多选时由页面自己接。

## 给列表留底

列表的 `contentPadding` 用 `tabContentPadding()`，操作条出来时底部会自动多让一截，最后一条不会被挡住。原来就有边距时，把它传进去：`tabContentPadding(PaddingValues(16.dp))`。

## 操作

- 每个操作的 `value` 不能重复。
- 暂时做不了的操作给 `enabled = false`，不要从列表里拿掉。
- 窄屏放不下的操作自动收进「更多」。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `selecting` | 是不是在多选 | 必填 |
| `status` | 左边的字，例如已选几项；`null` 不显示 | 必填 |
| `actions` | 操作 | 必填 |
| `onAction` | 点了哪个，给出它的 `value` | 必填 |
| `content` | 页面内容 | 必填 |

`SelectionAction`：

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `value` | 标识 | 必填 |
| `label` | 读屏和「更多」菜单里的名字 | 必填 |
| `icon` | 图标 | 必填 |
| `enabled` | 能不能点 | `true` |
| `danger` | 删除这类，图标用警示色 | `false` |
