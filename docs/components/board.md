---
title: 卡片板
group: board
order: 1
---

# 卡片板 BoardScaffold

一整页可以摆弄的卡片：分组排列，长按拿起来挪，进编辑态改大小、增删、改组名。同一张卡在不同尺寸下自己换排版。主页、仪表盘、功能入口页用它。

<Demo id="board" :height="640" />

## 用法

布局和内容分开给：`BoardLayout` 只记每张卡在哪、多大，`CardFace` 只写卡上有什么，两边用同一个 key 对上。

```kotlin
val default = BoardLayout(
    listOf(
        BoardGroup("today", "今天", tiles = listOf(
            BoardTile("today/weather", "weather", x = 0f, y = 0f, w = 2f, h = 2f),
            BoardTile("today/bill", "bill", x = 2f, y = 0f, w = 2f, h = 1f),
        )),
    ),
)
val faces = mapOf(
    "weather" to CardFace(
        "weather", SoftIcons.Sun.duo, "天气",
        colors = CardColors.of(Color(0xFFE8912D)), onClick = { openWeather() }, art = SoftIcons.Sun,
        stat = "23°", statDetail = "晴", lines = listOf(CardLine("明天", detail = "19° / 26°")),
    ),
    "bill" to CardFace(
        "bill", SoftIcons.Wallet.duo, "账单",
        colors = CardColors.of(Color(0xFF1F9D6B)), onClick = { openBill() }, stat = "¥1,284", art = SoftIcons.Wallet,
    ),
)

var layout by remember { mutableStateOf(default) }
val board = rememberBoard(layout, onSave = { layout = it })

BoardScaffold(board, faces, remember { BoardLook() })
```

每组固定四列，坐标和大小以格为单位，一张卡占 1 到 4 格。`BoardTile.id` 是这一块的标识，全页不能重复；`faceKey` 决定画哪张卡，同一张卡可以在几个组里各放一块。查不到 `faceKey` 的不画。

内容区够宽（760dp）时自动分成两列。

## 手势

| 操作 | 结果 |
| --- | --- |
| 长按卡片；鼠标按住拖动 | 拿起来挪，松手就存，不进编辑态 |
| 双指捏合、长按空白处、在卡片上点右键 | 进编辑态 |
| 编辑态拖右下角 | 改大小 |
| 编辑态长按标题行再拖 | 给分组排序 |
| 双指张开、返回键、`saveAndQuitEdit()` | 保存并退出 |

也可以自己放一个按钮调 `board.startEditing()`。鼠标和键盘的用户不容易发现捏合，建议放一个。

编辑态里的改动先记在草稿里，退出时才交给 `onSave`；没有改动不会调用它。

## 按住时的光

光已经接好，不用另外写：

- 点一下、按住：只有这一张变暗。
- 按到长按：这张从手指处亮开，边上最亮；挨着的卡片只在朝着它的那条边上接到一线光。拖着走时光一直跟着这张卡。
- 光只画在卡片里面。背景、头图和卡片之间的缝不会亮。

手机屏幕支持 HDR 时，可以让拿起的卡片真的比白更亮，见[卡片光影](/components/card-light#hdr)。

## 存布局

`onSave` 给出新的 `BoardLayout`，由应用存好再传回来。`BoardCodec` 把它转成一个字符串，各平台读出来一致；读不出来时返回 `null`，用默认布局代替。

```kotlin
val layout = BoardCodec.decode(saved) ?: default
val board = rememberBoard(layout, onSave = { saved = BoardCodec.encode(it) })
```

有些卡只在部分平台或部分账号下有，把能显示的 key 传给 `shown`：其余的不画也不占格，保存时原样带回。

## 添加和删除

编辑态里每组标题旁有「+」和删除按钮。删除整组会先确认；点「+」会把 `board.editing.addTo` 设成那一组，菜单由应用给：

```kotlin
BoardScaffold(
    board, faces, look,
    addMenu = { group ->
        AppDropdownMenu(board.editing.addTo?.id == group.id, { board.editing.addTo = null }) {
            for (face in faces.values) option(face.title) {
                board.update { it.addTile(group.id, face.key, it.nextTileId(group.id, face.key)) }
            }
        }
    },
    onLastTile = { banner.show("每样至少留一张") },
)
```

一张卡的最后一块不能删，这时会调 `onLastTile`，由应用说明原因。

## 顶栏和材质

`BoardTopBar` 放在 `bar` 里，随滚动出现背景，编辑态自动换成标题、设置和保存。打开下一页时顶栏不动，不要包进 `RecedingContent`；停在顶部的问好会自己跟着正文退。`topInset` 要给到顶栏的下沿，否则被顶栏盖住的卡片会接到按下。

背景是图片时用 `rememberBoardLook` 代替 `BoardLook()`，卡片会变成从背景取样的玻璃。页面顶上要放图，见 [页面头图](/components/page-head)。

## 参数

`rememberBoard`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `layout` | 存着的布局 | 必填 |
| `onSave` | 布局变了 | 必填 |
| `shown` | 能显示哪些 `faceKey`；`null` 是全部 | `null` |
| `scroll` | 整页的滚动位置 | `rememberScrollState()` |
| `grid` | 按整格吸附；关掉可以摆成小数尺寸 | `true` |
| `fit` | 显示时把空格补满，不改存着的布局；只用在默认布局上 | `false` |
| `visible` | 哪些组要显示 | 全部 |

`BoardScaffold`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `board` / `faces` / `look` | 状态、卡面、材质 | 必填 |
| `topInset` | 顶栏盖到哪 | `0.dp` |
| `sideInsets` | 两侧给侧栏让出多少 | `0.dp` |
| `enabled` | 上面盖着整页的层时给 `false` | `true` |
| `page` | 顶栏、底栏玻璃的取样源 | `null` |
| `pull` | 包在滚动内容外面，接下拉刷新 | 不包 |
| `background` | 铺在最底下的背景 | 空 |
| `head` / `headContent` | 头图、滚动内容最上面一段 | `null` / 空 |
| `tail` / `bar` | 页尾、画在最上面的顶栏 | 空 |
| `overlay` | 盖在两格见方以上的卡上的一层 | 空 |
| `addMenu` / `onLastTile` | 见上文 | 空 |

`CardFace`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `key` / `icon` / `title` | 标识、图标、名称 | 必填 |
| `subtitle` | 没有 `stat` 时的说明 | `""` |
| `colors` | 这张卡的颜色，`CardColors.of(color)` 由一个颜色推出深浅两份 | 必填 |
| `onClick` | 点开 | 必填 |
| `stat` / `statDetail` | 此刻的状态和一句说明；八个字以内的状态按大号数字排 | `null` |
| `lines` / `onLink` | 大尺寸里逐条列的明细；带 `link` 的可以点 | 空 / `null` |
| `statVeil` / `detailVeil` | 状态、说明是余额这类内容时给出，跟着[隐私遮罩](./privacy-veil)的开关遮住；明细用 `CardLine.veil`。点遮住的地方揭开整张卡，不会打开它 | `null` |
| `tone` | `NORMAL`、`ACCENT`、`ALERT`、`MUTED` | `NORMAL` |
| `art` | `icon` 对应的 `SoftIcon`，如 `SoftIcons.Sun`。给了它，角上的双层图标前一层是实心的；不给就两层都用 `icon` | `null` |
| `sentence` | 状态是一句话，再短也不按数字排 | `false` |
