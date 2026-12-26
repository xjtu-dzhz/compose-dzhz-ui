---
title: 开关
group: controls
order: 4
---

# 开关 Switch

打开或关闭一项设置，立刻生效。点一下能切，按住滑块拖也能切。

<Demo id="switch" :height="240" />

## 用法

```kotlin
import io.github.dzhz.ui.controls.Switch

var remind by remember { mutableStateOf(true) }

Switch(remind, onCheckedChange = { remind = it })
```

设置页里一整行带标题的开关用[设置行](/components/settings)里的 `SwitchPreference`，点整行都能切。

## 等结果

要联网才生效的开关，等待时给 `loading`：滑块上显示转圈，这段时间点不动。`checked` 等结果回来再改；没有成功就保持原值，滑块会回到原处。

```kotlin
Switch(backup, onCheckedChange = { waiting = true; submit(it) }, loading = waiting)
```

## 参数

| 参数 | 说明 | 默认 |
| --- | --- | --- |
| `checked` | 开还是关 | 必填 |
| `onCheckedChange` | 切换后的新值；`null` 时只显示 | 必填 |
| `enabled` | 能不能点 | `true` |
| `loading` | 正在等结果 | `false` |
