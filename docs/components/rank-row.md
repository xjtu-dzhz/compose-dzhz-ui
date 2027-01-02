---
title: 排名
group: lists
order: 13
---

# 排名 RankRow、Podium

排行榜的一行：名次、名字、分数。前三名可以用 `Podium` 站上领奖台。

<Demo id="rank-row" :height="520" />

## 用法

```kotlin
Podium(top.map { PodiumPlace(it.name, "${it.score}") })
rest.forEachIndexed { i, one ->
    RankRow(i + 4, one.name, "${one.score}", mine = one.id == me)
}
```

自己那一行给 `mine`，有一块淡淡的主色底。只有名次、名字和分数时，行和领奖台都排得紧；给了 `note` 或 `leading` 会高一些。`Podium` 按名次给，不足三个也能用。

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `rank` / `name` / `figure` | 名次、名字、分数 | 必填 |
| `note` | 名字下面的一句 | `""` |
| `mine` | 是不是自己 | `false` |
| `leading` | 名次后面的内容，例如头像 | `null` |
| `onClick` | 点开 | `null` |
