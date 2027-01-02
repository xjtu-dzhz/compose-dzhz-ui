---
title: 整块换内容
group: motion
order: 3
---

# 整块换内容 AppSwitchContent、AppDrillContent

点标签后把下面整块内容换掉，用 `AppSwitchContent`；一层一层点进文件夹、分类，用 `AppDrillContent`。两个都会让高度平滑地跟着变。

<Demo id="switch-content" :height="380" />

## 用法

```kotlin
AppSegmentedTabs(listOf("今天", "以后"), tab, { tab = it })
AppSwitchContent(tab, indexOf = { it }) { shown -> TaskList(shown) }
```

`indexOf` 说明每个状态在标签里排第几，内容按它往左或往右滑；不给就只淡入淡出。

## 一层层点进去

```kotlin
AppDrillContent(path, depthOf = { it.size }) { here -> Folder(here) }
```

`depthOf` 给出层级，根是 0。变深时新的一层从右侧推入，变浅时退回，同级淡入淡出。推入时新的一层盖在上一层上面，所以每一层要自己铺底色。

退回按钮由应用处理，改 `targetState` 即可。返回手势和返回键传 `onBack`，在根上传 `null`，交给外面的页面：

```kotlin
AppDrillContent(path, depthOf = { it.size }, onBack = if (path.isEmpty()) null else { { path = path.dropLast(1) } }) { here -> Folder(here) }
```

拉着返回手势时这一层跟着缩小，松手才退回，放弃就弹回去。

## 选哪个

- 换的只是一句话、一小块，用 [SoftSwap](/components/soft-swap)。
- 从卡片打开一整页，用 [卡片到详情](/components/shared-element)。
- 同一个列表换一批项，在列表项上用 `Modifier.animateItem()`。

## 参数

`AppSwitchContent`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `targetState` | 现在是哪一个 | 必填 |
| `indexOf` | 排第几，决定往哪边滑 | `null` |
| `contentAlignment` | 两份大小不同时靠哪边 | `Alignment.TopStart` |

`AppDrillContent`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `targetState` | 现在在哪一层 | 必填 |
| `depthOf` | 层级，根是 0 | 必填 |
| `contentKey` | 相同就不演转场 | 状态本身 |
| `onBack` | 退回上一层，在根上传 `null`；给了就接返回手势 | `null` |
