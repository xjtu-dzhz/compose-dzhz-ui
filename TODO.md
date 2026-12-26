# 离能用还差什么

## 编译

- 补 Gradle 工程。
- 断开的引用：
  - 主题皮肤（`LocalSkinTone`、`AppSkins`、`drawSkinArt`）：`AppChip`、`AppChipTabRow`、`AppSegmentedTabs`、`Motion`、`NavigationItems`、`SkinnedControls`。换成库自己的配色参数。
  - 主题入口 `DzhzTheme`：没有搬，演示里用到。要重写一份不带业务的，连同深色的三级灰阶。
  - 首页卡面接力（`SeamlessCardSource`、`LocalSeamlessOpener`）：`ZoomOrigin`。改成可选参数。
  - 零碎：`keyValueStore`（震动开关）、`LoadingState`、`LocalWallpaperBackdrop`、`pageBackgroundColor`、`formatTwoDigits`。
- `sample/` 里“旧背景：液体”没有搬过来，演示源码里那一处要删。

## 整理

- 类名里的 `App`、`Coui` 前缀换掉。
- 每个控件写一段用法。
- 测试从岱宗盒子搬过来。
- iOS、网页、鸿蒙各编一遍；鸿蒙不能用 Compose 1.13 才有的接口。
- 网页版演示。
