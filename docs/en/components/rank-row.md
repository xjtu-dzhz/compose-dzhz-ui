---
title: Ranking
group: lists
order: 13
---

# RankRow, Podium

One line of a leaderboard: rank, name and score. `Podium` puts the first three on a stand.

<Demo id="rank-row" :height="520" />

## Usage

```kotlin
Podium(top.map { PodiumPlace(it.name, "${it.score}") })
rest.forEachIndexed { i, one ->
    RankRow(i + 4, one.name, "${one.score}", mine = one.id == me)
}
```

Set `mine` for the person's own row to give it a light accent fill. Rows and the podium are compact with only a rank, name, and score; adding `note` or `leading` makes them taller. Pass the places to `Podium` in order; fewer than three also works.

## Parameters

| Parameter | Description | Default |
| --- | --- | --- |
| `rank` / `name` / `figure` | Rank, name and score | required |
| `note` | Line under the name | `""` |
| `mine` | Whether it is the person's own row | `false` |
| `leading` | Content after the rank, such as an avatar | `null` |
| `onClick` | Tap | `null` |
