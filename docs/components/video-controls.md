---
title: 视频控制
group: media
order: 15
---

# 视频控制 VideoControls

盖在视频上的一层控制：播放、进度、倍速、切换画面。只管控制，播放器自己接。

<Demo id="video-controls" :height="420" finger />

## 用法

```kotlin
VideoControls(
    controls, title, playing, { player.play(it) }, position, duration, { player.seek(it) },
    speed = speed, onSpeed = { player.speed = it }, onBack = { back() },
) { PlayerPicture(player) }
```

点一下画面出现，播放时 4 秒没有操作自己收起。`onSeek` 之后要马上把 `position` 改成新的位置。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `playing` / `onPlay` | 在不在放 | 必填 |
| `position` / `duration` / `onSeek` | 播到哪、多长、跳过去，毫秒 | 必填 |
| `buffered` | 缓冲到哪 | `null` |
| `live` | 直播，没有进度 | `false` |
| `speed` / `onSpeed` | 倍速，不给就没有 | `1f` |
| `choices` | 画面、声音这类选择 | 空 |
| `tools` | 右上角的按钮 | 空 |
| `playable` | 没有画面时给 `false`，让出中间 | `true` |
