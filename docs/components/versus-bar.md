---
title: 对局双方
group: controls
order: 29
---

# 对局双方 VersusBar

两个人或两支队伍，光照在轮到的那一边。

<Demo id="versus-bar" :height="360" />

## 用法

```kotlin
VersusBar(VersusSide("林晚", "先手", Brights.Blue) { Avatar("林晚") }, VersusSide("周野", "后手", Brights.Rose) { Avatar("周野") }, turn = VersusTurn.Left, middle = "2 : 1")
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `left` / `right` | 两边的名字、说明、颜色、图案 | 必填 |
| `turn` | 轮到谁，没开始或结束了给 `null` | 必填 |
| `busy` | 轮到的那方正在想 | `false` |
| `middle` | 中间的字 | `"VS"` |
