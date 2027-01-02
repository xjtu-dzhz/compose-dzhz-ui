---
title: 页面头图
group: board
order: 2
---

# 页面头图 HeadPicture

页面顶上的一张图，往下淡进页面背景，跟着内容滚走。上面压一张从图里取样的玻璃大卡，写此刻最要紧的事。

<Demo id="page-head" :height="640" />

## 用法

和 [卡片板](/components/board) 一起用时，把 `head` 交给 `BoardScaffold`，内容写在 `headContent` 里：

```kotlin
val scroll = rememberScrollState()
val board = rememberBoard(layout, onSave = { layout = it }, scroll = scroll)
val head = rememberHead(scroll, HeadImage.Solid(Color(0xFF2F6BFF)))

BoardScaffold(
    board, faces, look,
    head = head,
    headContent = { width ->
        HeadContent(head, width, Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(80.dp))
            Text("早上好", color = head.ink)
            HeadCard(head) {
                HeadLead(head, "去灯塔的船", onClick = { openTrip() }, time = "9:40", eta = "还有 25 分钟")
                HeadLine(head, "下午有阵雨，带伞", urgent = true)
            }
        }
    },
)
```

`rememberHead` 和 `rememberBoard` 要用同一个滚动位置。`HeadContent` 有多高，图就铺多远，不用给图设高度。

别的页面自己排：最底下是背景，中间放 `HeadPicture(head)`，上面是滚动内容，第一项放 `HeadContent`。

## 用什么图

| 值 | 样子 |
| --- | --- |
| `HeadImage.None` | 不要图，页面背景直接露到顶 |
| `HeadImage.Solid(color)` | 一个颜色 |
| `HeadImage.Photo(data, blur, brightness)` | 一张照片，`data` 是 Base64 |
| `HeadImage.Drawn(id, moving) { … }` | 自己画的内容，一直在动的给 `moving = true` |
| `HeadImage.Skin(hero)` | 用 `SkinHero` 画的渐变、小图案和主体，主体站在大卡的上沿 |

图上的字用 `head.ink`，次要的字用 `head.muted`，它们随图的深浅变。`SkinHero` 的图偏暗时把 `lightText` 设成 `true`，字会用白色，图上另盖一层承字的暗罩。`SkinHero` 怎么写见 [换肤](/guide/skin)。

## 下拉放大

图跟着下拉放大。在 `BoardScaffold` 里把下拉刷新交给 `pull` 就行；自己排版时，在下拉容器外面挂 `rootModifier`，里面挂 `pulledModifier`。

```kotlin
BoardScaffold(
    board, faces, look,
    pull = { content -> DropRefresh(refreshing, { refresh() }, color = head.ink, content = content) },
    head = head,
)
```

## 大卡里的行

`HeadLead` 是主角：左边大号时间，右边标题和说明。`HeadLine` 是一行小事，`urgent` 在左边画一道暖色，`more` 在右端写还有几件。两种都不合适时，`HeadCard` 里可以自己排。

## 参数

`rememberHead`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `scroll` | 整页的滚动位置 | 必填 |
| `image` | 用什么图 | 必填 |
| `refraction` | 静止的图上，大卡带不带折射 | `true` |
| `page` | 没有头图时，大卡从这份材质的背景取样 | `null` |

`HeadLead`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `title` / `onClick` | 标题、点了做什么 | 必填 |
| `time` / `timeNote` | 左边的大号时间和下面的小字 | `null` |
| `detail` / `detailIcon` | 说明和它前面的图标 | `null` |
| `eta` | 说明后面要紧的一句 | `null` |
| `arrow` | 右端的箭头 | 没有 `time` 时有 |

`HeadLine`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `text` | 正文 | 必填 |
| `note` | 第二行说明；给了它，这一行会高一些 | `null` |
| `urgent` | 左边画一道暖色 | `false` |
| `more` / `onMore` | 右端「还有几件」，点它做什么 | `0` / 空 |
| `moreText` | 换掉右端「还有几件」的说法，如「2 件逾期」；`more` 大于 0 时才显示 | `null` |
| `onClick` | 点这一行 | `null` |
