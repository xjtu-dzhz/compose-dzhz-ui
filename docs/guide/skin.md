---
title: 换肤
order: 8
---

# 换肤

`AppSkin` 是一整套外观：颜色、图标、头图、背景和几处小插画。它只有数据，没有代码。除了深浅两档颜色，哪一项没给就用库原来的样子，所以可以先写颜色，再一样样往上加。

只想换主题色，用 `DzhzTheme(seed = …)` 就够了，不用写皮肤。

## 用上一套

```kotlin
DzhzTheme(dark = dark, skin = Seaside) { App() }
```

`skin` 为 `null` 时是库自己的样子。同时给了 `seed`，只换掉这套皮肤的主色，背景和其余颜色按新主色重新推。切换时可以用 [ThemeReveal](/components/theme-reveal) 过渡。

## 写一套

最少只要两档颜色，每档一个主色、一个背景色：

```kotlin
val Seaside = AppSkin(
    id = "seaside",
    name = "海边",
    light = SkinSeed(accent = Color(0xFF2E7FC1), background = Color(0xFFF3F8FC)),
    dark = SkinSeed(accent = Color(0xFF7FB8E6), background = Color(0xFF10181F)),
)
```

正文、次要文字、卡片、描边、按钮上的字都由这两个颜色推出来，并保证和底色拉得开。主色太浅，当文字用时会自动压深。表示出错和删除的红色不归皮肤管。

## 画小插画

插画用 `SkinArt` 写，内容是 SVG 的路径，各平台一致。`box` 是画布范围，和 SVG 的 `viewBox` 一样：

```kotlin
val Boat = SkinArt(
    Rect(0f, 0f, 80f, 80f),
    listOf(
        SkinShape("M42 10 L66 50 H42 Z", fill = Color(0xFFFFF4E0)),
        SkinShape("M40 8 V56", stroke = Color(0xFF6B4A3A), width = 2.4f),
        SkinShape("M8 56 H72 L61 74 H20 Z", fill = Color(0xFF8C4A3C)),
    ),
)
```

一组笔画要拼进另一张图时，用 `placed(dx, dy, scale)` 整体挪动。24×24 的线条图标用 `skinIcon(name, line)`，颜色由用它的地方染。

## 控件自己会用的

写进 `AppSkin` 就生效：

| 部件 | 出现在 |
| --- | --- |
| `loader` / `loadingText` | 加载：一张不动的图加一张来回滚的图，和下面那句话 |
| `empty` / `error` / `closed` | 空的、出错了、还没开放；`closed` 没给时用 `empty` |
| `progressTip` | 站在进度条走到的地方 |
| `switchThumb` | 开关滑块上的图案，开和关各一张 |
| `perch` | 选中的底栏格子、正在输入的搜索框上沿 |
| `card` | 卡片描边的粗细、胶囊的圆角 |

## 要应用自己接的

这几样和页面内容有关，库不知道放在哪，由应用从 `LocalAppSkin` 里取：

| 部件 | 怎么接 |
| --- | --- |
| `hero` | `rememberHead(scroll, HeadImage.Skin(hero))`，见 [页面头图](/components/page-head) |
| `wallpaper` | 铺在页面最底下：`SkinWallpaperPicture(wallpaper, Modifier.fillMaxSize())` |
| `icons` | 按应用自己的键取图标，没有就用原来的 |
| `tiles` | 图标的几档颜色，深浅各一组，按应用分的类取 |
| `scenes` | 每张卡的画面，交给 [卡片板](/components/board) 的 `CardFace(scene = …)` |

```kotlin
val skin = LocalAppSkin.current
val icon = skin?.icons?.get("bill") ?: Icons.Default.AccountBalanceWallet
```

`LocalSkinTone` 给出推好的颜色，自己画的东西从这里取。没有用皮肤时两个都是 `null`，要有原来的样子可以退回。

## 头图和背景

`SkinHero` 是渐变底加一层平铺的小图案，再加一个站在大卡上沿的主体；也可以换成一张铺满的图。`SkinWallpaper` 是整屏的背景，正文直接压在上面，要画得淡。两样的深色版本不写就沿用浅色的，一般要另给一份 `skyDark`：

```kotlin
hero = SkinHero(
    sky = listOf(Color(0xFF2B3A67), Color(0xFFF2A65A)),
    skyDark = listOf(Color(0xFF141B33), Color(0xFF8A5A34)),
    subject = Boat,
    lightText = true,
),
wallpaper = SkinWallpaper(
    sky = listOf(Color(0xFFF3F8FC), Color(0xFFE3EFF8)),
    skyDark = listOf(Color(0xFF10181F), Color(0xFF15212B)),
),
```

## 卡片的画面

`SkinScene` 给底色、地面颜色和一幅主体。主体画在方框里，脚踩底边。卡片多大、画放哪、字往哪让都由卡片板算，拖着改大小时也不会乱。`alert` 是出事时换上的主体，`layers` 是后面的场景，比如山坡、书架。

```kotlin
scenes = mapOf(
    "trip" to SkinScene(back = Color(0xFFE4F1FA), ground = Color(0xFFB9D8EC), figure = Boat),
)
```

## 检查

- 深浅两档都看一遍，深色下插画会自动压暗一点。
- 看最小的卡片：细节太多会糊成一团，`SkinLayer` 的 `minSide` 可以让小卡不画那一层。
- 看空页面、加载、出错和开关，它们最容易漏掉。
