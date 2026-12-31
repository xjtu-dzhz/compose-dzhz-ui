---
title: 主题
order: 2
---

# 主题

颜色、字体、触感都从 `DzhzTheme` 往下传，包在应用最外面一次就够。

下面提到的名字多数在 `io.github.dzhz.ui.theme`。`LayerColors`、`OnSheet`、`ContinuousRoundedShape` 在 `io.github.dzhz.ui.surface`，`SectionDivider`、`SettingsCard` 在 `io.github.dzhz.ui.lists`，`LocalUiWords`、`UiWords` 在 `io.github.dzhz.ui`。

## DzhzTheme

```kotlin
DzhzTheme(dark = isSystemInDarkTheme(), seed = Color(0xFF3E7BD6)) {
    GlassWindow(glass = glassEffectsSupported) { App() }
}
```

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `dark` | 深色 | 跟随系统 |
| `dynamicColor` | 从系统壁纸取色 | `false` |
| `seed` | 用户自选的主题色 | `null` |
| `wallpaperSeed` | 从应用自己的壁纸里取出的颜色，用 [`dominantColor`](/components/dominant-color) 取；给了 `seed` 就不看它 | `null` |
| `skin` | 整套皮肤；同时给了 `seed` 时只换掉皮肤的主色 | `null` |
| `applySystemBars` | 状态栏、导航栏的图标跟着明暗走 | `true` |
| `inputProfile` | 触屏还是鼠标键盘的手感 | 按平台定 |

选了 `seed`，主题色就是这个颜色本身，不会再调亮调暗；上面的字按对比度自动取黑或白。

运行中换主题时，把改动放进 `ThemeReveal.change`，新的样子会从手指点的地方铺开：

```kotlin
ThemeReveal.change { dark = !dark }
```

## 颜色从哪取

不要写死颜色，按用途取，深浅色会跟着换。整套颜色只有下面这些，写作 `DzhzTheme.colors.ink`。

| 名字 | 用途 |
| --- | --- |
| `ink` | 正文、图标 |
| `muted` | 说明、时间、单位 |
| `faint` | 点不了时的字 |
| `accent`、`onAccent` | 主题色，和它上面的字 |
| `danger`、`onDanger` | 删除、出错，和红底上的字 |
| `page` | 页面底 |
| `card` | 页面、面板里的卡片 |
| `sheet` | 面板、对话框的底 |
| `fill`、`fillStrong` | 次要按钮、输入框的灰底，和再深一级的 |
| `outline` | 描边、分隔线 |
| `scrim` | 弹窗后面压暗的那一层 |

成功、提醒、危险、信息四种状态用 `SemanticColors.current.success` 等，各有 `foreground` 和 `container`。

`Text` 和 `Icon` 不指定颜色时用 `LocalContentColor`，默认是 `ink`。只在一小块里换整套颜色用 `ProvideColors`，例如永远黑底的播放器写 `ProvideColors(DzhzColors.Dark) { … }`。

深色下，面板里的卡片要比页面上的再亮一级。放在库的面板和对话框里时已经处理好；自己画的面板用 `OnSheet { … }` 包住内容。

现在是不是深色看 `LocalIsDarkTheme.current`，不要用 `isSystemInDarkTheme()`，应用可能单独设了深浅。

## 点缀色

`Accents` 有九种点缀色，用来区分分类、图标：`Blue`、`Teal`、`Green`、`Purple`、`Rose`、`Amber`、`Slate`、`Cyan`、`Violet`。每种深浅各一份，写成字、画成图标都看得清。

```kotlin
Icon(SoftIcons.Meal.outline, contentDescription = null, tint = Accents.Amber.color)
```

`color` 按当前深浅取，只能在 `@Composable` 里用；别处用 `on(dark)`。九种一起列出来用 `Accents.all`。

表示成功、出错时用 `SemanticColors`，不用点缀色。

## 字号

`TextSizes` 一共六级，不用中间值。

| 名字 | 大小 | 用在 |
| --- | --- | --- |
| `Note` | 12sp | 次要说明、时间、计数 |
| `Small` | 14sp | 正文里的小字 |
| `Body` | 16sp | 正文、列表主文字、按钮 |
| `Title` | 20sp | 区块标题 |
| `Large` | 28sp | 页面大标题 |
| `Display` | 40sp | 一屏里最大的那个数字 |

写文字样式用 `DzhzTheme.type.body`，六级同名；同一级里加粗写 `DzhzTheme.type.small.strong`。

自己从头写 `TextStyle(…)` 时要带上 `fontFamily = AppFontFamily`，否则桌面端的汉字会换成另一种字体。

## 圆角

`Corners` 一共五档，按这块东西有多大选。

| 名字 | 大小 | 用在 |
| --- | --- | --- |
| `Block` | 12dp | 卡片里再套的一块、小图 |
| `Menu` | 18dp | 菜单、输入框、可以点选的一格 |
| `Card` | 26dp | 卡片 |
| `Dialog` | 36dp | 对话框 |
| `Sheet` | 38dp | 底部面板的上沿 |

形状用 `ContinuousRoundedShape(Corners.Card)`，两头全圆用 `ContinuousCapsule`。

一块套在另一块里面时，里面的圆角用 `Corners.inside(outer, gap)`，`gap` 是两条边之间的距离，这样里外的弧才平行。

## 分隔线

`SectionDivider` 是两行之间的细线，粗细一个物理像素。

- 只画在两行之间。标题下面、最后一行后面都不画。
- 从文字起点开始，不穿过行首的图标；右端和卡片内边距对齐。
- 一条占两三行的列表靠留白分开，不画线。

```kotlin
rows.forEachIndexed { i, row ->
    if (i > 0) SectionDivider()
    RowContent(row)
}
```

默认左边让出图标的位置（56dp），右边 16dp。行首没有图标时写 `SectionDivider(startInset = 16.dp)`。左右两块之间用 `VerticalSectionDivider`。

`SettingsCard` 会自己在每两行之间画线，里面不用再加。线的参数见[分隔线](/components/section-divider)。

## 控件自带的文字

「确定」「取消」「正在加载」，以及只有读屏念的那些，都在 `LocalUiWords`。默认是中文，换成英文：

```kotlin
CompositionLocalProvider(LocalUiWords provides UiWords.English) {
    App()
}
```

只改其中几句用 `copy`：

```kotlin
LocalUiWords provides UiWords.Chinese.copy(ok = "好", otherOption = "都不是")
```

加别的语言、改日期写法见[文字、日期与设置](/guide/words)。

语言要跟随应用设置切换时，在 `DzhzTheme` 里面、`GlassWindow` 外面提供，对话框和菜单才会一起换。
