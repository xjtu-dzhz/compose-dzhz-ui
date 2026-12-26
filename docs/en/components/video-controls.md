---
title: Video controls
group: media
order: 15
---

# VideoControls

Controls over a video: play, progress, speed and source. Bring your own player.

<Demo id="video-controls" :height="420" finger />

## Usage

```kotlin
VideoControls(
    controls, title, playing, { player.play(it) }, position, duration, { player.seek(it) },
    speed = speed, onSpeed = { player.speed = it }, onBack = { back() },
) { PlayerPicture(player) }
```

A tap shows them, and they hide after 4 seconds without input while playing. After `onSeek`, update `position` right away.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `playing` / `onPlay` | Playback state | required |
| `position` / `duration` / `onSeek` | Position, length and seeking, in milliseconds | required |
| `buffered` | Buffered position | `null` |
| `live` | Live stream without progress | `false` |
| `speed` / `onSpeed` | Speed; leave out to hide it | `1f` |
| `choices` | Choices such as source or audio | empty |
| `tools` | Buttons at the top right | empty |
| `playable` | Pass `false` when there is no picture | `true` |
