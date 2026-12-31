---
title: 扫码取景框
group: media
order: 19
---

# 扫码取景框 ScanFrame

盖在相机画面上：中间留出方框，框外压暗，四角画短线，底下可以带一句提示。相机和识别由应用自己做。

<Demo id="scan-frame" :height="520" />

## 用法

```kotlin
Box(Modifier.fillMaxSize()) {
    CameraPreview(Modifier.fillMaxSize())
    ScanFrame(hint = "把二维码放进框里")
}
```

它不接触摸，点按会传给下面的相机画面。提示已经让开系统导航栏。

## 只识别框里的

`scanFrameRect` 按同样的比例算出方框在画面上的位置，用来裁剪要识别的区域：

```kotlin
val frame = scanFrameRect(Size(previewWidth, previewHeight))
```

改了 `share` 时，两处传同一个值。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `hint` | 底下的提示 | `""` |
| `share` | 方框边长占短边的比例 | `0.62` |
