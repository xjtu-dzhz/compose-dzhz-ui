---
title: 网格渐变
group: motion
order: 10
---

# 网格渐变 MeshBackground

几个颜色铺成的柔和渐变，中间缓缓漂动。给一张要突出的卡片当底，比如小结、封面。

<Demo id="mesh-background" :height="340" />

## 用法

颜色按行列给，深浅各一份：

```kotlin
Box(Modifier.height(200.dp).clip(shape)) {
    MeshBackground(
        Modifier.matchParentSize(),
        lightVertexColors = listOf(
            listOf(Color(0xFFFFE3C9), Color(0xFFFFD0D6), Color(0xFFD9D2FF)),
            listOf(Color(0xFFFFF1DC), Color(0xFFF6D9FF), Color(0xFFC5E0FF)),
            listOf(Color(0xFFE6FFF2), Color(0xFFCFEFFF), Color(0xFFBFD8FF)),
        ),
        darkVertexColors = darkColors,
    )
    Text("本周小结")
}
```

两份的行列数要一致，至少 2×2。只有 3×3 会动，别的形状和没有显卡加速的设备上是静止的渐变。

只想用一个主色和底色调出来时用 `HeroMesh(base, accent)`，它默认动 6 秒后停下。

## 自己画常驻动画

`rememberAmbientSeconds` 给出走了多少秒，约每秒 30 帧。页面看不见、正在转场、应用不在前台、系统关掉动画时它自己停住，回来接着走。演示里那排起伏的点就是用它画的：

```kotlin
val seconds = rememberAmbientSeconds()

Spacer(Modifier.size(24.dp).drawBehind {
    drawCircle(ink, alpha = breath(seconds.floatValue / 1.6f % 1f))
})
```

值只在绘制时读。用来表示「还在忙」的动画把 `decorative` 设成 `false`，开了减少动画时不会停。

## 参数

`MeshBackground`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `lightVertexColors` / `darkVertexColors` | 每个格点的颜色 | 必填 |
| `periodMillis` | 漂一圈多久 | `12000` |
| `animated` | 动不动 | `true` |
| `runForMillis` | 动多久后停下 | 一直动 |

`rememberAmbientSeconds`

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `running` | 走不走 | `true` |
| `decorative` | 只是好看的背景 | `true` |
