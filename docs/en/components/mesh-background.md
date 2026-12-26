---
title: Mesh background
group: motion
order: 10
---

# MeshBackground

A soft gradient built from a grid of colors, drifting slowly in the middle. Use it behind a card that should stand out, such as a summary or a cover.

<Demo id="mesh-background" :height="340" />

## Usage

Give the colors row by row, once for light and once for dark:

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
    Text("This week")
}
```

Both grids must have the same shape, at least 2 by 2. Only a 3 by 3 grid moves. Other shapes, and devices without GPU acceleration, get a still gradient.

To derive the colors from one background and one accent, use `HeroMesh(base, accent)`. By default it moves for 6 seconds and then stops.

## Ambient animation of your own

`rememberAmbientSeconds` counts elapsed seconds at about 30 frames per second. It pauses when the page is hidden or in transition, when the app is in the background, and when the system turns animations off, then carries on from where it stopped. The row of dots in the demo is drawn with it:

```kotlin
val seconds = rememberAmbientSeconds()

Spacer(Modifier.size(24.dp).drawBehind {
    drawCircle(ink, alpha = breath(seconds.floatValue / 1.6f % 1f))
})
```

Read the value only while drawing. For animation that means "still working", set `decorative` to `false` so that reduced effects do not stop it.

## Parameters

`MeshBackground`

| Parameter | Description | Default |
| --- | --- | --- |
| `lightVertexColors` / `darkVertexColors` | Color at each grid point | required |
| `periodMillis` | Length of one drift cycle | `12000` |
| `animated` | Whether it moves | `true` |
| `runForMillis` | Stop after this long | never stops |

`rememberAmbientSeconds`

| Parameter | Description | Default |
| --- | --- | --- |
| `running` | Whether time advances | `true` |
| `decorative` | The animation is only for looks | `true` |
