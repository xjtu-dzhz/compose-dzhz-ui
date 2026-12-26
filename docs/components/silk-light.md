---
title: 流光
group: motion
order: 11
---

# 流光 SilkLight

铺满全屏的动态背景：几团柔和的光缓缓漂动、互相染色，像流动的丝绸。

<Demo id="silk-light" :height="600" />

## 用法

```kotlin
Box(Modifier.fillMaxSize()) {
    SilkLight(if (LocalIsDarkTheme.current) SilkPalettes.Dusk else SilkPalettes.Dawn)
    Text("这一年", Modifier.align(Alignment.Center))
}
```

只给难得一见的时刻用，比如更新后第一次打开、年度回顾的开场。它一直在动，会抢内容，也费电，天天看的页面不要铺。一张卡片的底用 [网格渐变](/components/mesh-background)。

## 开场

`bloom` 是光从中心漫开到哪了，0 是纯底色，1 是铺满。它在绘制时读，直接接动画值：

```kotlin
val bloom = remember { Animatable(0f) }
LaunchedEffect(Unit) { bloom.animateTo(1f, tween(2600, easing = AppDecelerate)) }

SilkLight(SilkPalettes.Dawn, bloom = { bloom.value })
```

## 停下和退化

页面看不见、应用不在前台、系统或应用要求减少动画时停在当前画面。跑不了着色器的设备上是一张静止的渐变。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `colors` | `SilkColors`：底色 `base`、四团光 `a` 到 `d`、反光强弱 `sheen` | 必填 |
| `speed` | 快慢，1 是原速 | `1f` |
| `bloom` | 漫开到哪了 | 铺满 |
